package com.example.starborn.feature.entitlement

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.compositionLocalOf
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.example.starborn.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

val LocalFullGameEntitlementManager = compositionLocalOf<PlayBillingManager?> { null }
val LocalDemoEndPreviewTrigger = compositionLocalOf<(() -> Unit)?> { null }

/**
 * Manages full-game ownership via:
 * 1. Google Play Billing v8 non-consumable IAP (`full_game_unlock`), which automatically covers
 *    both paid purchases and redeemed Google Play Promo Codes.
 * 2. Backed-up Beta Founder entitlement automatically granted on launch during January private
 *    beta builds (`BuildConfig.GRANT_BETA_FOUNDER_UNLOCK = true`).
 * 3. Optional debug/playtest simulation override for testing the World 1 demo cutoff anytime.
 */
class PlayBillingManager(
    context: Context,
    private val productId: String = BuildConfig.FULL_GAME_PRODUCT_ID,
    private val grantBetaFounderOnLaunch: Boolean = BuildConfig.GRANT_BETA_FOUNDER_UNLOCK,
    private val storePurchaseEnabled: Boolean = BuildConfig.ENABLE_STORE_PURCHASE,
    private val allowDebugOverride: Boolean = BuildConfig.DEBUG || BuildConfig.IS_PLAYTEST_BUILD || BuildConfig.ENABLE_SCENARIO_MENU
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val store = FullGameEntitlementStore(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(
        FullGameEntitlementUiState(
            isLoaded = grantBetaFounderOnLaunch,
            betaFounderUnlocked = grantBetaFounderOnLaunch,
            allowDebugOverride = allowDebugOverride,
            storePurchaseEnabled = storePurchaseEnabled
        )
    )
    val uiState: StateFlow<FullGameEntitlementUiState> = _uiState.asStateFlow()

    @Volatile
    private var productDetails: ProductDetails? = null

    @Volatile
    private var released = false

    private val billingClient: BillingClient? = runCatching {
        BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()
    }.onFailure { err ->
        Log.w(TAG, "Play BillingClient unavailable in this environment", err)
    }.getOrNull()

    init {
        scope.launch {
            if (grantBetaFounderOnLaunch) {
                runCatching { store.grantBetaFounderUnlock() }
                    .onFailure { Log.w(TAG, "Failed to persist Beta Founder unlock", it) }
            }
        }
        scope.launch {
            store.state.collect { stored ->
                _uiState.update { current ->
                    current.copy(
                        isLoaded = true,
                        betaFounderUnlocked = stored.betaFounderUnlocked || grantBetaFounderOnLaunch,
                        playPurchaseUnlocked = stored.playPurchaseUnlocked,
                        debugOverride = stored.debugOverride
                    )
                }
            }
        }
        connectAndQuery(userInitiated = false)
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun setDebugOverride(override: AccessOverride) {
        if (!allowDebugOverride) return
        scope.launch {
            store.setDebugOverride(override)
        }
    }

    fun refreshPurchases(userInitiated: Boolean = false) {
        if (released) return
        if (userInitiated) {
            _uiState.update { it.copy(restoreInProgress = true, statusMessage = "Checking Google Play…") }
        }
        connectAndQuery(userInitiated = userInitiated)
    }

    fun launchPurchaseFlow(activity: Activity) {
        if (released) return
        if (!storePurchaseEnabled) {
            _uiState.update { it.copy(statusMessage = "Store purchases open at launch. Redeem a beta code if you have one.") }
            return
        }
        val client = billingClient
        if (client == null) {
            _uiState.update { it.copy(statusMessage = "Google Play Billing is unavailable on this device.") }
            return
        }
        _uiState.update { it.copy(purchaseInProgress = true, statusMessage = null) }
        ensureConnected(
            onReady = {
                val cached = productDetails
                if (cached != null) {
                    startBillingFlow(activity, client, cached)
                } else {
                    queryProductDetails(client) { loaded ->
                        if (loaded != null) {
                            startBillingFlow(activity, client, loaded)
                        } else {
                            _uiState.update {
                                it.copy(
                                    purchaseInProgress = false,
                                    statusMessage = "Full Game Unlock isn't live on Google Play yet. Try again shortly or redeem a beta code."
                                )
                            }
                        }
                    }
                }
            },
            onUnavailable = { reason ->
                _uiState.update {
                    it.copy(
                        purchaseInProgress = false,
                        statusMessage = reason
                    )
                }
            }
        )
    }

    fun openPlayRedeemCode(context: Context) {
        val redeemUri = Uri.parse("https://play.google.com/redeem")
        val intent = Intent(Intent.ACTION_VIEW, redeemUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
            _uiState.update {
                it.copy(statusMessage = "Redeem your code in Google Play, then return here to unlock automatically.")
            }
        } catch (_: ActivityNotFoundException) {
            _uiState.update {
                it.copy(statusMessage = "Open the Google Play Store app → Payments & subscriptions → Redeem code.")
            }
        }
    }

    private fun startBillingFlow(activity: Activity, client: BillingClient, details: ProductDetails) {
        val params = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(details)
                        .build()
                )
            )
            .build()
        val result = client.launchBillingFlow(activity, params)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            val message = when (result.responseCode) {
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                    refreshPurchases(userInitiated = true)
                    "Already owned — restoring your unlock…"
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> null
                else -> "Could not open Google Play checkout (${result.debugMessage.ifBlank { result.responseCode.toString() }})."
            }
            _uiState.update { it.copy(purchaseInProgress = false, statusMessage = message) }
        }
    }

    private fun connectAndQuery(userInitiated: Boolean) {
        val client = billingClient ?: run {
            if (userInitiated) {
                _uiState.update {
                    it.copy(
                        restoreInProgress = false,
                        statusMessage = "Google Play Billing is unavailable on this device."
                    )
                }
            }
            return
        }
        ensureConnected(
            onReady = {
                queryProductDetails(client) {}
                queryOwnedPurchases(client, userInitiated = userInitiated)
            },
            onUnavailable = { reason ->
                if (userInitiated) {
                    _uiState.update { it.copy(restoreInProgress = false, statusMessage = reason) }
                }
            }
        )
    }

    private fun ensureConnected(
        onReady: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val client = billingClient ?: return onUnavailable("Google Play Billing is unavailable.")
        if (client.isReady) {
            _uiState.update { it.copy(billingAvailable = true) }
            onReady()
            return
        }
        runCatching {
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (released) return
                    if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.update { it.copy(billingAvailable = true) }
                        onReady()
                    } else {
                        _uiState.update { it.copy(billingAvailable = false) }
                        onUnavailable("Connect to Google Play to purchase or restore.")
                    }
                }

                override fun onBillingServiceDisconnected() {
                    if (!released) {
                        _uiState.update { it.copy(billingAvailable = false) }
                    }
                }
            })
        }.onFailure { err ->
            Log.w(TAG, "BillingClient.startConnection failed", err)
            onUnavailable("Connect to Google Play to purchase or restore.")
        }
    }

    private fun queryProductDetails(client: BillingClient, onResult: (ProductDetails?) -> Unit) {
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(product))
            .build()
        client.queryProductDetailsAsync(params) { result, queryResult ->
            if (released) return@queryProductDetailsAsync
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                val matched = queryResult.productDetailsList.firstOrNull { it.productId == productId }
                productDetails = matched
                val price = matched?.oneTimePurchaseOfferDetails?.formattedPrice
                    ?: matched?.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
                _uiState.update { it.copy(formattedPrice = price) }
                onResult(matched)
            } else {
                onResult(null)
            }
        }
    }

    private fun queryOwnedPurchases(client: BillingClient, userInitiated: Boolean) {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (released) return@queryPurchasesAsync
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                if (userInitiated) {
                    _uiState.update {
                        it.copy(
                            restoreInProgress = false,
                            statusMessage = "Couldn't reach Google Play right now. Try again when online."
                        )
                    }
                }
                return@queryPurchasesAsync
            }

            val matching = purchases.filter { productId in it.products }
            val purchased = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
            val pending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }

            if (purchased != null) {
                handleConfirmedPurchase(client, purchased, fromRestore = userInitiated)
            } else {
                scope.launch { store.setPlayPurchaseUnlocked(false) }
                _uiState.update { current ->
                    current.copy(
                        playPurchaseUnlocked = false,
                        purchasePending = pending,
                        restoreInProgress = false,
                        statusMessage = when {
                            pending -> "Purchase is pending confirmation from Google Play."
                            userInitiated && current.betaFounderUnlocked -> "Beta Founder full-game access is active!"
                            userInitiated -> "No prior Google Play purchase found for this account."
                            else -> current.statusMessage
                        }
                    )
                }
            }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        if (released) return
        val client = billingClient
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val matching = purchases.orEmpty().filter { productId in it.products }
                val purchased = matching.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                val pending = matching.any { it.purchaseState == Purchase.PurchaseState.PENDING }
                when {
                    purchased != null && client != null -> handleConfirmedPurchase(client, purchased, fromRestore = false)
                    pending -> _uiState.update {
                        it.copy(
                            purchaseInProgress = false,
                            purchasePending = true,
                            statusMessage = "Purchase is pending confirmation from Google Play."
                        )
                    }
                    else -> _uiState.update { it.copy(purchaseInProgress = false) }
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update { it.copy(purchaseInProgress = false) }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _uiState.update { it.copy(purchaseInProgress = false) }
                refreshPurchases(userInitiated = true)
            }
            else -> {
                _uiState.update {
                    it.copy(
                        purchaseInProgress = false,
                        statusMessage = "Purchase could not be completed. Please try again."
                    )
                }
            }
        }
    }

    private fun handleConfirmedPurchase(
        client: BillingClient,
        purchase: Purchase,
        fromRestore: Boolean
    ) {
        if (!purchase.isAcknowledged) {
            val ackParams = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            client.acknowledgePurchase(ackParams) { ackResult ->
                if (ackResult.responseCode != BillingClient.BillingResponseCode.OK) {
                    Log.w(TAG, "Acknowledge purchase returned ${ackResult.responseCode}: ${ackResult.debugMessage}")
                }
            }
        }
        scope.launch { store.setPlayPurchaseUnlocked(true) }
        _uiState.update {
            it.copy(
                playPurchaseUnlocked = true,
                purchaseInProgress = false,
                purchasePending = false,
                restoreInProgress = false,
                statusMessage = if (fromRestore) {
                    "Full Game Unlock restored! Welcome back."
                } else {
                    "Full Game unlocked! Continuing your journey…"
                }
            )
        }
    }

    fun release() {
        released = true
        runCatching { billingClient?.endConnection() }
        scope.cancel()
    }

    companion object {
        private const val TAG = "PlayBillingManager"
    }
}
