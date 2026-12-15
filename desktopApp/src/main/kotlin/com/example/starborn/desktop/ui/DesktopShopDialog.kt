package com.example.starborn.desktop.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.ui.arcade.DesktopArcadeKeys
import com.example.starborn.domain.model.DialogueLine
import com.example.starborn.domain.model.Item
import com.example.starborn.feature.exploration.viewmodel.DialogueUi
import com.example.starborn.feature.shop.*
import kotlinx.coroutines.delay
import java.awt.event.KeyEvent

@Composable
fun DesktopShopDialog(
    services: DesktopAppServices,
    shopId: String? = null,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val runtime = remember(shopId) {
        ShopController(
            shopId = shopId.orEmpty(),
            shopCatalog = services.shopRepository,
            itemCatalog = services.itemRepository,
            inventoryService = services.inventoryService,
            sessionStore = services.sessionStore,
            parentScope = scope
        )
    }
    DisposableEffect(runtime) {
        onDispose { runtime.close() }
    }

    val ui by runtime.uiState.collectAsState()
    val session by services.sessionStore.state.collectAsState()
    val fonts = LocalStarbornFonts.current

    var selectedCategory by remember { mutableStateOf(ShopItemCategory.ALL) }
    var pendingEquip by remember { mutableStateOf<ShopItemUi?>(null) }
    var bulkPurchaseId by remember { mutableStateOf<String?>(null) }
    var bulkSaleId by remember { mutableStateOf<String?>(null) }
    var activeMessage by remember { mutableStateOf<String?>(null) }
    var showChatTab by remember { mutableStateOf(false) }

    val cue: (String) -> Unit = { cueName ->
        services.audioDriver.executeAll(services.audioRouter.commandsForUi(cueName))
    }

    LaunchedEffect(runtime) {
        runtime.messages.collect { msg ->
            activeMessage = msg
            val cueName = when {
                msg.startsWith("Redeemed ") -> "sfx_arcade_coin_insert"
                msg.startsWith("Purchased ") || msg.startsWith("Sold ") -> "shop_transaction"
                msg.startsWith("Equipped ") -> "equip_item"
                else -> "error"
            }
            cue(cueName)
        }
    }

    LaunchedEffect(activeMessage) {
        if (activeMessage != null) {
            delay(4000)
            activeMessage = null
        }
    }

    val catalogMap = remember(services) {
        services.itemRepository.allItems().associateBy { it.id }
    }

    val activeCharacter = session.partyMembers.firstOrNull() ?: "nova"

    val filteredBuyItems = remember(ui.itemsForSale, selectedCategory) {
        ui.itemsForSale.filter { selectedCategory == ShopItemCategory.ALL || it.category == selectedCategory }
    }
    val filteredSellItems = remember(ui.sellInventory, selectedCategory) {
        ui.sellInventory.filter { selectedCategory == ShopItemCategory.ALL || it.category == selectedCategory }
    }
    var selectedItemIndex by remember(ui.activeTab, selectedCategory, showChatTab) { mutableIntStateOf(0) }
    val buyListState = rememberLazyListState()
    val sellListState = rememberLazyListState()
    LaunchedEffect(selectedCategory) {
        buyListState.scrollToItem(0)
        sellListState.scrollToItem(0)
    }

    val bulkPurchase = ui.itemsForSale.firstOrNull { it.id == bulkPurchaseId && it.maxQuantity > 0 }
    val bulkSale = ui.sellInventory.firstOrNull { it.id == bulkSaleId && it.canSell }
    LaunchedEffect(bulkPurchaseId, bulkPurchase) {
        if (bulkPurchase == null) bulkPurchaseId = null
    }
    LaunchedEffect(bulkSaleId, bulkSale) {
        if (bulkSale == null) bulkSaleId = null
    }
    fun buy(item: ShopItemUi, quantity: Int) {
        if (runtime.buyItem(item.id, quantity)) {
            pendingEquip = item.takeIf { it.recommendedEquipCharacterId != null }
        }
    }

    // Keyboard navigation
    DesktopArcadeKeys { keyCode, pressed ->
        if (pressed && bulkPurchaseId == null && bulkSaleId == null) {
            when (keyCode) {
                KeyEvent.VK_1 -> {
                    val changed = showChatTab || ui.activeTab != ShopTab.BUY
                    showChatTab = false
                    runtime.switchTab(ShopTab.BUY)
                    if (changed) cue("tab_switch")
                }
                KeyEvent.VK_2 -> if (ui.allowSell) {
                    val changed = showChatTab || ui.activeTab != ShopTab.SELL
                    showChatTab = false
                    runtime.switchTab(ShopTab.SELL)
                    if (changed) cue("tab_switch")
                }
                KeyEvent.VK_3 -> {
                    if (ui.smalltalkTopics.isNotEmpty()) {
                        val changed = !showChatTab
                        showChatTab = true
                        if (changed) cue("tab_switch")
                    }
                }
                KeyEvent.VK_Q, KeyEvent.VK_OPEN_BRACKET -> if (!showChatTab) {
                    val filters = ShopItemCategory.entries
                    selectedCategory = filters[(selectedCategory.ordinal - 1 + filters.size) % filters.size]
                    cue("action_inspect")
                }
                KeyEvent.VK_E, KeyEvent.VK_CLOSE_BRACKET -> if (!showChatTab) {
                    val filters = ShopItemCategory.entries
                    selectedCategory = filters[(selectedCategory.ordinal + 1) % filters.size]
                    cue("action_inspect")
                }
                KeyEvent.VK_UP -> if (!showChatTab) {
                    val size = if (ui.activeTab == ShopTab.BUY) filteredBuyItems.size else filteredSellItems.size
                    if (size > 0) {
                        selectedItemIndex = (selectedItemIndex - 1 + size) % size
                        val listState = if (ui.activeTab == ShopTab.BUY) buyListState else sellListState
                        scope.launch { listState.animateScrollToItem(selectedItemIndex) }
                        cue("action_inspect")
                    }
                }
                KeyEvent.VK_DOWN -> if (!showChatTab) {
                    val size = if (ui.activeTab == ShopTab.BUY) filteredBuyItems.size else filteredSellItems.size
                    if (size > 0) {
                        selectedItemIndex = (selectedItemIndex + 1) % size
                        val listState = if (ui.activeTab == ShopTab.BUY) buyListState else sellListState
                        scope.launch { listState.animateScrollToItem(selectedItemIndex) }
                        cue("action_inspect")
                    }
                }
                KeyEvent.VK_ENTER -> if (!showChatTab) {
                    if (ui.activeTab == ShopTab.BUY) {
                        val item = filteredBuyItems.getOrNull(selectedItemIndex.coerceIn(0, (filteredBuyItems.size - 1).coerceAtLeast(0)))
                        if (item != null && !item.locked && item.canAfford && item.maxQuantity > 0) {
                            buy(item, 1)
                        }
                    } else {
                        val sell = filteredSellItems.getOrNull(selectedItemIndex.coerceIn(0, (filteredSellItems.size - 1).coerceAtLeast(0)))
                        if (sell != null && sell.canSell && sell.quantity > 0) {
                            runtime.sellItem(sell.id, 1)
                        }
                    }
                }
                KeyEvent.VK_ESCAPE -> {
                    onDismiss()
                }
            }
        }
    }

    LaunchedEffect(ui.activeTab, showChatTab) {
        if (ui.activeTab != ShopTab.BUY || showChatTab) pendingEquip = null
    }

    fun resolveEquippedItem(candidate: Item): Item? {
        val slot = when {
            candidate.type == "weapon" || candidate.equipment?.slot == "weapon" -> "weapon"
            candidate.type == "armor" || candidate.equipment?.slot == "armor" -> "armor"
            candidate.equipment?.slot != null -> candidate.equipment?.slot
            else -> null
        } ?: return null

        val equippedId = when (slot) {
            "weapon" -> session.equippedWeapons[activeCharacter]
            "armor" -> session.equippedArmors[activeCharacter]
            else -> session.equippedItems["$activeCharacter:$slot"] ?: session.equippedItems[slot]
        } ?: return null

        return catalogMap[equippedId]
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .width(920.dp)
                .height(650.dp)
                .testTag("desktop-shop-dialog"),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF07111D),
            border = BorderStroke(1.5.dp, Color(0xFF1E3A52)),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Header: Dealer Info + Credits Balance + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = ui.shopName.ifBlank { "Shop" },
                        color = Color.White,
                        fontFamily = fonts.orbitron,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )

                    // Credits Balance & Close Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0x22FFD54F),
                            border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.6f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "◈ %,d %s".format(ui.credits, ui.currencyLabel.uppercase()),
                                    color = Color(0xFFFFD54F),
                                    fontFamily = fonts.orbitron,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        DesktopKeyBadge(
                            keyGlyph = "Esc",
                            label = "Close",
                            onClick = onDismiss
                        )
                    }
                }

                HorizontalDivider(color = Color(0xFF162D42))

                // Navigation Row: Tabs (Buy / Sell / Chat) + Category Filters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Primary Tabs
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TabButton(
                            label = "BUY [1]",
                            count = ui.itemsForSale.size,
                            isSelected = !showChatTab && ui.activeTab == ShopTab.BUY,
                            onClick = {
                                val changed = showChatTab || ui.activeTab != ShopTab.BUY
                                showChatTab = false
                                runtime.switchTab(ShopTab.BUY)
                                if (changed) cue("tab_switch")
                            }
                        )

                        if (ui.allowSell) {
                            TabButton(
                                label = "SELL [2]",
                                count = ui.sellInventory.size,
                                isSelected = !showChatTab && ui.activeTab == ShopTab.SELL,
                                onClick = {
                                    val changed = showChatTab || ui.activeTab != ShopTab.SELL
                                    showChatTab = false
                                    runtime.switchTab(ShopTab.SELL)
                                    if (changed) cue("tab_switch")
                                }
                            )
                        }

                        if (ui.smalltalkTopics.isNotEmpty()) {
                            TabButton(
                                label = "CHAT [3]",
                                count = ui.smalltalkTopics.size,
                                isSelected = showChatTab,
                                onClick = {
                                    val changed = !showChatTab
                                    showChatTab = true
                                    if (changed) cue("tab_switch")
                                }
                            )
                        }
                    }

                    // Category Filter Chips (when in Buy or Sell view)
                    if (!showChatTab) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShopItemCategory.entries.forEach { filter ->
                                val selected = selectedCategory == filter
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (selected) Color(0xFF13344D) else Color(0xFF0A1926),
                                    border = BorderStroke(1.dp, if (selected) Color(0xFF63E6FF) else Color(0xFF1C364C)),
                                    modifier = Modifier
                                        .desktopPointerHover()
                                        .clickable {
                                            selectedCategory = filter
                                            cue("action_inspect")
                                        }
                                ) {
                                    Text(
                                        text = filter.label,
                                        color = if (selected) Color(0xFF63E6FF) else Color(0xFF8FB0C4),
                                        fontFamily = fonts.orbitron,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Error / Unavailable Notice
                if (ui.unavailableMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF261808),
                        border = BorderStroke(1.dp, Color(0xFFFF9800)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = ui.unavailableMessage ?: "",
                            color = Color(0xFFFFE0B2),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Main Content View (Buy, Sell, or Chat)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when {
                        showChatTab -> {
                            DealerChatPane(
                                dialogueLines = ui.conversationLog,
                                topics = ui.smalltalkTopics,
                                onSelectTopic = { topicId ->
                                    runtime.playSmalltalk(topicId)
                                    cue("confirm")
                                }
                            )
                        }
                        ui.activeTab == ShopTab.BUY -> {
                            if (filteredBuyItems.isEmpty()) {
                                EmptyCatalogNotice("No wares available in this category.")
                            } else {
                                Box(Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = buyListState,
                                        modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("shop-buy-list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(filteredBuyItems, key = { _, it -> it.id }) { index, itemUi ->
                                            val realItem = catalogMap[itemUi.id]
                                            val equipped = realItem?.let(::resolveEquippedItem)

                                            ShopBuyItemCard(
                                                itemUi = itemUi,
                                                realItem = realItem,
                                                equippedItem = equipped,
                                                currencyShortLabel = ui.currencyShortLabel,
                                                buyLabel = if (ui.isTokenCurrency) "Redeem" else "Buy",
                                                services = services,
                                                isSelected = index == selectedItemIndex.coerceIn(0, filteredBuyItems.lastIndex),
                                                onSelect = { selectedItemIndex = index },
                                                onBuyOne = {
                                                    selectedItemIndex = index
                                                    buy(itemUi, 1)
                                                },
                                                onRequestBulk = {
                                                    selectedItemIndex = index
                                                    bulkPurchaseId = itemUi.id
                                                }
                                            )
                                        }
                                    }
                                    Box(Modifier.matchParentSize()) {
                                        VerticalScrollbar(
                                            adapter = rememberScrollbarAdapter(buyListState),
                                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
                                            style = ScrollbarStyle(16.dp, 5.dp, RoundedCornerShape(3.dp), 150, Color(0xFF63E6FF).copy(alpha = 0.28f), Color(0xFF63E6FF).copy(alpha = 0.72f))
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            if (filteredSellItems.isEmpty()) {
                                EmptyCatalogNotice("No inventory items found to sell.")
                            } else {
                                Box(Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = sellListState,
                                        modifier = Modifier.fillMaxSize().padding(end = 10.dp).testTag("shop-sell-list"),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        itemsIndexed(filteredSellItems, key = { _, it -> it.id }) { index, sellUi ->
                                            val realItem = catalogMap[sellUi.id]

                                            ShopSellItemCard(
                                                sellUi = sellUi,
                                                realItem = realItem,
                                                services = services,
                                                isSelected = index == selectedItemIndex.coerceIn(0, filteredSellItems.lastIndex),
                                                onSelect = { selectedItemIndex = index },
                                                onSellOne = {
                                                    selectedItemIndex = index
                                                    runtime.sellItem(sellUi.id, 1)
                                                },
                                                onRequestBulk = {
                                                    selectedItemIndex = index
                                                    bulkSaleId = sellUi.id
                                                }
                                            )
                                        }
                                    }
                                    Box(Modifier.matchParentSize()) {
                                        VerticalScrollbar(
                                            adapter = rememberScrollbarAdapter(sellListState),
                                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(6.dp),
                                            style = ScrollbarStyle(16.dp, 5.dp, RoundedCornerShape(3.dp), 150, Color(0xFF63E6FF).copy(alpha = 0.28f), Color(0xFF63E6FF).copy(alpha = 0.72f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val offer = pendingEquip
                if (offer != null && !showChatTab && ui.activeTab == ShopTab.BUY) {
                    val character = requireNotNull(offer.recommendedEquipCharacterId)
                    val bannerAccent = if (offer.recommendedEquipIsUpgrade) Color(0xFF34D399) else Color(0xFF63E6FF)
                    val bannerBg = if (offer.recommendedEquipIsUpgrade) Color(0xF0081F1D) else Color(0xF0091B29)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bannerBg,
                        border = BorderStroke(1.dp, bannerAccent.copy(alpha = 0.68f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Bought ${offer.name}",
                                color = Color(0xFFECFDF5),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    runtime.equipPurchasedItem(offer.id, character)
                                    pendingEquip = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = bannerAccent,
                                    contentColor = Color(0xFF061B16)
                                ),
                                modifier = Modifier.desktopPointerHover().testTag("shop-equip")
                            ) {
                                Text("Equip on ${offer.recommendedEquipCharacterName}", fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { pendingEquip = null },
                                modifier = Modifier.desktopPointerHover()
                            ) { Text("Dismiss", color = Color(0xFF94A3B8)) }
                        }
                    }
                }

                AnimatedVisibility(visible = activeMessage != null, enter = fadeIn(), exit = fadeOut()) {
                    val message = activeMessage.orEmpty()
                    val success = message.startsWith("Purchased ") || message.startsWith("Redeemed ") ||
                        message.startsWith("Sold ") || message.startsWith("Equipped ")
                    Text(
                        text = message,
                        color = if (success) Color(0xFFBAF7DB) else Color(0xFFFFAE9E),
                        fontSize = 12.sp
                    )
                }

                val line = ui.conversationLog.lastOrNull()
                if (line != null) {
                    DesktopAuthoredDialogueOverlay(
                        services = services,
                        dialogue = DialogueUi(
                            line = DialogueLine(id = line.id, speaker = line.speaker ?: ui.shopName, text = line.text),
                            portrait = ui.portraitPath,
                            voiceCue = null,
                            skipTypewriter = true
                        ),
                        choices = emptyList(),
                        onAdvance = {},
                        onChoice = {},
                        onPlayVoice = {},
                        canDismissByTap = false,
                        modifier = Modifier.testTag("shop-merchant-dialogue"),
                        compact = true
                    )
                }
            }
        }
    }

    bulkPurchase?.let { item ->
        val verb = if (ui.isTokenCurrency) "Redeem" else "Buy"
        ShopQuantityDialog(
            title = "$verb ${item.name}",
            verb = verb,
            price = item.price,
            currency = ui.currencyShortLabel,
            maximum = item.maxQuantity,
            onDismiss = { bulkPurchaseId = null },
            onConfirm = { quantity ->
                buy(item, quantity)
                bulkPurchaseId = null
            }
        )
    }
    bulkSale?.let { item ->
        ShopQuantityDialog(
            title = "Sell ${item.name}",
            verb = "Sell",
            price = item.price,
            currency = ui.currencyShortLabel,
            maximum = item.quantity,
            onDismiss = { bulkSaleId = null },
            onConfirm = { quantity ->
                runtime.sellItem(item.id, quantity)
                bulkSaleId = null
            }
        )
    }
}

@Composable
private fun ShopQuantityDialog(
    title: String,
    verb: String,
    price: Int,
    currency: String,
    maximum: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var quantity by remember(title, maximum) { mutableIntStateOf(minOf(2, maximum)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("$price $currency each · Max $maximum")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { quantity-- }, enabled = quantity > 1) { Text("−") }
                    Text(quantity.toString(), modifier = Modifier.padding(horizontal = 12.dp))
                    OutlinedButton(onClick = { quantity++ }, enabled = quantity < maximum) { Text("+") }
                    TextButton(onClick = { quantity = maximum }) { Text("Max") }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(quantity) },
                modifier = Modifier.testTag("shop-confirm-quantity")
            ) { Text("$verb ×$quantity · ${quantity.toLong() * price} $currency") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TabButton(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val fonts = LocalStarbornFonts.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) Color(0xFF133652) else Color(0xFF0A1926),
        border = BorderStroke(1.5.dp, if (isSelected) Color(0xFF63E6FF) else Color(0xFF1B354A)),
        modifier = Modifier
            .desktopPointerHover()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) Color.White else Color(0xFF8FB0C4),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.8.sp
            )
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = if (isSelected) Color(0xFF63E6FF).copy(alpha = 0.25f) else Color(0xFF152A3B)
            ) {
                Text(
                    text = "$count",
                    color = if (isSelected) Color(0xFF63E6FF) else Color(0xFF6F90A6),
                    fontFamily = fonts.orbitron,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun ShopBuyItemCard(
    itemUi: ShopItemUi,
    realItem: Item?,
    equippedItem: Item?,
    currencyShortLabel: String,
    buyLabel: String,
    services: DesktopAppServices,
    isSelected: Boolean = false,
    onSelect: () -> Unit = {},
    onBuyOne: () -> Unit,
    onRequestBulk: () -> Unit
) {
    val fonts = LocalStarbornFonts.current
    val isEquipment = realItem?.equipment != null || realItem?.type in listOf("weapon", "armor", "mod", "accessory")

    val cardContent = @Composable {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (itemUi.locked) Color(0xFF0A121A) else if (isSelected) Color(0xFF132A3E) else Color(0xFF0D1E2D),
            border = BorderStroke(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) Color(0xFF63E6FF) else if (itemUi.locked) Color(0xFF1A2B3A) else Color(0xFF1E3C56)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .desktopPointerHover(!itemUi.locked)
                .testTag("shop-item-${itemUi.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Item Icon + Identity & Description
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF07111A),
                        border = BorderStroke(1.dp, Color(0xFF284D6B)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        val iconPath = itemUi.iconPath
                        if (!iconPath.isNullOrBlank()) {
                            Image(
                                painter = rememberDesktopAssetPainter(iconPath, services.assetProvider),
                                contentDescription = itemUi.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(4.dp)
                            )
                        } else {
                            DesktopMenuItemArt(
                                services = services,
                                item = realItem,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = itemUi.name,
                                color = if (itemUi.locked) Color(0xFF7897AC) else Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )

                            if (itemUi.ownedCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF16324A)
                                ) {
                                    Text(
                                        text = "×${itemUi.ownedCount}",
                                        color = Color(0xFFB7E4FF),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            if (itemUi.rotating) {
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = Color(0x33FFD54F),
                                    border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "★ ROTATING",
                                        color = Color(0xFFFFD54F),
                                        fontFamily = fonts.orbitron,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }

                            realItem?.categoryOverride?.let { cat ->
                                Surface(
                                    shape = RoundedCornerShape(3.dp),
                                    color = Color(0x2263E6FF)
                                ) {
                                    Text(
                                        text = cat.uppercase(),
                                        color = Color(0xFF63E6FF),
                                        fontFamily = fonts.orbitron,
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        if (itemUi.locked) {
                            Text(
                                text = itemUi.lockedMessage ?: "Milestone Locked",
                                color = Color(0xFFFF9800),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = itemUi.description ?: "Standard issue equipment.",
                                color = Color(0xFF90B1C4),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (itemUi.upgradeChips.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemUi.upgradeChips.forEach { chip ->
                                        val chipColor = if (chip.isUpgrade) Color(0xFF34D399) else Color(0xFF94A3B8)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = chipColor.copy(alpha = if (chip.isUpgrade) 0.16f else 0.08f),
                                            border = BorderStroke(1.dp, chipColor.copy(alpha = if (chip.isUpgrade) 0.48f else 0.24f))
                                        ) {
                                            Text(
                                                text = if (chip.isUpgrade) "${chip.label} ▲" else chip.label,
                                                color = if (chip.isUpgrade) Color(0xFF6EE7B7) else Color(0xFF9CB0C4),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Price & Buy Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Price tag
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (itemUi.canAfford) Color(0x2263E6FF) else Color(0x22FF5252),
                        border = BorderStroke(1.dp, if (itemUi.canAfford) Color(0xFF63E6FF).copy(alpha = 0.5f) else Color(0xFFFF5252).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "%,d %s".format(itemUi.price, currencyShortLabel),
                            color = if (itemUi.canAfford) Color(0xFF63E6FF) else Color(0xFFFF5252),
                            fontFamily = fonts.orbitron,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Buy 1
                    Button(
                        onClick = onBuyOne,
                        enabled = !itemUi.locked && itemUi.canAfford && itemUi.maxQuantity > 0,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B4E6B),
                            disabledContainerColor = Color(0xFF132330),
                            contentColor = Color.White,
                            disabledContentColor = Color(0xFF4C6678)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp).testTag("buy-button-${itemUi.id}")
                    ) {
                        Text(
                            text = "$buyLabel 1",
                            fontFamily = fonts.orbitron,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Buy Max (if player can afford multiple)
                    if (itemUi.stackable && itemUi.maxQuantity > 1) {
                        OutlinedButton(
                            onClick = onRequestBulk,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFF63E6FF).copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp).testTag("buy-bulk-button-${itemUi.id}")
                        ) {
                            Text(
                                text = "×N",
                                color = Color(0xFF63E6FF),
                                fontFamily = fonts.orbitron,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Rich Tooltip: Equipment comparison if gear, else item details
    if (isEquipment && realItem != null) {
        val slotLabel = realItem.equipment?.slot ?: realItem.type
        DesktopRichTooltip(
            tooltip = {
                DesktopEquipmentCompareTooltipContent(
                    candidate = realItem,
                    equipped = equippedItem,
                    slotLabel = slotLabel,
                    services = services
                )
            },
            maxWidth = 360.dp,
            content = cardContent
        )
    } else {
        DesktopRichTooltip(
            tooltip = {
                DesktopItemTooltipContent(
                    item = realItem,
                    fallbackName = itemUi.name,
                    quantity = null,
                    services = services
                )
            },
            maxWidth = 320.dp,
            content = cardContent
        )
    }
}

@Composable
private fun ShopSellItemCard(
    sellUi: SellItemUi,
    realItem: Item?,
    services: DesktopAppServices,
    isSelected: Boolean = false,
    onSelect: () -> Unit = {},
    onSellOne: () -> Unit,
    onRequestBulk: () -> Unit
) {
    val fonts = LocalStarbornFonts.current

    DesktopRichTooltip(
        tooltip = {
            DesktopItemTooltipContent(
                item = realItem,
                fallbackName = sellUi.name,
                quantity = sellUi.quantity,
                services = services
            )
        },
        maxWidth = 320.dp
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (!sellUi.canSell) Color(0xFF0A121A) else if (isSelected) Color(0xFF132A3E) else Color(0xFF0D1E2D),
            border = BorderStroke(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) Color(0xFF63E6FF) else if (sellUi.canSell) Color(0xFF1E3C56) else Color(0xFF1A2B3A)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .desktopPointerHover(sellUi.canSell)
                .testTag("sell-item-${sellUi.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Item Icon + Identity & Cargo Count
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF07111A),
                        border = BorderStroke(1.dp, Color(0xFF284D6B)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        val sellIconPath = sellUi.iconPath
                        if (!sellIconPath.isNullOrBlank()) {
                            Image(
                                painter = rememberDesktopAssetPainter(sellIconPath, services.assetProvider),
                                contentDescription = sellUi.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(4.dp)
                            )
                        } else {
                            DesktopMenuItemArt(
                                services = services,
                                item = realItem,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = sellUi.name,
                                color = if (sellUi.canSell) Color.White else Color(0xFF7897AC),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )

                            Surface(
                                shape = RoundedCornerShape(3.dp),
                                color = Color(0xFF16324A)
                            ) {
                                Text(
                                    text = "×${sellUi.ownedCount} IN CARGO",
                                    color = Color(0xFF63E6FF),
                                    fontFamily = fonts.orbitron,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }

                            sellUi.equippedBy?.let { owner ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0x24FBBF24),
                                    border = BorderStroke(1.dp, Color(0x66FBBF24))
                                ) {
                                    Text(
                                        text = "EQUIPPED · ${owner.uppercase()}",
                                        color = Color(0xFFFCD34D),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        if (!sellUi.canSell) {
                            Text(
                                text = sellUi.reason ?: "Unsellable",
                                color = Color(0xFFFF9800),
                                fontSize = 11.5.sp
                            )
                        } else {
                            Text(
                                text = sellUi.description ?: "Inventory cargo.",
                                color = Color(0xFF90B1C4),
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Price & Sell Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Resale value per unit
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color(0x22FFD54F),
                        border = BorderStroke(1.dp, Color(0xFFFFD54F).copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "+%,d CR".format(sellUi.price),
                            color = Color(0xFFFFD54F),
                            fontFamily = fonts.orbitron,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Sell 1
                    Button(
                        onClick = onSellOne,
                        enabled = sellUi.canSell,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1C4F3C),
                            disabledContainerColor = Color(0xFF132330),
                            contentColor = Color.White,
                            disabledContentColor = Color(0xFF4C6678)
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp).testTag("sell-button-${sellUi.id}")
                    ) {
                        Text(
                            text = "Sell 1",
                            fontFamily = fonts.orbitron,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (sellUi.canSell && sellUi.quantity > 1) {
                        OutlinedButton(
                            onClick = onRequestBulk,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Color(0xFF00FF9D).copy(alpha = 0.5f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp).testTag("sell-bulk-button-${sellUi.id}")
                        ) {
                            Text(
                                text = "×N",
                                color = Color(0xFF00FF9D),
                                fontFamily = fonts.orbitron,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DealerChatPane(
    dialogueLines: List<ShopDialogueLineUi>,
    topics: List<ShopDialogueTopicUi>,
    onSelectTopic: (String) -> Unit
) {
    val fonts = LocalStarbornFonts.current

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Conversation Log
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFF091420),
            border = BorderStroke(1.dp, Color(0xFF173046)),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dialogueLines, key = { it.id }) { line ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = line.speaker ?: "Dealer",
                            color = Color(0xFF63E6FF),
                            fontFamily = fonts.orbitron,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF0F2233),
                            border = BorderStroke(1.dp, Color(0xFF1E3A52))
                        ) {
                            Text(
                                text = line.text,
                                color = Color(0xFFE0ECF4),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Smalltalk Topic Prompt Buttons
        Column(
            modifier = Modifier
                .width(260.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "INQUIRIES & RUMORS",
                color = Color(0xFF8FB0C4),
                fontFamily = fonts.orbitron,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )

            topics.forEach { topic ->
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF0D1E2D),
                    border = BorderStroke(1.dp, Color(0xFF1E3C56)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .desktopPointerHover()
                        .clickable { onSelectTopic(topic.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("💬", fontSize = 14.sp)
                        Text(
                            text = topic.label,
                            color = Color(0xFF63E6FF),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogNotice(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("📦", fontSize = 28.sp)
            Text(
                text = message,
                color = Color(0xFF7897AC),
                fontSize = 13.sp
            )
        }
    }
}
