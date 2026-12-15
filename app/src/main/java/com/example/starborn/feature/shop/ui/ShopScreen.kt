package com.example.starborn.feature.shop.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.R
import com.example.starborn.domain.audio.VoiceoverController
import com.example.starborn.feature.common.ui.StationBackground
import com.example.starborn.feature.common.ui.StationHeader
import com.example.starborn.feature.shop.SellItemUi
import com.example.starborn.feature.shop.ShopDialogueLineUi
import com.example.starborn.feature.shop.ShopItemUi
import com.example.starborn.feature.shop.ShopTab
import com.example.starborn.feature.shop.ShopUiState
import com.example.starborn.feature.shop.ShopViewModel
import com.example.starborn.ui.background.rememberAssetPainter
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

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { message ->
            val cue = when {
                message.startsWith("Redeemed ") -> "sfx_arcade_coin_insert"
                message.startsWith("Purchased ") || message.startsWith("Sold ") -> "shop_transaction"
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
    val panel: Color,
    val card: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val danger: Color
)

@Composable
private fun rememberShopColors(highContrastMode: Boolean): ShopColors {
    val scheme = MaterialTheme.colorScheme
    return remember(highContrastMode, scheme) {
        val accent = if (highContrastMode) Color(0xFFFFD54F) else Color(0xFFFFC857)
        val accentAlt = if (highContrastMode) Color(0xFF64D2FF) else Color(0xFF5EE6F2)
        val panel = if (highContrastMode) Color(0xFF0C1522).copy(alpha = 0.98f) else Color(0xFF0D1929).copy(alpha = 0.92f)
        val card = if (highContrastMode) Color(0xFF14243B) else Color(0xFF132238).copy(alpha = 0.92f)
        val border = if (highContrastMode) Color.White.copy(alpha = 0.40f) else Color(0xFF3B5878).copy(alpha = 0.55f)
        ShopColors(
            accent = accent,
            accentAlt = accentAlt,
            panel = panel,
            card = card,
            border = border,
            textPrimary = Color.White,
            textSecondary = Color(0xFFB8D0E8),
            danger = if (highContrastMode) Color(0xFFFF6B6B) else scheme.error
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShopScreen(
    state: ShopUiState,
    snackbarHostState: SnackbarHostState,
    onBuy: (String, Int) -> Unit,
    onSell: (String, Int) -> Unit,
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
    var pendingPurchase by remember { mutableStateOf<ShopItemUi?>(null) }
    var pendingSale by remember { mutableStateOf<SellItemUi?>(null) }

    BackHandler(enabled = true) {
        when {
            pendingPurchase != null -> pendingPurchase = null
            pendingSale != null -> pendingSale = null
            else -> onBack()
        }
    }

    StationBackground(
        highContrastMode = highContrastMode,
        backgroundRes = R.drawable.shop_contraband_background
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) { data ->
                Surface(color = Color(0xFF07121C), shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFFFFCF7B)), modifier = Modifier.padding(12.dp)) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(data.visuals.message, Modifier.weight(1f), color = Color(0xFFE9F0F2))
                        TextButton(onClick = { data.dismiss() }) { Text("Dismiss", color = Color(0xFFFFCF7B)) }
                    }
                }
            } },
            containerColor = Color.Transparent,
            topBar = {
                StationHeader(
                    title = state.shopName.ifBlank { "Shop" },
                    iconRes = R.drawable.shop_icon,
                    onBack = onBack,
                    highContrastMode = highContrastMode,
                    largeTouchTargets = largeTouchTargets,
                    actionContentDescription = "Close Shop"
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShopControlPanel(
                    activeTab = state.activeTab,
                    credits = state.credits,
                    currencyLabel = state.currencyLabel,
                    currencyShortLabel = state.currencyShortLabel,
                    isTokenCurrency = state.isTokenCurrency,
                    allowSell = state.allowSell,
                    onTabSelected = onTabSelected,
                    colors = colors,
                    largeTouchTargets = largeTouchTargets
                )

                ShopInventoryPanel(
                    activeTab = state.activeTab,
                    isTokenCurrency = state.isTokenCurrency,
                    itemCount = if (state.activeTab == ShopTab.BUY) state.itemsForSale.size else state.sellInventory.size,
                    colors = colors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        state.unavailableMessage != null -> {
                            ShopEmptyState(message = requireNotNull(state.unavailableMessage), colors = colors)
                        }
                        state.activeTab == ShopTab.BUY && state.itemsForSale.isEmpty() -> {
                            ShopEmptyState(message = "Nothing for sale right now.", colors = colors)
                        }
                        state.activeTab == ShopTab.SELL && state.sellInventory.isEmpty() -> {
                            ShopEmptyState(message = "You have nothing to sell.", colors = colors)
                        }
                        state.activeTab == ShopTab.BUY -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(state.itemsForSale, key = { it.id }) { item ->
                                    ShopItemCard(
                                        item = item,
                                        currencyLabel = state.currencyLabel,
                                        isTokenCurrency = state.isTokenCurrency,
                                        onRequestQuantity = { pendingPurchase = it },
                                        colors = colors,
                                        largeTouchTargets = largeTouchTargets
                                    )
                                }
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(state.sellInventory, key = { it.id }) { item ->
                                    SellItemCard(
                                        item = item,
                                        onRequestQuantity = { pendingSale = it },
                                        colors = colors,
                                        largeTouchTargets = largeTouchTargets
                                    )
                                }
                            }
                        }
                    }
                }

                ShopDialogueBar(
                    lines = state.conversationLog,
                    shopName = state.shopName,
                    portraitPath = state.portraitPath,
                    colors = colors,
                    largeTouchTargets = largeTouchTargets,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    pendingPurchase?.let { target ->
        val verb = if (state.isTokenCurrency) "Redeem" else "Buy"
        QuantityPickerDialog(
            title = "$verb ${target.name}",
            maxQuantity = target.maxQuantity,
            confirmLabel = verb,
            onConfirm = { quantity ->
                onBuy(target.id, quantity)
                pendingPurchase = null
            },
            onDismiss = { pendingPurchase = null },
            highContrastMode = highContrastMode,
            largeTouchTargets = largeTouchTargets
        )
    }
    pendingSale?.let { target ->
        QuantityPickerDialog(
            title = "Sell ${target.name}",
            maxQuantity = target.quantity,
            confirmLabel = "Sell",
            onConfirm = { quantity ->
                onSell(target.id, quantity)
                pendingSale = null
            },
            onDismiss = { pendingSale = null },
            highContrastMode = highContrastMode,
            largeTouchTargets = largeTouchTargets
        )
    }
}

@Composable
private fun ShopControlPanel(
    activeTab: ShopTab,
    credits: Int,
    currencyLabel: String,
    currencyShortLabel: String,
    isTokenCurrency: Boolean,
    allowSell: Boolean,
    onTabSelected: (ShopTab) -> Unit,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.panel,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = 0.15f),
                            colors.accentAlt.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CreditsPill(
                    credits = credits,
                    currencyLabel = currencyLabel,
                    currencyShortLabel = currencyShortLabel,
                    isTokenCurrency = isTokenCurrency,
                    colors = colors,
                    modifier = Modifier.weight(1f)
                )
            }
            if (allowSell) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShopTabSelector(
                        activeTab = activeTab,
                        onTabSelected = onTabSelected,
                        modifier = Modifier.weight(1f),
                        colors = colors,
                        largeTouchTargets = largeTouchTargets
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopInventoryPanel(
    activeTab: ShopTab,
    isTokenCurrency: Boolean,
    itemCount: Int,
    colors: ShopColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val title = when {
        isTokenCurrency -> "Prize Catalog"
        activeTab == ShopTab.BUY -> "Available Stock"
        else -> "Buyback Manifest"
    }
    Surface(
        modifier = modifier,
        color = colors.panel,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.accentAlt.copy(alpha = 0.08f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.16f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    color = colors.accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$itemCount LISTED",
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = 0.55f),
                                colors.accentAlt.copy(alpha = 0.24f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

@Composable
private fun ShopItemCard(
    item: ShopItemUi,
    currencyLabel: String,
    isTokenCurrency: Boolean,
    onRequestQuantity: (ShopItemUi) -> Unit,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier
) {
    val canBuy = item.canAfford && !item.locked && item.maxQuantity > 0
    val availabilityText = when {
        item.locked -> item.lockedMessage ?: "Currently unavailable"
        item.maxQuantity <= 0 -> "Not enough ${currencyLabel.lowercase()}"
        else -> "Can claim up to ${item.maxQuantity.coerceAtLeast(0)}"
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (canBuy) colors.accent.copy(alpha = 0.45f) else colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (canBuy) 0.14f else 0.04f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.rotating) {
                            Surface(
                                color = colors.accentAlt.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, colors.accentAlt.copy(alpha = 0.50f))
                            ) {
                                Text(
                                    text = "FRESH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.accentAlt,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    item.description?.takeIf { it.isNotBlank() }?.let { description ->
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    item.passiveText?.takeIf { it.isNotBlank() }?.let { passive ->
                        Surface(
                            color = Color(0xFFFFC857).copy(alpha = 0.13f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFC857).copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "★ PASSIVE: $passive",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFFFFD875),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                PriceChip(
                    price = item.price,
                    currencyLabel = currencyLabel,
                    isTokenCurrency = isTokenCurrency,
                    colors = colors
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = availabilityText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (item.locked) colors.danger else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { onRequestQuantity(item) },
                    enabled = canBuy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color(0xFF181008),
                        disabledContainerColor = Color.White.copy(alpha = 0.10f),
                        disabledContentColor = colors.textSecondary
                    ),
                    modifier = Modifier
                        .heightIn(min = if (largeTouchTargets) 52.dp else 42.dp)
                        .widthIn(min = 104.dp)
                ) {
                    Text(text = if (isTokenCurrency) "Redeem" else "Buy", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PriceChip(
    price: Int,
    colors: ShopColors,
    modifier: Modifier = Modifier,
    currencyLabel: String = "Credits",
    isTokenCurrency: Boolean = false
) {
    val glyph = if (isTokenCurrency) "★" else "◈"
    Surface(
        modifier = modifier,
        color = Color(0xFF08121D),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.50f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "$glyph $price",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.accent
            )
            Text(
                text = currencyLabel.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = colors.textSecondary
            )
        }
    }
}

@Composable
private fun SellItemCard(
    item: SellItemUi,
    onRequestQuantity: (SellItemUi) -> Unit,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier
) {
    val canSell = item.canSell && item.quantity > 0
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.card,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (canSell) colors.accentAlt.copy(alpha = 0.40f) else colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            colors.accentAlt.copy(alpha = if (canSell) 0.12f else 0.04f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.description?.takeIf { it.isNotBlank() }?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                PriceChip(price = item.price, colors = colors)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "In pack: ${item.quantity}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    val reason = item.reason
                    if (!item.canSell && reason != null) {
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.danger,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Button(
                    onClick = { onRequestQuantity(item) },
                    enabled = canSell,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentAlt,
                        contentColor = Color(0xFF061014),
                        disabledContainerColor = Color.White.copy(alpha = 0.10f),
                        disabledContentColor = colors.textSecondary
                    ),
                    modifier = Modifier
                        .heightIn(min = if (largeTouchTargets) 52.dp else 42.dp)
                        .widthIn(min = 104.dp)
                ) {
                    Text("Sell", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ShopTabSelector(
    activeTab: ShopTab,
    onTabSelected: (ShopTab) -> Unit,
    modifier: Modifier = Modifier,
    colors: ShopColors,
    largeTouchTargets: Boolean
) {
    val tabHeight = if (largeTouchTargets) 54.dp else 44.dp
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF071018).copy(alpha = 0.60f),
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(ShopTab.BUY to "Buy Stock", ShopTab.SELL to "Sell Items").forEach { (tab, label) ->
                val active = activeTab == tab
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = tabHeight)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onTabSelected(tab) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colors.accent.copy(alpha = 0.22f) else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (active) colors.accent.copy(alpha = 0.60f) else Color.Transparent
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) colors.accent else colors.textSecondary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditsPill(
    credits: Int,
    currencyLabel: String,
    currencyShortLabel: String,
    isTokenCurrency: Boolean,
    colors: ShopColors,
    modifier: Modifier = Modifier
) {
    val glyph = if (isTokenCurrency) "★" else "◈"
    Surface(
        modifier = modifier,
        color = Color(0xFF071018).copy(alpha = 0.70f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.50f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isTokenCurrency) "${currencyLabel.uppercase()} BALANCE" else "BALANCE",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$glyph $credits",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.accent
                )
                Text(
                    text = currencyShortLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.accent.copy(alpha = 0.85f),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ShopDialogueBar(
    lines: List<ShopDialogueLineUi>,
    shopName: String,
    portraitPath: String?,
    colors: ShopColors,
    largeTouchTargets: Boolean,
    modifier: Modifier = Modifier
) {
    val line = lines.lastOrNull() ?: return
    val speaker = line.speaker?.takeIf { it.isNotBlank() } ?: shopName.ifBlank { "Shopkeeper" }
    com.example.starborn.feature.exploration.ui.DialogueOverlay(
        dialogue = com.example.starborn.feature.exploration.viewmodel.DialogueUi(
            com.example.starborn.domain.model.DialogueLine(id = line.id, speaker = speaker, text = line.text),
            portrait = portraitPath, voiceCue = null),
        choices = emptyList(), onAdvance = {}, onChoice = {}, onPlayVoice = {},
        canDismissByTap = false, compact = true, modifier = modifier)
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
    maxQuantity: Int,
    confirmLabel: String,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean
) {
    val cappedMax = maxQuantity.coerceAtLeast(0)
    var quantity by remember(cappedMax) {
        mutableStateOf(if (cappedMax > 0) 1 else 0)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = quantity > 0 && cappedMax > 0,
                onClick = { onConfirm(quantity) },
                modifier = Modifier.heightIn(min = if (largeTouchTargets) 48.dp else 0.dp)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = if (largeTouchTargets) 48.dp else 0.dp)
            ) {
                Text("Cancel")
            }
        },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (cappedMax > 0) "Select quantity (max $cappedMax)" else "You cannot perform this action right now.",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = quantity > 1,
                        onClick = { quantity = (quantity - 1).coerceAtLeast(1) },
                        modifier = if (largeTouchTargets) Modifier.size(56.dp) else Modifier
                    ) {
                        Icon(imageVector = Icons.Filled.Remove, contentDescription = "Decrease")
                    }
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    IconButton(
                        enabled = quantity < cappedMax,
                        onClick = { quantity = (quantity + 1).coerceAtMost(cappedMax) },
                        modifier = if (largeTouchTargets) Modifier.size(56.dp) else Modifier
                    ) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = "Increase")
                    }
                }
            }
        }
    )
}
