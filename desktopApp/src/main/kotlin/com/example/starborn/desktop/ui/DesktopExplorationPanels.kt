package com.example.starborn.desktop.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.scrollBy
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.domain.model.actionKey
import com.example.starborn.domain.model.TravelAction
import com.example.starborn.domain.model.RestStopAction
import com.example.starborn.domain.model.GenericAction
import com.example.starborn.domain.model.ShopAction
import com.example.starborn.domain.model.TinkeringAction
import com.example.starborn.domain.model.isRoomServiceAction
import com.example.starborn.domain.model.isFishingSpot
import com.example.starborn.feature.exploration.presentation.*
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState
import com.example.starborn.feature.exploration.viewmodel.MinimapUiState
import com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorUi
import com.example.starborn.feature.exploration.viewmodel.DirectionIndicatorStatus
import com.example.starborn.data.local.UserSettings
import kotlin.math.roundToInt

private val PanelInk = Color(0xE607111A)
private val PanelBorder = Color(0xFF33434E)
private val PanelCyan = Color(0xFF63E6FF)
private val PanelWarm = Color(0xFFFF9F2E)

internal fun hasThreePanelSpace(layout: PortraitBackdropLayout, density: Float): Boolean =
    minOf(layout.left.width, layout.right.width) / density >= 276f

/** Pure presentation filter: every interaction remains available without duplicating the prose. */
internal fun unmatchedRoomTargets(ui: ExplorationUiState, plan: InlineActionPlan?, isDark: Boolean): List<InlineActionTarget> {
    val represented = plan?.segments.orEmpty().map { it.target }
    val actionKeys = represented.filterIsInstance<InlineActionTarget.Room>().map { it.action.actionKey() }.toSet()
    val npcs = represented.filterIsInstance<InlineActionTarget.Npc>().map { it.name }.toSet()
    val enemies = represented.filterIsInstance<InlineActionTarget.Enemy>().map { it.id }.toSet()
    return buildList {
        ui.actions.distinctBy { it.actionKey() }.filterNot { it.actionKey() in actionKeys }.forEach { add(InlineActionTarget.Room(it)) }
        if (!isDark) {
            ui.npcs.distinct().filterNot { it in npcs }.forEach { add(InlineActionTarget.Npc(it)) }
            ui.enemies.distinct().filterNot { it in enemies }.forEach { add(InlineActionTarget.Enemy(it, it.replace('_', ' '))) }
        }
    }
}

/** Unlinked flavor inspections remain in Actions, rather than filling the exploration panel. */
internal fun contextualRoomTargets(ui: ExplorationUiState, plan: InlineActionPlan?, isDark: Boolean): List<InlineActionTarget> =
    unmatchedRoomTargets(ui, plan, isDark).filterNot { it is InlineActionTarget.Room }

@Composable
internal fun DesktopExplorationPanels(
    services: DesktopAppServices, ui: ExplorationUiState, layout: PortraitBackdropLayout,
    description: String?, plan: InlineActionPlan?, isDark: Boolean, blocked: Boolean,
    transitionProgress: Float = 1f,
    onOpenControls: () -> Unit = {},
    onInteractFirst: () -> Unit = {},
    onChooseActions: () -> Unit = {},
    onMenu: (DesktopMenuTab) -> Unit
) {
    val density = LocalDensity.current
    val settings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    val wide = hasThreePanelSpace(layout, density.density)
    val drawer = LocalExplorationDrawer.current ?: remember { ExplorationDrawerState() }
    var compactPanel by drawer::panel
    LaunchedEffect(wide, ui.currentRoom?.id) { compactPanel = null }
    val accent = ui.theme?.accent?.takeIf { it.size >= 3 }?.let { Color(it[0], it[1], it[2], it.getOrElse(3) { 1f }) } ?: PanelWarm
    CompositionLocalProvider(LocalExplorationAccent provides accent) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (wide) {
            val leftWidth = with(density) { layout.left.width.toDp() }
            val rightX = with(density) { layout.right.left.toDp() }
            val rightWidth = with(density) { layout.right.width.toDp() }
            Box(Modifier.width(leftWidth).fillMaxHeight().padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 20.dp)) {
                DesktopNarrativeArea(services, ui, description, plan, isDark, blocked,
                    Modifier.align(Alignment.TopEnd).widthIn(max = 400.dp).fillMaxSize(),
                    transitionProgress = transitionProgress)
            }
            Box(Modifier.offset(x = rightX).width(rightWidth).fillMaxHeight().padding(start = 16.dp, end = 20.dp, top = 20.dp, bottom = 20.dp)) {
                DesktopIndependentHud(services, ui, isDark, blocked, onMenu, onOpenControls, onInteractFirst, onChooseActions,
                    Modifier.align(Alignment.TopStart).widthIn(max = 300.dp).fillMaxSize())
            }
        } else {
            Row(Modifier.align(Alignment.TopCenter).padding(12.dp).background(if (settings.highContrastMode) Color.Black else PanelInk, RoundedCornerShape(12.dp)).border(1.dp, if (settings.highContrastMode) Color.White else PanelCyan.copy(alpha = .25f), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { compactPanel = if (compactPanel == "room") null else "room" }, enabled = !blocked, modifier = Modifier.desktopPointerHover(!blocked)) { Text("Room") }
                OutlinedButton(onClick = { compactPanel = if (compactPanel == "status") null else "status" }, enabled = !blocked, modifier = Modifier.desktopPointerHover(!blocked)) { Text("Status") }
                val menuTutorialBeacon = ui.isTinkeringTutorialActive || ui.isGearTutorialActive
                OutlinedButton(
                    onClick = { onMenu(if (ui.isTinkeringTutorialActive) DesktopMenuTab.FIELD_KIT else DesktopMenuTab.STATS) },
                    enabled = !blocked,
                    border = if (menuTutorialBeacon) BorderStroke(1.5.dp, Color(0xFFFFD166)) else ButtonDefaults.outlinedButtonBorder(enabled = !blocked),
                    modifier = Modifier.desktopPointerHover(!blocked)
                ) {
                    if (menuTutorialBeacon) {
                        Box(Modifier.size(7.dp).background(Color(0xFFFFD166), RoundedCornerShape(999.dp)))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text("Menu")
                }
            }
            if (compactPanel != null) {
                Column(Modifier.align(if (compactPanel == "room") Alignment.TopStart else Alignment.TopEnd)
                    .padding(top = 68.dp, start = 12.dp, end = 12.dp, bottom = 16.dp)
                    .widthIn(max = if (compactPanel == "room") 400.dp else 300.dp).fillMaxWidth()
                    .height((maxHeight - 84.dp).coerceAtLeast(100.dp)).zIndex(2f)
                    .background(if (settings.highContrastMode) Color.Black else PanelInk, RoundedCornerShape(12.dp))) {
                    Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { compactPanel = null }) { Icon(Icons.Rounded.Close, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Close") }
                    }
                    val overlay = Modifier.weight(1f).fillMaxWidth().padding(8.dp)
                    if (compactPanel == "room") DesktopNarrativeArea(services, ui, description, plan, isDark, blocked, overlay, compact = true, transitionProgress = transitionProgress)
                    else DesktopIndependentHud(services, ui, isDark, blocked, onMenu, onOpenControls, onInteractFirst, onChooseActions, overlay)
                }
            }
        }
        DesktopRoomNavigation(ui, layout, blocked, compact = !wide, animate = !settings.disableFlashes && !settings.disableScreenshake, onTravel = services.exploration::travel)
    }
    }
}

@Composable
private fun DesktopNarrativeArea(services: DesktopAppServices, ui: ExplorationUiState, description: String?, plan: InlineActionPlan?,
    isDark: Boolean, blocked: Boolean, modifier: Modifier, compact: Boolean = false, transitionProgress: Float = 1f) {
    val runtime = services.exploration
    val accent = LocalExplorationAccent.current
    val settings = LocalExplorationSettings.current
    val bodyScroll = remember(ui.currentRoom?.id) { ScrollState(0) }
    val contextScroll = remember(ui.currentRoom?.id) { ScrollState(0) }
    val contentAlpha = if (transitionProgress < 1f) (transitionProgress / 0.85f).coerceIn(0f, 1f) else 1f
    BoxWithConstraints(modifier) {
        val narrativeHeightLimit = maxHeight * .6f
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Surface(Modifier.fillMaxWidth().heightIn(max = narrativeHeightLimit).testTag("exploration-narrative")
                .graphicsLayer {
                    alpha = contentAlpha
                },
                shape = RoundedCornerShape(12.dp), color = if (settings.highContrastMode) Color.Black else Color(0xEB07111A), border = BorderStroke(1.dp, if (settings.highContrastMode) Color.White else accent.copy(alpha = .24f))) {
                Column(Modifier.drawBehind { drawRect(accent.copy(alpha = .85f), size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height)) }
                    .padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            DesktopRoomHeading(if (isDark && ui.currentRoom?.revealTitleWhenDark != true) "Dark room" else ui.currentRoom?.title ?: "Loading?",
                                if (settings.highContrastMode) Color.White else accent, compact)
                        }
                    }
                    DesktopExplorationScrollPane(bodyScroll, Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    key(ui.currentRoom?.id) {
                    RoomDescription(plan, description, isDark, Color(0xFFF0F3F5),
                        onAction = { if (!blocked) runtime.inspectRoomAction(it) },
                        onNpcClick = { if (!blocked && !isDark) runtime.onNpcInteraction(it) },
                        onEnemyClick = { if (!blocked && !isDark) runtime.engageEnemy(it) }, accentColor = PanelCyan,
                        modifier = Modifier.fillMaxWidth().testTag("narrative-body").semantics {
                            scrollBy { _, y -> bodyScroll.dispatchRawDelta(y) != 0f }
                        },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp))
                    }
                    }
                }
            }
            DesktopExplorationScrollPane(contextScroll, Modifier.weight(1f, fill = false).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                DesktopContextualControls(services, ui, plan, isDark, blocked)
                listOfNotNull(ui.enemyMovementNotice, ui.nearbyThreatDirection?.let { "Threat nearby: $it" }).forEach {
                    Text(it, color = Color(0xFFFF998A), style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.background(PanelInk, RoundedCornerShape(8.dp)).padding(10.dp))
                }
            }
            }
        }
    }
}

@Composable
private fun DesktopContextualControls(services: DesktopAppServices, ui: ExplorationUiState, plan: InlineActionPlan?, isDark: Boolean, blocked: Boolean) {
    val runtime = services.exploration
    val remaining = contextualRoomTargets(ui, plan, isDark).filterNot { it is InlineActionTarget.Npc || it is InlineActionTarget.Enemy && ui.visualEnemyParties.isNotEmpty() }
    val serviceActions = if (isDark) emptyList() else ui.actions.filter { it.isRoomServiceAction() || it.isFishingSpot() }.distinctBy { it.actionKey() }
    val roomRoutes = if (isDark) emptyList() else ui.actions.filterIsInstance<GenericAction>()
        .filter { it.travelLabel != null }
    val specialExits = ui.availableConnections.filter { (direction, target) -> target != null && direction.lowercase() !in cardinalDirections &&
        ui.actions.filterIsInstance<TravelAction>().none { it.direction.equals(direction, true) } }
    if (remaining.isEmpty() && roomRoutes.isEmpty() && serviceActions.isEmpty() && (isDark || ui.groundItems.isEmpty()) && specialExits.isEmpty() && (isDark || ui.npcs.isEmpty()) && !ui.canReturnToHub) return
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val routeAccent = ui.theme?.accent?.takeIf { it.size >= 3 }
            ?.let { Color(it[0], it[1], it[2]) } ?: PanelCyan
        roomRoutes.forEach { action ->
            DesktopOverworldGateway(ui, blocked, { runtime.inspectRoomAction(action) },
                routeLabel = action.travelLabel, accent = routeAccent)
        }
        if (ui.canReturnToHub) DesktopOverworldGateway(ui, blocked, runtime::requestReturnToHub)
        if (!isDark && ui.npcs.isNotEmpty()) {
            val npcScroll = rememberScrollState()
            Box(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(npcScroll).padding(end = 24.dp).testTag("npc-presence"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ui.npcs.distinct().forEach { npc -> DesktopNpcPresenceChip(services, ui, npc, blocked) }
                }
                if (npcScroll.value < npcScroll.maxValue) Text("›", color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.CenterEnd).background(PanelInk).padding(horizontal = 4.dp))
            }
        }
        if (serviceActions.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("rest-services"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                serviceActions.forEach { action ->
                    OutlinedButton(
                        onClick = { runtime.inspectRoomAction(action) },
                        enabled = !blocked && ui.actionHints[action.actionKey()]?.locked != true,
                        modifier = Modifier.heightIn(min = 48.dp).testTag("rest-service-${action.actionKey()}")
                    ) {
                        Icon(when {
                            action.isFishingSpot() -> Icons.Rounded.Phishing
                            action is ShopAction -> Icons.Rounded.ShoppingCart
                            action is TinkeringAction -> Icons.Rounded.Build
                            action is RestStopAction && action.cookSource != null -> Icons.Rounded.Restaurant
                            else -> Icons.Rounded.Hotel
                        }, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(when {
                            action.isFishingSpot() -> "Fish"
                            action is RestStopAction -> restStopServiceLabel(action)
                            else -> action.name.replaceFirstChar { it.titlecase() }
                        })
                    }
                }
            }
        }
        if (remaining.isNotEmpty() || (!isDark && ui.groundItems.isNotEmpty()) || specialExits.isNotEmpty()) {
            ExplorationHudCard(Modifier.testTag("exploration-context")) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    remaining.forEach { target ->
                        when (target) {
                            is InlineActionTarget.Room -> DesktopExplorationActionRow(target.action.name.replaceFirstChar { it.titlecase() },
                                when { (target.action as? RestStopAction)?.cookSource != null -> "cook"; target.action is RestStopAction -> "rest"; target.action is TravelAction -> "travel"; target.action is com.example.starborn.domain.model.ShopAction -> "shop"; else -> "inspect" },
                                !blocked && ui.actionHints[target.action.actionKey()]?.locked != true) { runtime.onActionSelected(target.action) }
                            is InlineActionTarget.Npc -> Unit
                            is InlineActionTarget.Enemy -> DesktopExplorationActionRow("Engage ${services.enemyDefinitions[target.id]?.name ?: target.label}", "enemy", !blocked) { runtime.engageEnemy(target.id) }
                        }
                    }
                    if (!isDark) ui.groundItems.forEach { (item, quantity) ->
                        DesktopExplorationActionRow("Collect ${runtime.itemDisplayName(item)} \u00D7$quantity", "item", !blocked) { runtime.collectGroundItem(item) }
                    }
                    specialExits.forEach { (direction, _) ->
                        DesktopExplorationActionRow(direction, "travel", !blocked) { runtime.travel(direction) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopIndependentHud(services: DesktopAppServices, ui: ExplorationUiState, isDark: Boolean, blocked: Boolean,
    onMenu: (DesktopMenuTab) -> Unit, onOpenControls: () -> Unit, onInteractFirst: () -> Unit, onChooseActions: () -> Unit, modifier: Modifier) {
    val detailsScroll = rememberScrollState()
    BoxWithConstraints(modifier.testTag("exploration-status")) {
    val mapHeight = (maxHeight * .28f).coerceIn(90.dp, 200.dp)
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        if (isDark || ui.minimap?.cells?.any { it.discovered || it.visited || it.isCurrent } == true) {
            val map = ui.minimap
            ExplorationHudCard(Modifier.heightIn(max = mapHeight).testTag("hud-minimap")) {
                Box(Modifier.padding(10.dp)) { DesktopExplorationMinimap(map, !blocked, obscured = isDark, roomName = services::roomTitle) { onMenu(DesktopMenuTab.MAP) } }
            }
        }
        DesktopExplorationScrollPane(detailsScroll, Modifier.weight(1f).fillMaxWidth().testTag("hud-details")) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                DesktopObjectiveCard(services, ui, blocked, onMenu)
                DesktopPartyCard(services, ui, blocked, onMenu)
            }
        }
    }
    }
}

@Composable
private fun DesktopObjectiveCard(services: DesktopAppServices, ui: ExplorationUiState, blocked: Boolean, onMenu: (DesktopMenuTab) -> Unit) {
    com.example.starborn.ui.ShiftSupplies(
        ui.shiftSupplies, ui.currentRoom?.id == "pit_jed_bunk", !blocked && ui.activeDialogue == null,
        services.exploration::dismissShiftSupplies, { onMenu(DesktopMenuTab.INVENTORY) }
    )
    DesktopTrackedQuestCard(services, ui, blocked) { onMenu(DesktopMenuTab.JOURNAL) }
}

@Composable
private fun DesktopPartyCard(services: DesktopAppServices, ui: ExplorationUiState, blocked: Boolean, onMenu: (DesktopMenuTab) -> Unit) {
    if (ui.partyStatus.members.isEmpty()) return
    val short = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height / LocalDensity.current.density < 800f
    val settings = LocalExplorationSettings.current
    ExplorationHudCard(Modifier.testTag("hud-party")) {
        Column(Modifier.fillMaxWidth().explorationFeedback(!blocked).clickable(enabled = !blocked) { onMenu(DesktopMenuTab.STATS) }
            .semantics { contentDescription = "Open party menu" }.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val menuBeacon = ui.isGearTutorialActive || ui.isTinkeringTutorialActive
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("PARTY", color = Color(0xFF91A8B3), style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (menuBeacon) {
                        Box(Modifier.size(7.dp).background(Color(0xFFFFD166), RoundedCornerShape(999.dp)))
                    }
                    Text(
                        text = if (ui.isTinkeringTutorialActive) "Tinker" else if (ui.isGearTutorialActive) "Equip" else "Manage",
                        color = if (menuBeacon) Color(0xFFFFD166) else PanelCyan.copy(alpha = .8f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            ui.partyStatus.members.forEach { member ->
                Row(Modifier.heightIn(min = if (settings.largeTouchTargets) 56.dp else if (short) 44.dp else 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    member.portraitPath?.let { Image(rememberDesktopAssetPainter(it, services.assetProvider), null,
                        Modifier.size(if (short) 32.dp else 36.dp).clip(RoundedCornerShape(10.dp)), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(member.name, color = Color(0xFFE0EBEF), style = MaterialTheme.typography.labelLarge)
                            Text("Lv. ${member.level}", color = Color(0xFF91A8B3), style = MaterialTheme.typography.labelSmall)
                        }
                        member.hpLabel?.let { Text(it, color = Color(0xFF91A8B3), style = MaterialTheme.typography.labelSmall) }
                        member.hpProgress?.let { hp -> LinearProgressIndicator(progress = { hp.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)), color = Color(0xFF65BFA5), trackColor = Color(0xFF203B39)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExplorationHudCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val contrast = LocalExplorationSettings.current.highContrastMode
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = if (contrast) Color.Black else Color(0xE007111A),
        border = BorderStroke(1.dp, if (contrast) Color.White else PanelBorder.copy(alpha = .55f)), content = content)
}

private val cardinalDirections = setOf("north", "south", "east", "west")

@Composable
private fun BoxScope.DesktopRoomNavigation(ui: ExplorationUiState, layout: PortraitBackdropLayout, blocked: Boolean,
    compact: Boolean, animate: Boolean, onTravel: (String) -> Unit) {
    val density = LocalDensity.current
    val indicators = if (ui.directionIndicators.isNotEmpty()) ui.directionIndicators.values.toList() else
        ui.availableConnections.filter { (direction, target) -> target != null && direction.lowercase() in cardinalDirections }.map { (direction, _) ->
            DirectionIndicatorUi(direction, if (ui.blockedDirections.any { it.equals(direction, true) }) DirectionIndicatorStatus.LOCKED else DirectionIndicatorStatus.UNEXPLORED)
        }
    indicators.forEach { indicator ->
        val direction = indicator.direction.lowercase()
        val center = layout.center
        val largeTargets = LocalExplorationSettings.current.largeTouchTargets
        val inset = with(density) { (if (largeTargets) 32.dp else 28.dp).toPx() }
        val northY = center.top + if (compact) with(density) { 102.dp.toPx() } else inset
        val position = when (direction) {
            "north" -> Offset(center.center.x, northY)
            "south" -> Offset(center.center.x, center.bottom - inset)
            "west" -> Offset(center.left + inset, center.center.y)
            "east" -> Offset(center.right - inset, center.center.y)
            "northeast" -> Offset(center.right - inset, northY)
            "northwest" -> Offset(center.left + inset, northY)
            "southeast" -> Offset(center.right - inset, center.bottom - inset)
            "southwest" -> Offset(center.left + inset, center.bottom - inset)
            else -> return@forEach
        }
        DesktopDirectionMarker(direction, indicator.status, blocked, animate,
            Modifier.offset { IntOffset((position.x - inset).roundToInt(), (position.y - inset).roundToInt()) }, onTravel)
    }
}

@Composable
private fun DesktopNpcPresenceChip(services: DesktopAppServices, ui: ExplorationUiState, npc: String, blocked: Boolean) {
    val key = npc.trim().lowercase(java.util.Locale.ROOT)
    val baseLabel = ui.npcPresenceNames[key] ?: npc
    val isVendor = key.contains("scrapper") || key.contains("vendor") || key.contains("merchant") || key.contains("mechanic") || key.contains("armorer") || key.contains("weaponsmith")
    val label = if (isVendor && !baseLabel.contains("Shop")) "$baseLabel [ 🛒 Shop ]" else baseLabel
    val portrait = ui.npcPortraitPaths[key]
    Surface(onClick = { services.exploration.onNpcInteraction(npc) }, enabled = !blocked,
        modifier = Modifier.explorationFeedback(!blocked).widthIn(min = 152.dp, max = 208.dp).height(if (LocalExplorationSettings.current.largeTouchTargets) 64.dp else 54.dp)
            .testTag("npc-$key").semantics { contentDescription = "Talk to $label" },
        color = if (LocalExplorationSettings.current.highContrastMode) Color.Black else Color(0xE6071018), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, if (LocalExplorationSettings.current.highContrastMode) Color.White else PanelCyan.copy(alpha = .54f))) {
        Row(Modifier.background(Brush.horizontalGradient(listOf(PanelCyan.copy(alpha = .18f), Color.Transparent)))
            .padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(36.dp).border(1.dp, PanelCyan.copy(alpha = .72f), CircleShape).padding(3.dp)
                .clip(CircleShape).background(PanelCyan.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                if (!portrait.isNullOrBlank()) Image(rememberDesktopAssetPainter(portrait, services.assetProvider), null,
                    Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                else Text(label.firstOrNull()?.uppercaseChar()?.toString() ?: "?", color = Color.White)
            }
            Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DesktopOverworldGateway(ui: ExplorationUiState, blocked: Boolean, onOpen: () -> Unit,
    routeLabel: String? = null, accent: Color = PanelCyan
) {
    val disembarking = ui.currentRoom?.id == com.example.starborn.domain.session.AstraTravel.ENTRY_ROOM_ID
    val tooltipText = routeLabel ?: if (disembarking) "Disembark from ship and return to surface" else "Travel to the regional hubs"
    DesktopTooltip(tooltipText) {
        Surface(onClick = onOpen, enabled = !blocked, modifier = Modifier.fillMaxWidth().explorationFeedback(!blocked).testTag("overworld-gateway")
            .semantics { contentDescription = routeLabel ?: if (disembarking) "Disembark from the Astra" else "Exit to Overworld" },
            color = if (LocalExplorationSettings.current.highContrastMode) Color.Black else Color(0xE6060F17), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, if (LocalExplorationSettings.current.highContrastMode) Color.White else accent.copy(alpha = .35f))) {
            Row(Modifier.background(Brush.horizontalGradient(listOf(accent.copy(alpha = .10f), Color.Transparent)))
                .padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Map, null, Modifier.size(26.dp), tint = accent)
                Text(routeLabel ?: if (disembarking) "DISEMBARK" else "OVERWORLD MAP", Modifier.weight(1f), color = Color.White,
                    style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("TRAVEL", color = accent, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
