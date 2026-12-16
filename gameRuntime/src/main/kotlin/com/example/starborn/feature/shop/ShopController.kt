package com.example.starborn.feature.shop

import com.example.starborn.domain.combat.PartyCombatStats
import com.example.starborn.domain.crafting.ingredientShopVisitKey
import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.inventory.InventoryEntry
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemCatalog
import com.example.starborn.domain.model.Equipment
import com.example.starborn.domain.model.Item
import com.example.starborn.domain.model.ShopDefinition
import com.example.starborn.domain.model.ShopGate
import com.example.starborn.domain.model.ShopDialogueLine
import com.example.starborn.domain.session.GameSessionState
import com.example.starborn.domain.session.GameSessionStore
import com.example.starborn.domain.shop.ShopCatalog
import com.example.starborn.domain.shop.shopStockGate
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class ShopTab {
    BUY,
    SELL
}

enum class ShopItemCategory(val label: String) {
    ALL("All"),
    GEAR("Gear"),
    MODS("Mods"),
    SUPPLIES("Supplies")
}

data class ShopUpgradeChipUi(
    val label: String,
    val isUpgrade: Boolean
)

data class ShopUiState(
    val isLoading: Boolean = true,
    val shopName: String = "",
    val portraitPath: String? = null,
    val credits: Int = 0,
    val currencyLabel: String = "Credits",
    val currencyShortLabel: String = "CR",
    val isTokenCurrency: Boolean = false,
    val allowSell: Boolean = true,
    val itemsForSale: List<ShopItemUi> = emptyList(),
    val sellInventory: List<SellItemUi> = emptyList(),
    val unavailableMessage: String? = null,
    val activeTab: ShopTab = ShopTab.BUY,
    val smalltalkTopics: List<ShopDialogueTopicUi> = emptyList(),
    val conversationLog: List<ShopDialogueLineUi> = emptyList()
)

data class ShopItemUi(
    val id: String,
    val name: String,
    val description: String?,
    val price: Int,
    val canAfford: Boolean,
    val locked: Boolean,
    val lockedMessage: String?,
    val maxQuantity: Int,
    val rotating: Boolean = false,
    val passiveText: String? = null,
    val category: ShopItemCategory = ShopItemCategory.SUPPLIES,
    val itemType: String = "",
    val iconPath: String? = null,
    val ownedCount: Int = 0,
    val stackable: Boolean = true,
    val upgradeChips: List<ShopUpgradeChipUi> = emptyList(),
    val recommendedEquipCharacterId: String? = null,
    val recommendedEquipCharacterName: String? = null,
    val recommendedEquipIsUpgrade: Boolean = false
)

data class SellItemUi(
    val id: String,
    val name: String,
    val description: String?,
    val quantity: Int,
    val price: Int,
    val canSell: Boolean,
    val reason: String?,
    val itemType: String = "",
    val iconPath: String? = null,
    val equippedBy: String? = null,
    val category: ShopItemCategory = ShopItemCategory.SUPPLIES,
    val ownedCount: Int = quantity
)

 data class ShopDialogueTopicUi(
    val id: String,
    val label: String,
    val voiceCue: String? = null
)

 data class ShopDialogueLineUi(
    val id: String,
    val speaker: String?,
    val text: String,
    val voiceCue: String?
)


class ShopController(
    private val shopId: String,
    private val shopCatalog: ShopCatalog,
    private val itemCatalog: ItemCatalog,
    private val inventoryService: InventoryService,
    private val sessionStore: GameSessionStore,
    parentScope: kotlinx.coroutines.CoroutineScope
) : AutoCloseable {
    private val viewModelScope = kotlinx.coroutines.CoroutineScope(parentScope.coroutineContext + kotlinx.coroutines.SupervisorJob(parentScope.coroutineContext[kotlinx.coroutines.Job]))
    override fun close() { viewModelScope.coroutineContext[kotlinx.coroutines.Job]?.cancel() }

    private val _uiState = MutableStateFlow(ShopUiState())
    val uiState: StateFlow<ShopUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var definition: ShopDefinition? = null
    private var latestSessionState: GameSessionState = sessionStore.state.value
    private var latestInventory: List<InventoryEntry> = inventoryService.state.value

    init {
        loadShop()
        observeSession()
        observeInventory()
    }

    private fun loadShop() {
        val shop = shopCatalog.shopById(shopId)
        if (shop == null) {
            _uiState.value = ShopUiState(
                isLoading = false,
                shopName = "Unknown Shop",
                unavailableMessage = "Shop data unavailable."
            )
            return
        }
        definition = shop
        sessionStore.state.value.roomId?.let { sessionStore.setRoomState(it, ingredientShopVisitKey(shop.id), true) }
        val prefaceLog = shop.dialogue?.preface.orEmpty().mapIndexed { index, line ->
            line.toUi("${shop.id}_preface_$index")
        }.ifEmpty {
            shop.greeting?.takeIf { it.isNotBlank() }?.let { greetingText ->
                listOf(
                    ShopDialogueLineUi(
                        id = "${shop.id}_greeting",
                        speaker = shop.name,
                        text = greetingText,
                        voiceCue = null
                    )
                )
            }.orEmpty()
        }
        val isToken = !shop.currencyItemId.isNullOrBlank()
        val label = shop.currencyLabel?.takeIf { it.isNotBlank() } ?: if (isToken) "Tokens" else "Credits"
        val shortLabel = if (isToken) "TKN" else "CR"
        val canSell = !isToken && (shop.buys == null || shop.buys.acceptTypes.isNotEmpty())
        _uiState.update {
            it.copy(
                isLoading = false,
                shopName = shop.name,
                portraitPath = shop.portrait,
                credits = availableCurrency(shop, sessionStore.state.value, inventoryService.state.value),
                currencyLabel = label,
                currencyShortLabel = shortLabel,
                isTokenCurrency = isToken,
                allowSell = canSell,
                activeTab = ShopTab.BUY,
                unavailableMessage = null,
                smalltalkTopics = shop.dialogue?.smalltalk.orEmpty().map { topic ->
                    ShopDialogueTopicUi(
                        id = topic.id,
                        label = topic.label,
                        voiceCue = topic.voiceCue
                    )
                },
                conversationLog = prefaceLog
            )
        }
        refreshState(sessionStore.state.value, inventoryService.state.value)
    }

    private fun observeSession() {
        viewModelScope.launch {
            sessionStore.state.collect { state ->
                refreshState(state, latestInventory)
            }
        }
    }

    private fun observeInventory() {
        viewModelScope.launch {
            inventoryService.state.collect { entries ->
                refreshState(latestSessionState, entries)
            }
        }
    }

    private fun availableCurrency(
        shop: ShopDefinition,
        session: GameSessionState,
        inventory: List<InventoryEntry>
    ): Int {
        val currencyId = shop.currencyItemId?.takeIf { it.isNotBlank() } ?: return session.playerCredits
        return inventory.firstOrNull { it.item.id.equals(currencyId, ignoreCase = true) }?.quantity
            ?: inventoryService.snapshot()[currencyId]
            ?: 0
    }

    private fun refreshState(session: GameSessionState, inventory: List<InventoryEntry>) {
        latestSessionState = session
        latestInventory = inventory
        val shop = definition ?: return
        val rotationSelection = selectRotatingItems(shop)
        val balance = availableCurrency(shop, session, inventory)
        val items = buildItems(shop, session, rotationSelection, balance, inventory)
        val sellItems = if (!shop.currencyItemId.isNullOrBlank()) emptyList() else buildSellItems(shop, inventory, session)
        _uiState.update {
            it.copy(
                credits = balance,
                itemsForSale = items,
                sellInventory = sellItems
            )
        }
    }

    private fun buildItems(
        shop: ShopDefinition,
        state: GameSessionState,
        rotating: Set<String>,
        balance: Int,
        inventory: List<InventoryEntry>
    ): List<ShopItemUi> {
        val orderedIds = (shop.sells.items + rotating).distinct()
        if (orderedIds.isEmpty()) return emptyList()
        val ownedCounts = inventory.associate { it.item.id to it.quantity }
        return orderedIds.mapNotNull { idOrAlias ->
            val item = itemCatalog.findItem(idOrAlias) ?: return@mapNotNull null
            val gate = shopStockGate(shop, item, itemCatalog)
            val locked = gate?.milestones?.any { it !in state.completedMilestones } == true
            val lockedMessage = if (locked) formatLockedMessage(gate, state) else null
            val price = priceFor(item, shop)
            val category = classifyShopItemCategory(item)
            val stackable = category == ShopItemCategory.SUPPLIES
            val owned = ownedCounts[item.id] ?: 0
            val comparison = evaluateShopItemUpgrades(item, state)
            ShopItemUi(
                id = item.id,
                name = item.name,
                description = item.description,
                price = price,
                canAfford = !locked && balance >= price,
                locked = locked,
                lockedMessage = lockedMessage,
                maxQuantity = if (locked) 0 else minOf(balance / price, Int.MAX_VALUE - owned),
                rotating = rotating.contains(idOrAlias),
                passiveText = item.equipment?.passiveText?.takeIf { it.isNotBlank() },
                category = category,
                itemType = item.type,
                iconPath = item.resolvedIconAssetPath(),
                ownedCount = owned,
                stackable = stackable,
                upgradeChips = comparison.chips,
                recommendedEquipCharacterId = comparison.recommendedCharacterId,
                recommendedEquipCharacterName = comparison.recommendedCharacterId?.let(::shopCharacterDisplayName),
                recommendedEquipIsUpgrade = comparison.recommendedIsUpgrade
            )
        }.distinctBy { it.id }
    }

    @Suppress("unused") // Invoked reflectively by CampaignSystemsRouteAudit
    private fun buildSellItems(
        shop: ShopDefinition,
        inventory: List<InventoryEntry>
    ): List<SellItemUi> = buildSellItems(shop, inventory, latestSessionState)

    private fun buildSellItems(
        shop: ShopDefinition,
        inventory: List<InventoryEntry>,
        state: GameSessionState
    ): List<SellItemUi> {
        if (inventory.isEmpty()) return emptyList()
        val markdown = shop.pricing?.buyMarkdown ?: DEFAULT_BUY_MARKDOWN
        return inventory.map { entry ->
            val item = entry.item
            val basePrice = item.resaleValue ?: max(item.value, item.buyPrice ?: 0)
            val price = max(1, (basePrice * markdown).roundToInt())
            val isBlacklisted = shop.buys?.blacklist?.any { it.equals(item.id, ignoreCase = true) || it.equals(item.name, ignoreCase = true) } == true
            val typeAllowed = shop.buys?.acceptTypes.isNullOrEmpty() || shop.buys?.acceptTypes?.any { it.equals(item.type, ignoreCase = true) } == true
            val reserved = (state.equippedItems.values + state.equippedWeapons.values + state.equippedArmors.values).count { it == item.id }
            val available = (entry.quantity - reserved).coerceAtLeast(0)
            val equippedOwner = if (available <= 0) findEquippedOwnerLabel(item.id, state) else null
            val isQuestOrKeyItem = item.unsellable ||
                item.type.equals("quest", ignoreCase = true) ||
                item.type.equals("key_item", ignoreCase = true) ||
                item.categoryOverride.equals("quest", ignoreCase = true)
            val canSell = available > 0 && !isQuestOrKeyItem && !isBlacklisted && typeAllowed && price > 0
            val reason = when {
                available <= 0 -> if (equippedOwner != null) "Equipped by $equippedOwner." else "All copies are equipped."
                item.unsellable -> "Cannot sell this item."
                isQuestOrKeyItem -> "Cannot sell quest items."
                isBlacklisted -> "Dealer won't take this."
                !typeAllowed -> "Dealer isn't buying this category."
                price <= 0 -> "No resale value."
                else -> null
            }
            SellItemUi(
                id = item.id,
                name = item.name,
                description = item.description,
                quantity = available,
                price = price,
                canSell = canSell,
                reason = reason,
                itemType = item.type,
                iconPath = item.resolvedIconAssetPath(),
                equippedBy = equippedOwner,
                category = classifyShopItemCategory(item),
                ownedCount = entry.quantity
            )
        }.sortedBy { it.name }
    }

    fun equipPurchasedItem(itemId: String, characterId: String): Boolean {
        val item = itemCatalog.findItem(itemId) ?: return false
        val state = sessionStore.state.value
        val owner = characterId.trim().lowercase(Locale.ROOT)
        val slot = shopGearSlot(item, owner)
        if (owner !in shopCrew(state) || slot == null || !inventoryService.hasItem(item.id)) {
            emitMessage("Can't equip ${item.name} right now.")
            return false
        }
        val equipped = when (slot) {
            "weapon" -> sessionStore.setEquippedWeapon(owner, item.id)
            "armor" -> sessionStore.setEquippedArmor(owner, item.id)
            else -> {
                // Accessory assignment is unique by item ID. Leave other crew members' gear in place.
                val wornElsewhere = state.equippedItems.any { (key, id) ->
                    id == item.id && key != "$owner:accessory"
                }
                if (!wornElsewhere) sessionStore.setEquippedItem(slot, item.id, owner)
                !wornElsewhere
            }
        }
        if (!equipped) {
            emitMessage("No free copy of ${item.name} to equip.")
            return false
        }
        emitMessage("Equipped ${item.name} on ${shopCharacterDisplayName(owner)}.")
        refreshState(sessionStore.state.value, inventoryService.state.value)
        return true
    }

    private data class ShopUpgradeEvaluation(
        val chips: List<ShopUpgradeChipUi> = emptyList(),
        val recommendedCharacterId: String? = null,
        val recommendedIsUpgrade: Boolean = false
    )

    private data class MemberGearComparison(
        val memberId: String,
        val chip: ShopUpgradeChipUi,
        val canEquipSidegrade: Boolean
    )

    private fun evaluateShopItemUpgrades(item: Item, state: GameSessionState): ShopUpgradeEvaluation {
        val stats = shopEquipmentStats(item.equipment)
        when (classifyShopItemCategory(item)) {
            ShopItemCategory.SUPPLIES -> return ShopUpgradeEvaluation()
            ShopItemCategory.MODS -> {
                val summary = formatShopStats(stats)
                return ShopUpgradeEvaluation(
                    chips = if (summary.isBlank()) emptyList() else listOf(ShopUpgradeChipUi(summary, false))
                )
            }
            else -> Unit
        }

        val comparisons = shopCrew(state).mapNotNull { memberId ->
            val slot = shopGearSlot(item, memberId) ?: return@mapNotNull null
            val name = shopCharacterDisplayName(memberId)
            val currentId = when (slot) {
                "weapon" -> state.equippedWeapons[memberId]
                "armor" -> state.equippedArmors[memberId]
                else -> PartyCombatStats.equippedItemId(state.equippedItems, memberId, slot)
            }
            if (currentId == item.id) {
                return@mapNotNull MemberGearComparison(
                    memberId = memberId,
                    chip = ShopUpgradeChipUi("Equipped · $name", false),
                    canEquipSidegrade = false
                )
            }

            val current = currentId?.let(itemCatalog::findItem)?.equipment
            val currentStats = shopEquipmentStats(current)
            val deltas = (stats.keys + currentStats.keys).associateWith { stat ->
                stats.getOrDefault(stat, 0.0) - currentStats.getOrDefault(stat, 0.0)
            }.filterValues { it != 0.0 }
            val improvement = deltas.values.any { it > 0 } && deltas.values.none { it < 0 }
            val hasPositiveDelta = deltas.values.any { it > 0 }
            val passiveChanged = item.equipment?.passiveId != current?.passiveId ||
                item.equipment?.passiveText != current?.passiveText
            val summary = formatShopStats(deltas).ifBlank {
                when {
                    currentId == null -> "Empty slot"
                    passiveChanged -> "Different passive"
                    else -> "No stat change"
                }
            }
            val accessoryInUse = slot == "accessory" && item.id in state.equippedItems.values
            val replacesPassive = passiveChanged && (!current?.passiveId.isNullOrBlank() || !current?.passiveText.isNullOrBlank())
            val upgrade = !accessoryInUse && !replacesPassive && (currentId == null || improvement)
            val sidegrade = !accessoryInUse && (hasPositiveDelta || passiveChanged)
            MemberGearComparison(
                memberId = memberId,
                chip = ShopUpgradeChipUi("$name: $summary", upgrade),
                canEquipSidegrade = sidegrade
            )
        }
        val ordered = comparisons.sortedByDescending { it.chip.isUpgrade }
        val equipped = ordered.firstOrNull { it.chip.label.startsWith("Equipped · ") }
        val visible = (ordered.take(1) + listOfNotNull(equipped) + ordered).distinct().take(2)
        val chips = visible.map { it.chip }.ifEmpty {
            if (item.type == "fishing_rod") emptyList()
            else listOf(ShopUpgradeChipUi("No compatible crew", false))
        }
        val bestUpgrade = ordered.firstOrNull { it.chip.isUpgrade }
        val bestSidegrade = if (bestUpgrade == null) ordered.firstOrNull { it.canEquipSidegrade } else null
        return ShopUpgradeEvaluation(
            chips = chips,
            recommendedCharacterId = bestUpgrade?.memberId ?: bestSidegrade?.memberId,
            recommendedIsUpgrade = bestUpgrade != null
        )
    }

    private fun findEquippedOwnerLabel(itemId: String, state: GameSessionState): String? {
        state.equippedWeapons.entries.firstOrNull { it.value == itemId }?.key?.let {
            return shopCharacterDisplayName(it)
        }
        state.equippedArmors.entries.firstOrNull { it.value == itemId }?.key?.let {
            return shopCharacterDisplayName(it)
        }
        state.equippedItems.entries.firstOrNull { it.value == itemId }?.key?.let { key ->
            val owner = key.substringBefore(':', missingDelimiterValue = "")
            if (owner.isNotBlank()) return shopCharacterDisplayName(owner)
        }
        return null
    }

    fun buyItem(itemId: String, quantity: Int): Boolean {
        if (quantity <= 0) {
            emitMessage("Choose at least one item to purchase.")
            return false
        }
        val shop = definition ?: return false
        val state = sessionStore.state.value
        val item = itemCatalog.findItem(itemId)
        if (item == null) {
            emitMessage("That item is no longer available.")
            return false
        }
        val stocked = (shop.sells.items + selectRotatingItems(shop)).any {
            itemCatalog.findItem(it)?.id == item.id
        }
        if (!stocked) {
            emitMessage("That item is no longer available.")
            return false
        }
        val gate = shopStockGate(shop, item, itemCatalog)
        if (gate?.milestones?.any { it !in state.completedMilestones } == true) {
            emitMessage("${item.name} isn't available yet.")
            return false
        }
        val price = priceFor(item, shop)
        val total = price.toLong() * quantity
        val owned = inventoryService.snapshot()[item.id] ?: 0
        if (total > Int.MAX_VALUE || owned.toLong() + quantity > Int.MAX_VALUE) {
            emitMessage("That purchase is too large.")
            return false
        }
        val totalCost = total.toInt()
        val currencyItemId = shop.currencyItemId?.takeIf { it.isNotBlank() }
        if (currencyItemId != null) {
            val currencyName = (shop.currencyLabel?.takeIf { it.isNotBlank() } ?: "tokens").lowercase()
            if (!inventoryService.consumeItems(mapOf(currencyItemId to totalCost))) {
                emitMessage("Not enough $currencyName for that redemption.")
                return false
            }
            inventoryService.addItem(item.id, quantity)
            val label = if (quantity == 1) item.name else "${item.name} x$quantity"
            emitMessage("Redeemed $label for $totalCost $currencyName.")
            sessionStore.setInventory(inventoryService.snapshot())
            refreshState(sessionStore.state.value, inventoryService.state.value)
            return true
        }
        if (!sessionStore.spendCredits(totalCost)) {
            emitMessage("Not enough credits for that purchase.")
            return false
        }
        inventoryService.addItem(item.id, quantity)
        val label = if (quantity == 1) item.name else "${item.name} x$quantity"
        emitMessage("Purchased $label for $totalCost credits.")
        sessionStore.setInventory(inventoryService.snapshot())
        refreshState(sessionStore.state.value, inventoryService.state.value)
        return true
    }

    private fun selectRotatingItems(shop: ShopDefinition): Set<String> {
        val pool = shop.sells.rotationPool.distinct()
        val count = shop.sells.rotationSize ?: 0
        if (pool.isEmpty() || count <= 0) return emptySet()
        if (pool.size <= count) return pool.toSet()
        val day = System.currentTimeMillis() / 86_400_000L
        val seedBase = (shop.sells.rotationSeed ?: shop.id).hashCode().toLong()
        val random = java.util.Random(seedBase + day)
        return pool.shuffled(random).take(count).toSet()
    }

    fun playSmalltalk(topicId: String) {
        val dialogue = definition?.dialogue ?: return
        val topic = dialogue.smalltalk.firstOrNull { it.id == topicId } ?: return
        if (topic.response.isEmpty()) {
            emitMessage("They have nothing else to discuss right now.")
            return
        }
        _uiState.update { state ->
            state.copy(
                conversationLog = topic.response.mapIndexed { index, line ->
                    line.toUi("${shopId}_${topic.id}_$index")
                }
            )
        }
    }

    fun sellItem(itemId: String, quantity: Int) {
        if (quantity <= 0) {
            emitMessage("Choose at least one item to sell.")
            return
        }
        val shop = definition ?: return
        if (!shop.currencyItemId.isNullOrBlank()) {
            emitMessage("This dispenser only redeems tokens.")
            return
        }
        val entry = inventoryService.state.value.firstOrNull { it.item.id == itemId }
        if (entry == null) {
            emitMessage("Nothing to sell.")
            return
        }
        if (quantity > entry.quantity) {
            emitMessage("You only have ${entry.quantity} in stock.")
            return
        }
        val sellUi = buildSellItems(shop, listOf(entry), sessionStore.state.value).firstOrNull()
        if (sellUi == null || !sellUi.canSell) {
            emitMessage(sellUi?.reason ?: "Dealer won't buy that.")
            return
        }
        if (quantity > sellUi.quantity) {
            emitMessage("Only ${sellUi.quantity} unequipped copies are available.")
            return
        }
        val total = sellUi.price.toLong() * quantity
        if (total + sessionStore.state.value.playerCredits > Int.MAX_VALUE) {
            emitMessage("That sale would exceed the credit limit.")
            return
        }
        if (!inventoryService.consumeItems(mapOf(itemId to quantity))) {
            emitMessage("Nothing to sell.")
            return
        }
        val earnings = total.toInt()
        sessionStore.addCredits(earnings)
        val label = if (quantity == 1) entry.item.name else "${entry.item.name} x$quantity"
        emitMessage("Sold $label for $earnings credits.")
        sessionStore.setInventory(inventoryService.snapshot())
        refreshState(sessionStore.state.value, inventoryService.state.value)
    }

    fun switchTab(tab: ShopTab) {
        if (tab == ShopTab.SELL && !_uiState.value.allowSell) return
        _uiState.update { it.copy(activeTab = tab) }
    }

    private fun priceFor(item: Item, shop: ShopDefinition): Int {
        val overridePrice = shop.sells.itemPrices[item.id]
            ?: shop.sells.itemPrices[item.name]
            ?: shop.sells.itemPrices.entries.firstOrNull { itemCatalog.findItem(it.key)?.id == item.id }?.value
        if (overridePrice != null && overridePrice > 0) return overridePrice
        val base = (item.buyPrice ?: item.value).coerceAtLeast(1)
        val markup = shop.pricing?.sellMarkup ?: 1.0
        return max(1, (base * markup).roundToInt())
    }

    private fun formatLockedMessage(gate: ShopGate?, state: GameSessionState): String {
        gate?.hint?.takeIf { it.isNotBlank() }?.let { return it }
        val unmet = gate?.milestones.orEmpty()
            .filter { it.isNotBlank() && it !in state.completedMilestones }
        val labels = unmet.mapNotNull { formatShopMilestoneLabel(it) }.distinct()
        return when {
            labels.isNotEmpty() -> "Requires: ${labels.joinToString(", ")}"
            unmet.isNotEmpty() -> "Unlocks later in the story"
            else -> "Currently unavailable"
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _messages.emit(message)
        }
    }

    companion object {
        private const val DEFAULT_BUY_MARKDOWN = 0.35

        fun formatShopMilestoneLabel(milestoneId: String): String? {
            val normalized = milestoneId.trim().lowercase(java.util.Locale.ROOT)
            return MILESTONE_LOCK_LABELS[normalized]
        }

        private val MILESTONE_LOCK_LABELS = mapOf(
            "ms_w1_mq02_complete" to "Clear Transit Checkpoint",
            "ms_w1_mq03_complete" to "Complete Sector 4 Mine Assignment",
            "ms_w1_mq05_complete" to "Escape the Mining Colony",
            "ms_w2_pod_examined" to "Recover Salvage Fishing Kit",
            "ms_w2_mq05_complete" to "Complete Sector 9",
            "ms_w3_prototype_tested" to "Complete Spire Prototype Trial",
            "ms_w3_mq15_complete" to "Launch from the Spire",
            "ms_w4_mq20_complete" to "Escape the Foundry",
            "ms_w5_mq21_complete" to "Board Zenith Orbital Ring",
            "ms_w5_mq22_complete" to "Reveal the Great Silence"
        )
    }
}

private fun ShopDialogueLine.toUi(id: String): ShopDialogueLineUi = ShopDialogueLineUi(
    id = id,
    speaker = speaker,
    text = text,
    voiceCue = voiceCue
)

private fun classifyShopItemCategory(item: Item): ShopItemCategory {
    val type = item.type.trim().lowercase(Locale.ROOT)
    val slot = item.equipment?.slot?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return when {
        type == "mod" || slot.contains("mod") -> ShopItemCategory.MODS
        slot in setOf("weapon", "armor", "accessory") ||
            type in setOf("weapon", "armor", "gear", "accessory", "fishing_rod") ||
            GearRules.isWeaponType(type) ||
            GearRules.isArmorType(type) -> ShopItemCategory.GEAR
        else -> ShopItemCategory.SUPPLIES
    }
}

private fun shopCharacterDisplayName(characterId: String): String = when (characterId.trim().lowercase(Locale.ROOT)) {
    "nova" -> "Nova"
    "zeke" -> "Zeke"
    "orion" -> "Orion"
    "gh0st", "ghost" -> "Gh0st"
    else -> characterId.trim().replaceFirstChar { it.uppercase(Locale.ROOT) }
}

private fun shopCrew(state: GameSessionState): List<String> =
    state.partyMembers.ifEmpty { listOfNotNull(state.playerId) }
        .map { it.trim().lowercase(Locale.ROOT) }
        .filter { it.isNotBlank() && it != "ollie" }
        .distinct()

private fun shopGearSlot(item: Item, characterId: String): String? =
    listOf("weapon", "armor", "accessory").firstOrNull { slot ->
        GearRules.matchesSlot(item.equipment, slot, characterId, item.type)
    }

private fun shopEquipmentStats(equipment: Equipment?): Map<String, Double> {
    if (equipment == null) return emptyMap()
    val stats = linkedMapOf<String, Double>()
    fun add(label: String, value: Number?) {
        if (value == null || value.toDouble() == 0.0) return
        stats[label] = stats.getOrDefault(label, 0.0) + value.toDouble()
    }
    equipment.damageMin?.let { min ->
        add("Avg DMG", (min + (equipment.damageMax ?: min)) / 2.0)
    }
    add("DEF", equipment.defense)
    add("HP", equipment.hpBonus)
    add("ACC", equipment.accuracy)
    add("CRIT", equipment.critRate)
    equipment.statMods.orEmpty().forEach { (key, value) ->
        val normalized = key.trim().lowercase(Locale.ROOT)
        val label = when (normalized) {
            "str", "strength", "atk", "attack" -> "STR"
            "def", "defense", "armor", "damage_reduction", "dr", "flat_defense" -> "DEF"
            "vit", "vitality" -> "VIT"
            "agi", "agility" -> "AGI"
            "foc", "focus", "int", "psi", "tech" -> "FOC"
            "lck", "luck" -> "LUCK"
            "spd", "speed" -> "SPD"
            "stab", "stability" -> "STAB"
            "acc", "accuracy" -> "ACC"
            "eva", "evasion" -> "EVA"
            "crit", "crit_chance", "crit_rate" -> "CRIT"
            else -> normalized.uppercase(Locale.ROOT)
        }
        add(label, value)
    }
    return stats
}

private fun formatShopStats(stats: Map<String, Double>): String {
    val first = stats.entries.take(1)
    val opposite = first.firstOrNull()?.let { leading ->
        stats.entries.firstOrNull { it.value * leading.value < 0 }
    }
    val visible = if (opposite == null) stats.entries.take(2) else first + opposite
    return visible.joinToString(" · ") { (label, value) ->
        val amount = String.format(Locale.ROOT, "%+.2f", value).trimEnd('0').trimEnd('.')
        "$label $amount"
    }
}
