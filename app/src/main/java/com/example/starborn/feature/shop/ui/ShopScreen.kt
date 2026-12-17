package com.example.starborn.feature.shop.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.R
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.feature.common.ui.StationBackground
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.feature.shop.SellItemUi
import com.example.starborn.feature.shop.ShopDialogueLineUi
import com.example.starborn.feature.shop.ShopDialogueTopicUi
import com.example.starborn.feature.shop.ShopItemCategory
import com.example.starborn.feature.shop.ShopItemUi
import com.example.starborn.feature.shop.ShopTab
import com.example.starborn.feature.shop.ShopUiState
import com.example.starborn.feature.shop.ShopViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopRoute(
    viewModel: ShopViewModel,
    onBack: () -> Unit,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    voiceoverController: VoiceoverController,
    onPlayAudio: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collectLatest { message ->
            val cue = when {
                message.startsWith("Redeemed ") -> "sfx_arcade_coin_insert"
                message.startsWith("Purchased ") || message.startsWith("Sold ") -> "shop_transaction"
                message.startsWith("Equipped ") -> "equip_item"
                else -> "error"
            }
            onPlayAudio(cue)
            snackbarHostState.showSnackbar(message)
        }
    }

    ShopScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBuy = viewModel::buyItem,
        onSell = viewModel::sellItem,
        onEquipPurchased = viewModel::equipPurchasedItem,
        onSelectTopic = { topicId ->
            onPlayAudio("confirm")
            viewModel.playSmalltalk(topicId)
        },
        onTabSelected = { tab ->
            if (tab != state.activeTab) onPlayAudio("tab_switch")
            viewModel.switchTab(tab)
        },
        onBack = onBack,
        highContrastMode = highContrastMode,
        largeTouchTargets = largeTouchTargets,
        voiceoverController = voiceoverController
    )
}

private data class ShopColors(
    val accent: Color,
    val accentAlt: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val danger: Color
)

private data class PendingEquipBanner(
    val itemId: String,
    val itemName: String,
    val characterId: String,
    val characterName: String,
    val isUpgrade: Boolean
)

@Composable
private fun rememberShopColors(highContrastMode: Boolean): ShopColors {
    val scheme = MaterialTheme.colorScheme
    return remember(highContrastMode, scheme) {
        val accent = if (highContrastMode) Color(0xFFFFD54F) else Color(0xFFFFC857)
        val accentAlt = if (highContrastMode) Color(0xFF64D2FF) else Color(0xFF67E8F9)
        val cardTop = if (highContrastMode) Color(0xFF15253B) else Color(0xEA111C2D)
        val cardBottom = if (highContrastMode) Color(0xFF0E1828) else Color(0xF2090F1A)
        val border = if (highContrastMode) Color.White.copy(alpha = 0.40f) else Color(0xFF3B5878).copy(alpha = 0.50f)
        ShopColors(
            accent = accent,
            accentAlt = accentAlt,
            cardTop = cardTop,
            cardBottom = cardBottom,
            border = border,
            textPrimary = Color(0xFFF6FAFD),
            textSecondary = Color(0xFFA8BDD2),
            danger = if (highContrastMode) Color(0xFFFF6B6B) else Color(0xFFFF7A70)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopScreen(
    state: ShopUiState,
    snackbarHostState: SnackbarHostState,
    onBuy: (String, Int) -> Boolean,
    onSell: (String, Int) -> Unit,
    onEquipPurchased: (String, String) -> Boolean,
    onSelectTopic: (String) -> Unit,
    onTabSelected: (ShopTab) -> Unit,
    onBack: () -> Unit,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    voiceoverController: VoiceoverController
) {
    val colors = rememberShopColors(highContrastMode)
    var lastVoiceLineId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.conversationLog) {
        val voiceEntry = state.conversationLog.lastOrNull { !it.voiceCue.isNullOrBlank() }
        val entryId = voiceEntry?.id
        val cue = voiceEntry?.voiceCue
        if (entryId != null && cue != null) {
            if (lastVoiceLineId == null) {
                lastVoiceLineId = entryId
            } else if (entryId != lastVoiceLineId) {
                lastVoiceLineId = entryId
                voiceoverController.enqueue(cue)
            }
        }
    }

    var selectedCategory by remember { mutableStateOf(ShopItemCategory.ALL) }
    var pendingBulkPurchase by remember { mutableStateOf<String?>(null) }
    var pendingBulkSale by remember { mutableStateOf<String?>(null) }
    var equipBanner by remember { mutableStateOf<PendingEquipBanner?>(null) }

    val presentCategories = remember(state.activeTab, state.itemsForSale, state.sellInventory) {
        val cats = if (state.activeTab == ShopTab.BUY) {
            state.itemsForSale.map { it.category }.toSet()
        } else {
            state.sellInventory.map { it.category }.toSet()
        }
        buildList {
            add(ShopItemCategory.ALL)
            if (ShopItemCategory.GEAR in cats) add(ShopItemCategory.GEAR)
            if (ShopItemCategory.MODS in cats) add(ShopItemCategory.MODS)
            if (ShopItemCategory.SUPPLIES in cats) add(ShopItemCategory.SUPPLIES)
        }
    }
    LaunchedEffect(presentCategories) {
        if (selectedCategory !in presentCategories) {
            selectedCategory = ShopItemCategory.ALL
        }
    }
    val filteredStock = remember(state.itemsForSale, selectedCategory) {
        if (selectedCategory == ShopItemCategory.ALL) state.itemsForSale
        else state.itemsForSale.filter { it.category == selectedCategory }
    }
    val filteredSell = remember(state.sellInventory, selectedCategory) {
        if (selectedCategory == ShopItemCategory.ALL) state.sellInventory
        else state.sellInventory.filter { it.category == selectedCategory }
    }
    val stockListState = rememberLazyListState()
    val sellListState = rememberLazyListState()
    LaunchedEffect(selectedCategory, state.activeTab) {
        stockListState.scrollToItem(0)
        sellListState.scrollToItem(0)
    }

    fun executeBuy(item: ShopItemUi, quantity: Int) {
        if (!onBuy(item.id, quantity)) return
        val recCharId = item.recommendedEquipCharacterId
        val recCharName = item.recommendedEquipCharacterName
        equipBanner = if (!item.stackable && recCharId != null && recCharName != null) {
            PendingEquipBanner(
                itemId = item.id,
                itemName = item.name,
                characterId = recCharId,
                characterName = recCharName,
                isUpgrade = item.recommendedEquipIsUpgrade
            )
        } else {
            null
        }
    }

    BackHandler(enabled = true) {
        when {
            pendingBulkPurchase != null -> pendingBulkPurchase = null
            pendingBulkSale != null -> pendingBulkSale = null
            else -> onBack()
        }
    }

    StationBackground(
        highContrastMode = highContrastMode,
        backgroundRes = R.drawable.shop_contraband_background
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Surface(
                        color = Color(0xF507121C),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.accent),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(data.visuals.message, Modifier.weight(1f), color = Color(0xFFE9F0F2))
                            TextButton(onClick = { data.dismiss() }) {
                                Text("Dismiss", color = colors.accent)
                            }
                        }
                    }
                }
            },
            containerColor = Color.Transparent
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(bottom = innerPadding.calculateBottomPadding())
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Slim Unified Top Bar: Back + Shop Title + Balance Pill on one line
                ShopUnifiedHeader(
                    shopName = state.shopName.ifBlank { "Shop" },
                    isTokenCurrency = state.isTokenCurrency,
                    credits = state.credits,
                    currencyShortLabel = state.currencyShortLabel,
                    colors = colors,
                    largeTouchTargets = largeTouchTargets,
                    onBack = onBack
                )

                // 2. Single-row Buy/Sell toggle + Category Filter Chips
                ShopFilterBar(
                    activeTab = state.activeTab,
                    allowSell = state.allowSell,
                    presentCategories = presentCategories,
                    selectedCategory = selectedCategory,
                    colors = colors,
                    largeTouchTargets = largeTouchTargets,
                    onTabSelected = { tab ->
                        equipBanner = null
                        onTabSelected(tab)
                    },
                    onCategorySelected = { selectedCategory = it }
                )

                // 3. Open Edge-to-Edge Scrollable Stock List (no heavy wrapper box!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        state.unavailableMessage != null -> {
                            ShopEmptyState(message = requireNotNull(state.unavailableMessage), colors = colors)
                        }
                        state.activeTab == ShopTab.BUY && filteredStock.isEmpty() -> {
                            ShopEmptyState(
                                message = if (selectedCategory == ShopItemCategory.ALL) "Nothing for sale right now."
                                else "No ${selectedCategory.label.lowercase()} stocked here.",
                                colors = colors
                            )
                        }
                        state.activeTab == ShopTab.SELL && filteredSell.isEmpty() -> {
                            ShopEmptyState(
                                message = if (selectedCategory == ShopItemCategory.ALL) "You have nothing to sell."
                                else "No ${selectedCategory.label.lowercase()} to sell.",
                                colors = colors
                            )
                        }
                        state.activeTab == ShopTab.BUY -> {
                            LazyColumn(
                                state = stockListState,
                                modifier = Modifier.fillMaxSize().testTag("shop-buy-list"),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                                contentPadding = PaddingValues(bottom = 14.dp)
                            ) {
                                items(filteredStock, key = { it.id }) { item ->
                                    ShopItemCard(
                                        item = item,
                                        currencyLabel = state.currencyLabel,
                                        isTokenCurrency = state.isTokenCurrency,
                                        onQuickBuy = { executeBuy(item, 1) },
                                        onRequestBulk = { pendingBulkPurchase = item.id },
                                        colors = colors,
                                        largeTouchTargets = largeTouchTargets
                                    )
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                state = sellListState,
                                modifier = Modifier.fillMaxSize().testTag("shop-sell-list"),
                                verticalArrangement = Arrangement.spacedBy(9.dp),
                                contentPadding = PaddingValues(bottom = 14.dp)
                            ) {
                                items(filteredSell, key = { it.id }) { item ->
                                    SellItemCard(
                                        item = item,
                                        onQuickSell = { onSell(item.id, 1) },
                                        onRequestBulk = { pendingBulkSale = item.id },
                                        colors = colors,
                                        largeTouchTargets = largeTouchTargets
                                    )
                                }
                            }
                        }
                    }
                }

                // Instant 1-tap Equip Now banner right after purchasing a gear upgrade
                AnimatedVisibility(
                    visible = equipBanner != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 }
                ) {
                    equipBanner?.let { banner ->
                        val bannerAccent = if (banner.isUpgrade) Color(0xFF34D399) else colors.accentAlt
                        val bannerBg = if (banner.isUpgrade) Color(0xF0081F1D) else Color(0xF0081A26)
                        val bannerGlow = if (banner.isUpgrade) Color(0x3310B981) else Color(0x2E38BDF8)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bannerBg,
                            border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.72f)),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(bannerGlow, Color.Transparent)
                                        )
                                    )
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Bought ${banner.itemName}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFECFDF5),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        onEquipPurchased(banner.itemId, banner.characterId)
                                        equipBanner = null
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = bannerAccent,
                                        contentColor = Color(0xFF052016)
                                    ),
                                    modifier = Modifier.heightIn(min = 34.dp)
                                ) {
                                    Text(
                                        text = "Equip on ${banner.characterName}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                                IconButton(
                                    onClick = { equipBanner = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss equip prompt",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Standard Compact Bare Rim Dialogue Box + Merchant Smalltalk Pills
                ShopDialogueBar(
                    lines = state.conversationLog,
                    topics = state.smalltalkTopics,
                    shopName = state.shopName,
                    portraitPath = state.portraitPath,
                    colors = colors,
                    largeTouchTargets = largeTouchTargets,
                    onSelectTopic = onSelectTopic,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    val bulkPurchase = state.itemsForSale.firstOrNull { it.id == pendingBulkPurchase && it.maxQuantity > 0 }
    LaunchedEffect(pendingBulkPurchase, bulkPurchase) {
        if (bulkPurchase == null) pendingBulkPurchase = null
    }
    bulkPurchase?.let { target ->
        val verb = if (state.isTokenCurrency) "Redeem" else "Buy"
        QuantityPickerDialog(
            title = "$verb ${target.name}",
            unitPrice = target.price,
            glyph = if (state.isTokenCurrency) "★" else "◈",
            maxQuantity = target.maxQuantity,
            confirmLabel = verb,
            onConfirm = { quantity ->
                executeBuy(target, quantity)
                pendingBulkPurchase = null
            },
            onDismiss = { pendingBulkPurchase = null },
            highContrastMode = highContrastMode,
            largeTouchTargets = largeTouchTargets
        )
    }
    val bulkSale = state.sellInventory.firstOrNull { it.id == pendingBulkSale && it.canSell }
    LaunchedEffect(pendingBulkSale, bulkSale) {
        if (bulkSale == null) pendingBulkSale = null
    }
    bulkSale?.let { target ->
        QuantityPickerDialog(
            title = "Sell ${target.name}",
            unitPrice = target.price,
            glyph = "◈",
            maxQuantity = target.quantity,
            confirmLabel = "Sell",
            onConfirm = { quantity ->
                onSell(target.id, quantity)
                pendingBulkSale = null
            },
            onDismiss = { pendingBulkSale = null },
            highContrastMode = highContrastMode,
            largeTouchTargets = largeTouchTargets
        )
    }
}

@Composable
private fun ShopUnifiedHeader(
    shopName: String,
    isTokenCurrency: Boolean,
    credits: Int,
    currencyShortLabel: String,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    onBack: () -> Unit
) {
    val balanceScale = remember { Animatable(1f) }
    var lastBalance by remember { mutableIntStateOf(credits) }
    LaunchedEffect(credits) {
        if (credits != lastBalance) {
            lastBalance = credits
            balanceScale.snapTo(1.12f)
            balanceScale.animateTo(1f, animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f))
        }
    }
    val glyph = if (isTokenCurrency) "★" else "◈"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = Color(0xCC0D1826),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
            modifier = Modifier
                .size(if (largeTouchTargets) 44.dp else 36.dp)
                .semantics { contentDescription = "Close Shop" }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = shopName,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xEB161007),
            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.62f)),
            shadowElevation = 4.dp,
            modifier = Modifier.graphicsLayer {
                scaleX = balanceScale.value
                scaleY = balanceScale.value
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = glyph,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = colors.accent
                )
                Text(
                    text = credits.toString(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFFFFF4D4)
                )
                Text(
                    text = currencyShortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.accent.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun ShopFilterBar(
    activeTab: ShopTab,
    allowSell: Boolean,
    presentCategories: List<ShopItemCategory>,
    selectedCategory: ShopItemCategory,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    onTabSelected: (ShopTab) -> Unit,
    onCategorySelected: (ShopItemCategory) -> Unit
) {
    val pillHeight = if (largeTouchTargets) 40.dp else 34.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (allowSell) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xE6080E18),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ShopModeChip(
                        label = "Buy",
                        selected = activeTab == ShopTab.BUY,
                        activeBg = colors.accent,
                        activeFg = Color(0xFF1A1105),
                        minHeight = pillHeight - 6.dp,
                        onClick = { onTabSelected(ShopTab.BUY) }
                    )
                    ShopModeChip(
                        label = "Sell",
                        selected = activeTab == ShopTab.SELL,
                        activeBg = colors.accentAlt,
                        activeFg = Color(0xFF07141E),
                        minHeight = pillHeight - 6.dp,
                        onClick = { onTabSelected(ShopTab.SELL) }
                    )
                }
            }
        }
        if (presentCategories.size > 2) {
            val activeAccent = if (activeTab == ShopTab.SELL) colors.accentAlt else colors.accent
            val activeText = if (activeTab == ShopTab.SELL) Color(0xFFCFFAFE) else Color(0xFFFFE5B4)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                presentCategories.forEach { category ->
                    val selected = category == selectedCategory
                    Surface(
                        onClick = { onCategorySelected(category) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) activeAccent.copy(alpha = 0.18f) else Color(0xB8080E18),
                        border = BorderStroke(
                            1.dp,
                            if (selected) activeAccent.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.heightIn(min = pillHeight)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (selected) activeText else colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopModeChip(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    minHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) activeBg else Color.Transparent,
        modifier = Modifier.heightIn(min = minHeight)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = if (selected) activeFg else Color(0xFF9AB0C4)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopItemCard(
    item: ShopItemUi,
    currencyLabel: String,
    isTokenCurrency: Boolean,
    onQuickBuy: () -> Unit,
    onRequestBulk: () -> Unit,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier
) {
    val canBuy = item.canAfford && !item.locked && item.maxQuantity > 0
    val glyph = if (isTokenCurrency) "★" else "◈"
    val iconRimColor = when (item.category) {
        ShopItemCategory.GEAR -> colors.accent.copy(alpha = 0.52f)
        ShopItemCategory.MODS -> colors.accentAlt.copy(alpha = 0.52f)
        else -> Color(0xFF4ADE80).copy(alpha = 0.42f)
    }
    val iconPainter = rememberItemIconPainter(
        itemId = item.id,
        fallbackType = item.itemType,
        explicitIconPath = item.iconPath
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            when {
                item.locked -> colors.danger.copy(alpha = 0.35f)
                canBuy -> colors.accent.copy(alpha = 0.36f)
                else -> Color.White.copy(alpha = 0.11f)
            }
        ),
        shadowElevation = 5.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(colors.cardTop, colors.cardBottom)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Real Item Icon Tile with Owned ×N pill
                Box(modifier = Modifier.size(52.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xF0060B12),
                        border = BorderStroke(1.dp, iconRimColor),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        listOf(iconRimColor.copy(alpha = 0.22f), Color.Transparent)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = iconPainter,
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer { alpha = if (item.locked) 0.45f else 1f }
                            )
                        }
                    }
                    if (item.ownedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xF509131F),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 4.dp, y = 4.dp)
                        ) {
                            Text(
                                text = "×${item.ownedCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color(0xFFE2EEF8),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = if (item.locked) colors.textSecondary else colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.rotating) {
                            Surface(
                                color = colors.accentAlt.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, colors.accentAlt.copy(alpha = 0.50f))
                            ) {
                                Text(
                                    text = "Rotating",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.5.sp
                                    ),
                                    color = colors.accentAlt,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    item.description?.takeIf { it.isNotBlank() }?.let { description ->
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.sp,
                                lineHeight = 16.5.sp
                            ),
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    item.passiveText?.takeIf { it.isNotBlank() }?.let { passive ->
                        Text(
                            text = "★ $passive",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color(0xFFFFD875),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom row: Crew stat upgrade chips / owned status + 1-tap Buy (and ×N bulk)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    when {
                        item.locked -> {
                            Text(
                                text = item.lockedMessage ?: "Currently unavailable",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.danger,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        item.upgradeChips.isNotEmpty() -> {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                item.upgradeChips.forEach { chip ->
                                    val chipColor = if (chip.isUpgrade) Color(0xFF34D399) else Color(0xFF94A3B8)
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = chipColor.copy(alpha = if (chip.isUpgrade) 0.16f else 0.08f),
                                        border = BorderStroke(
                                            0.9.dp,
                                            chipColor.copy(alpha = if (chip.isUpgrade) 0.50f else 0.22f)
                                        )
                                    ) {
                                        Text(
                                            text = if (chip.isUpgrade) "${chip.label} ▲" else chip.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = if (chip.isUpgrade) Color(0xFF6EE7B7) else Color(0xFF9CB0C4),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        !item.canAfford -> {
                            Text(
                                text = "Need ${item.price} ${currencyLabel.lowercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (canBuy && item.stackable && item.maxQuantity > 1) {
                        Surface(
                            onClick = onRequestBulk,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.44f)),
                            modifier = Modifier
                                .heightIn(min = if (largeTouchTargets) 44.dp else 36.dp)
                                .semantics { contentDescription = "Buy multiple ${item.name}" }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "×N",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFFFFE29A)
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onQuickBuy,
                        enabled = canBuy,
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = Color(0xFF1B1105),
                            disabledContainerColor = Color.White.copy(alpha = 0.09f),
                            disabledContentColor = colors.textSecondary.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .heightIn(min = if (largeTouchTargets) 44.dp else 36.dp)
                            .widthIn(min = 76.dp)
                            .semantics {
                                contentDescription = if (isTokenCurrency) "Redeem ${item.name} for ${item.price}"
                                else "Buy ${item.name} for ${item.price}"
                            }
                    ) {
                        Text(
                            text = "$glyph ${item.price}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SellItemCard(
    item: SellItemUi,
    onQuickSell: () -> Unit,
    onRequestBulk: () -> Unit,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier
) {
    val iconPainter = rememberItemIconPainter(
        itemId = item.id,
        fallbackType = item.itemType,
        explicitIconPath = item.iconPath
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.Transparent,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(
            1.dp,
            if (item.canSell) colors.accentAlt.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.10f)
        ),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(colors.cardTop, colors.cardBottom)))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Box(modifier = Modifier.size(46.dp)) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = Color(0xF0060B12),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            painter = iconPainter,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(36.dp)
                                .graphicsLayer { alpha = if (item.canSell) 1f else 0.50f }
                        )
                    }
                }
                if (item.ownedCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xF509131F),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 4.dp, y = 4.dp)
                    ) {
                        Text(
                            text = "×${item.ownedCount}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFE2EEF8),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (item.canSell) colors.textPrimary else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!item.equippedBy.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0x24FBBF24),
                        border = BorderStroke(0.9.dp, Color(0x66FBBF24))
                    ) {
                        Text(
                            text = "Equipped · ${item.equippedBy}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = Color(0xFFFCD34D),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
                        )
                    }
                } else {
                    Text(
                        text = item.reason ?: if (item.quantity < item.ownedCount) {
                            "${item.quantity} available to sell"
                        } else {
                            "Resale: ◈ ${item.price} each"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.canSell) colors.textSecondary else colors.danger.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (item.canSell) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (item.quantity > 1) {
                        Surface(
                            onClick = onRequestBulk,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.07f),
                            border = BorderStroke(1.dp, colors.accentAlt.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .heightIn(min = if (largeTouchTargets) 44.dp else 36.dp)
                                .semantics { contentDescription = "Sell multiple ${item.name}" }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "×N",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.accentAlt
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = onQuickSell,
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accentAlt.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.accentAlt.copy(alpha = 0.62f)),
                        modifier = Modifier
                            .heightIn(min = if (largeTouchTargets) 44.dp else 36.dp)
                            .semantics { contentDescription = "Sell ${item.name} for ${item.price}" }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+◈ ${item.price}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color(0xFFA5F3FC)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopDialogueBar(
    lines: List<ShopDialogueLineUi>,
    topics: List<ShopDialogueTopicUi>,
    shopName: String,
    portraitPath: String?,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    onSelectTopic: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (lines.isEmpty() && topics.isEmpty()) return
    var lineIndex by remember(lines) { mutableIntStateOf(0) }
    var activeTopicId by remember { mutableStateOf<String?>(null) }
    val safeIndex = lineIndex.coerceIn(0, (lines.lastIndex).coerceAtLeast(0))
    val line = lines.getOrNull(safeIndex)
    val hasMoreLines = line != null && safeIndex < lines.lastIndex

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (line != null) {
            val speaker = line.speaker?.takeIf { it.isNotBlank() } ?: shopName.ifBlank { "Shopkeeper" }
            com.example.starborn.feature.exploration.ui.DialogueOverlay(
                dialogue = com.example.starborn.feature.exploration.viewmodel.DialogueUi(
                    com.example.starborn.domain.model.DialogueLine(id = line.id, speaker = speaker, text = line.text),
                    portrait = portraitPath,
                    voiceCue = null,
                    skipTypewriter = true
                ),
                choices = emptyList(),
                onAdvance = {
                    if (hasMoreLines) lineIndex += 1
                },
                onChoice = {},
                onPlayVoice = {},
                canDismissByTap = hasMoreLines,
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (topics.isNotEmpty()) {
            val topicHeight = if (largeTouchTargets) 36.dp else 30.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                topics.forEach { topic ->
                    val selected = activeTopicId == topic.id
                    Surface(
                        onClick = {
                            activeTopicId = topic.id
                            onSelectTopic(topic.id)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) colors.accentAlt.copy(alpha = 0.18f) else Color(0xCC0A1320),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.accentAlt.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.16f)
                        ),
                        modifier = Modifier
                            .heightIn(min = topicHeight)
                            .testTag("shop-topic-${topic.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = topic.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                color = if (selected) Color(0xFFCFFAFE) else colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopEmptyState(
    message: String,
    colors: ShopColors
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun QuantityPickerDialog(
    title: String,
    unitPrice: Int,
    glyph: String,
    maxQuantity: Int,
    confirmLabel: String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean
) {
    val safeMax = maxQuantity.coerceAtLeast(1)
    var quantity by remember(title, safeMax) { mutableIntStateOf(2.coerceAtMost(safeMax)) }
    val colors = rememberShopColors(highContrastMode)
    val stepButtonSize = if (largeTouchTargets) 48.dp else 40.dp

    com.example.starborn.ui.components.StarbornDialog(
        onDismissRequest = onDismiss,
        title = title,
        kicker = "Bulk Order",
        tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
        content = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$glyph $unitPrice each · Max $safeMax",
                    style = MaterialTheme.typography.bodySmall,
                    color = com.example.starborn.ui.components.StarbornDialogTokens.Muted
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity -= 1 },
                            enabled = quantity > 1,
                            modifier = Modifier.size(stepButtonSize)
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity", tint = Color.White)
                        }
                    }
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontFeatureSettings = "tnum"
                        ),
                        color = com.example.starborn.ui.components.StarbornDialogTokens.Gold
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        IconButton(
                            onClick = { if (quantity < safeMax) quantity += 1 },
                            enabled = quantity < safeMax,
                            modifier = Modifier.size(stepButtonSize)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase quantity", tint = Color.White)
                        }
                    }
                    Surface(
                        onClick = { quantity = safeMax },
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Max",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        },
        actions = {
            com.example.starborn.ui.components.StarbornDialogActionRow(
                primaryLabel = "$confirmLabel ×$quantity · $glyph ${quantity.toLong() * unitPrice}",
                onPrimary = { onConfirm(quantity) },
                tone = com.example.starborn.ui.components.StarbornDialogTone.GOLD,
                dismissLabel = "Cancel",
                onDismiss = onDismiss
            )
        }
    )
}
