package com.example.starborn.desktop.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.domain.inventory.GearRules
import com.example.starborn.domain.inventory.*
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.presentation.ItemDetails

@Composable
internal fun DesktopRuntimeGearContent(services: DesktopAppServices, characterId: String? = null) {
    val session by services.sessionStore.state.collectAsState()
    val inventory by services.inventoryService.state.collectAsState()
    val catalog = remember(services) { services.itemRepository.allItems().associateBy { it.id } }
    val character = characterId ?: session.partyMembers.firstOrNull() ?: return
    if (character.equals("ollie", true)) return
    var pendingMove by remember { mutableStateOf<ModTransferRequest?>(null) }
    fun requestMod(slotId: String, itemId: String?) {
        val result = services.exploration.requestEquipInventoryMod(slotId, itemId, character)
        if (result is ModEquipResult.TransferRequired && itemId != null)
            pendingMove = ModTransferRequest(ModLocation(character, slotId), itemId, result.sources)
    }
    pendingMove?.let { request ->
        DesktopModTransferDialog(request, services.inventoryService.itemDisplayName(request.itemId), { pendingMove = null }) { source ->
            pendingMove = null
            services.exploration.requestEquipInventoryMod(request.target.slotId, request.itemId, request.target.characterId, source)
        }
    }
    var slot by rememberSaveable(character) { mutableStateOf(GearRules.equipSlots.first()) }
    var selection by rememberSaveable(character, slot) { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    val modSlots = listOf("weapon_mod1", "weapon_mod2", "armor_mod1", "armor_mod2")
    fun equippedId(target: String): String? = when (target) {
        "weapon" -> session.equippedWeapons[character]
        "armor" -> session.equippedArmors[character]
        else -> session.equippedItems["$character:$target"] ?: session.equippedItems[target]
    }
    fun slotLabel(target: String) = target.replace("_mod", " mod ").replace('_', ' ').replaceFirstChar { it.uppercase() }
    val visibleMods = modSlots.filter { GearRules.isModSlotUnlocked(it, session.completedMilestones) || !equippedId(it).isNullOrBlank() }
    val equipped = equippedId(slot)
    val mod = slot in modSlots
    val slotBlockedReason = if (mod) ModEquipmentRules.blockedReason(session, ModLocation(character, slot)) else null
    val slotUnlocked = slotBlockedReason == null
    val owned = (inventory.map { it.item.id } + listOfNotNull(equipped))
        .distinct().mapNotNull(catalog::get).filter {
            (if (mod) {
                (it.type == "mod" || it.equipment?.slot == "mod") && ModEquipmentRules.slotCompatibilityError(slot, it) == null
            } else GearRules.matchesSlot(it.equipment, slot, character, it.type)) && it.name.contains(search, true)
        }.sortedBy { it.name }
    val selected = owned.firstOrNull { it.id == selection } ?: owned.firstOrNull { it.id == equipped } ?: owned.firstOrNull()
    val modComparison = if (mod && selected != null) {
        remember(session, slot, selected.id) {
            services.craftingService.equipmentComparison(selected.id).firstOrNull { it.target == ModLocation(character, slot) }
        }
    } else null
    val weaponEffects = if (slot == "weapon" && selected != null) {
        remember(session, character, selected.id) { services.craftingService.weaponLoadoutEffects(character, selected.id) }
    } else emptyList()
    var detailsOpen by remember { mutableStateOf(false) }
    if (detailsOpen && selected != null) AlertDialog(
        onDismissRequest = { detailsOpen = false }, title = { Text(selected.name) },
        text = { Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            selected.description?.let { Text(it) }
            weaponEffects.forEach { Text(it, color = FieldMenuDesign.cyan) }
            if (modComparison != null) {
                DesktopModCombatChanges(modComparison)
            } else {
                Text("Equipment effects", color = FieldMenuDesign.gold)
                ItemDetails.lines(selected, services::contentName).forEach { Text(it) }
                modSlots.firstOrNull { it.startsWith("${slot}_mod") && it !in visibleMods }?.let {
                    Text("Mods · " + GearRules.modSlotUnlockHint(it))
                }
                equipped?.let { catalog[it] }?.let { current ->
                    Text("Currently equipped: ${current.name}", color = FieldMenuDesign.gold)
                    ItemDetails.lines(current, services::contentName).forEach { Text(it) }
                }
            }
        } }, confirmButton = { TextButton(onClick = { detailsOpen = false }) { Text("Close") } })
    val explorationUi by services.exploration.uiState.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val short = maxHeight < 440.dp
    val narrow = maxWidth < 820.dp
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (character == "nova" && explorationUi.isGearTutorialActive) {
            Text(com.example.starborn.domain.tutorial.OpeningEquipmentGuide.instruction(session), color = FieldMenuDesign.gold)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (GearRules.equipSlots.toList() + visibleMods).forEach { target ->
                val currentItem = equippedId(target)?.let(catalog::get)
                DesktopRichTooltip(
                    tooltip = {
                        if (currentItem != null) {
                            DesktopItemTooltipContent(
                                item = currentItem,
                                fallbackName = currentItem.name,
                                services = services
                            )
                        } else {
                            DesktopCombatActionTooltipContent(
                                title = slotLabel(target),
                                shortcut = if (target in modSlots && !GearRules.isModSlotUnlocked(target, session.completedMilestones)) "LOCKED" else "EMPTY",
                                description = if (target in modSlots && !GearRules.isModSlotUnlocked(target, session.completedMilestones))
                                    GearRules.modSlotUnlockHint(target)
                                else
                                    "No item currently equipped in ${slotLabel(target)}. Click to view available inventory.",
                                accent = if (target in modSlots && !GearRules.isModSlotUnlocked(target, session.completedMilestones)) FieldMenuDesign.textMuted else FieldMenuDesign.cyan
                            )
                        }
                    },
                    accent = if (slot == target) FieldMenuDesign.gold else FieldMenuDesign.cyan,
                    maxWidth = 300.dp
                ) {
                    Surface(onClick = { slot = target }, shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.width(120.dp).desktopPointerHover(),
                        color = if (slot == target) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel,
                        border = BorderStroke(1.dp, if (slot == target) FieldMenuDesign.gold else Color.Transparent)) {
                        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            DesktopMenuItemArt(services, currentItem, Modifier.size(20.dp), target)
                            Text(slotLabel(target), color = FieldMenuDesign.gold, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            Text(if (target in modSlots && !GearRules.isModSlotUnlocked(target, session.completedMilestones)) "Locked"
                                else currentItem?.name ?: "Empty", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!short || owned.size > 6 || search.isNotBlank()) OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text("Search equipment") }, singleLine = true)
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!slotUnlocked) item { Text(slotBlockedReason ?: "This slot is locked by story progress.", color = FieldMenuDesign.textMuted) }
                    else if (owned.isEmpty()) item { Text("No compatible equipment.", color = FieldMenuDesign.textMuted) }
                    if (slotUnlocked) items(owned, key = { it.id }) { item ->
                        val unlocked = if (slot == "weapon" || slot == "armor") com.example.starborn.domain.inventory.BaseEquipmentRules.canEquip(
                            session.inventory[item.id] ?: 0, com.example.starborn.domain.inventory.BaseEquipmentRules.assignments(session, slot), character, item.id
                        ) else true
                        val canEquip = unlocked || item.id == equipped
                        fun equipItem() {
                            val id = item.id.takeUnless { it == equipped }
                            when {
                                mod -> requestMod(slot, id)
                                slot == "weapon" -> services.exploration.equipWeapon(character, id)
                                slot == "armor" -> services.exploration.equipArmor(character, id)
                                else -> services.exploration.equipInventoryItem(slot, id, character)
                            }
                        }
                        val currentEquipped = equipped?.let(catalog::get)
                        DesktopRichTooltip(
                            tooltip = {
                                DesktopEquipmentCompareTooltipContent(
                                    candidate = item,
                                    equipped = currentEquipped,
                                    slotLabel = slotLabel(slot),
                                    services = services
                                )
                            },
                            accent = if (item.id == equipped) FieldMenuDesign.gold else FieldMenuDesign.cyan,
                            maxWidth = 340.dp
                        ) {
                            Surface(onClick = { selection = item.id }, shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().desktopPointerHover(),
                                color = if (selected?.id == item.id) FieldMenuDesign.elevatedPanel else FieldMenuDesign.panel) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    DesktopMenuItemArt(services, item, Modifier.size(if (narrow) 24.dp else 40.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(item.name, style = MaterialTheme.typography.labelLarge, maxLines = 2,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                        if (mod) Text(services.craftingService.copySummary(item.id), style = MaterialTheme.typography.labelSmall)
                                        if (item.id == equipped) Text("Equipped", color = FieldMenuDesign.gold, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (!narrow) OutlinedButton(
                                        onClick = ::equipItem,
                                        enabled = canEquip,
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier.desktopPointerHover(canEquip)
                                    ) {
                                        Text("${item.name} · equip", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
                if (slotUnlocked) selected?.let { item ->
                    Surface(Modifier.weight(1.25f).fillMaxHeight(), color = FieldMenuDesign.panel, shape = RoundedCornerShape(6.dp), border = if (com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast.current) BorderStroke(1.dp, Color.White) else null) {
                        Column(Modifier.fillMaxSize().padding(if (short) 8.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(if (short) 4.dp else 10.dp)) {
                        if (short) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                TextButton(onClick = { detailsOpen = true }, modifier = Modifier.height(24.dp), contentPadding = PaddingValues(0.dp)) { Text("Details") }
                            }
                            ItemDetails.lines(item, services::contentName).firstOrNull { it.startsWith("Damage:") || it.startsWith("Defense:") }?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = FieldMenuDesign.gold) }
                        }
                        if (!short) DesktopMenuScrollPane(Modifier.weight(1f).fillMaxWidth()) {
                            DesktopMenuItemArt(services, item, Modifier.size(if (short) 48.dp else 80.dp))
                            Text(item.name, style = MaterialTheme.typography.titleLarge, color = FieldMenuDesign.gold)
                            item.description?.let { Text(it) }
                            weaponEffects.forEach { Text(it, color = FieldMenuDesign.cyan, style = MaterialTheme.typography.bodySmall) }
                            val current = equipped?.let { catalog[it]?.equipment }
                            val candidate = item.equipment
                            HorizontalDivider()
                            Text("Compared with ${equipped?.let { catalog[it]?.name } ?: "empty slot"}", style = MaterialTheme.typography.labelLarge)
                            if (modComparison != null) {
                                DesktopModCombatChanges(modComparison)
                            } else {
                                Text("Equipment effects (before character bonuses)", style = MaterialTheme.typography.bodySmall, color = FieldMenuDesign.textMuted)
                                candidate?.damageMin?.let { minimum ->
                                    Text("Damage: $minimum-${candidate.damageMax ?: minimum}", color = FieldMenuDesign.gold)
                                    current?.damageMin?.let { old -> Text("Currently: $old-${current.damageMax ?: old}", color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.bodySmall) }
                                }
                                DesktopGearComparison("Defense", candidate?.defense?.toDouble(), current?.defense?.toDouble(), additive = true)
                                DesktopGearComparison("HP bonus", candidate?.hpBonus?.toDouble(), current?.hpBonus?.toDouble(), additive = true)
                                DesktopGearComparison("Accuracy", candidate?.accuracy, current?.accuracy, percent = true)
                                DesktopGearComparison("Critical chance", candidate?.critRate, current?.critRate, percent = true)
                                (candidate?.statMods.orEmpty().keys + current?.statMods.orEmpty().keys).distinct().forEach { stat ->
                                    DesktopGearComparison(services.contentName(stat), candidate?.statMods?.get(stat)?.toDouble(), current?.statMods?.get(stat)?.toDouble(), additive = true)
                                }
                                Text("Features", style = MaterialTheme.typography.titleSmall, color = FieldMenuDesign.gold)
                                Text("Candidate", style = MaterialTheme.typography.labelMedium)
                                ItemDetails.lines(item, services::contentName).filterNot { it.startsWith("Damage:") || it.startsWith("Defense:") || it.startsWith("HP bonus:") || it.startsWith("Accuracy:") || it.startsWith("Critical chance:") }.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                                equipped?.let { catalog[it] }?.takeIf { it.id != item.id }?.let { existing ->
                                    Text("Currently equipped", style = MaterialTheme.typography.labelMedium)
                                    ItemDetails.lines(existing, services::contentName).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = FieldMenuDesign.textMuted) }
                                }
                            }
                        }
                            val unlocked = if (slot == "weapon" || slot == "armor") com.example.starborn.domain.inventory.BaseEquipmentRules.canEquip(
                            session.inventory[item.id] ?: 0, com.example.starborn.domain.inventory.BaseEquipmentRules.assignments(session, slot), character, item.id
                        ) else true
                            if (!unlocked) Text("All copies equipped. Unequip one to move it.", color = FieldMenuDesign.gold, style = MaterialTheme.typography.labelSmall)
                            Button(onClick = {
                                val id = item.id.takeUnless { it == equipped }
                                when {
                                    mod -> requestMod(slot, id)
                                    slot == "weapon" -> services.exploration.equipWeapon(character, id)
                                    slot == "armor" -> services.exploration.equipArmor(character, id)
                                    else -> services.exploration.equipInventoryItem(slot, id, character)
                                }
                            }, enabled = unlocked || item.id == equipped, modifier = Modifier.fillMaxWidth().then(if (short) Modifier.height(40.dp) else Modifier).desktopPointerHover(unlocked || item.id == equipped)) { Text(if (item.id == equipped) "Unequip" else "Equip") }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun DesktopGearComparison(label: String, candidate: Double?, current: Double?, percent: Boolean = false, additive: Boolean = false) {
    if (candidate == null && current == null) return
    fun number(value: Double?): String = value?.let {
        if (percent) String.format(java.util.Locale.ROOT, "%.1f%%", it * 100)
        else String.format(java.util.Locale.ROOT, "%.1f", it).removeSuffix(".0")
    } ?: "—"
    val next = candidate ?: if (additive) 0.0 else null
    val old = current ?: if (additive) 0.0 else null
    val delta = if (next != null && old != null) next - old else null

    val deltaText = delta?.takeIf { it != 0.0 }?.let { d ->
        val sign = if (d > 0) "+" else ""
        val num = if (percent) String.format(java.util.Locale.ROOT, "%.1f%%", d * 100)
        else String.format(java.util.Locale.ROOT, "%.1f", d).removeSuffix(".0")
        "$sign$num"
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = FieldMenuDesign.textMuted,
            modifier = Modifier.weight(1.1f)
        )
        Row(
            modifier = Modifier.weight(1.3f),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = number(old),
                style = MaterialTheme.typography.bodySmall,
                color = FieldMenuDesign.text.copy(alpha = 0.65f)
            )
            Text(
                text = "  →  ",
                style = MaterialTheme.typography.bodySmall,
                color = FieldMenuDesign.textMuted.copy(alpha = 0.5f)
            )
            Text(
                text = number(next),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    delta == null || delta == 0.0 -> FieldMenuDesign.text
                    delta > 0 -> Color(0xFF80E7A0)
                    else -> Color(0xFFFF887F)
                }
            )
            if (deltaText != null) {
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (delta!! > 0) "▲ $deltaText" else "▼ $deltaText",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (delta > 0) Color(0xFF80E7A0) else Color(0xFFFF887F)
                )
            }
        }
    }
}

