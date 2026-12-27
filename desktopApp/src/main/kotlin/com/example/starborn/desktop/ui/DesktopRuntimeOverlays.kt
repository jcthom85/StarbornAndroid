package com.example.starborn.desktop.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import com.example.starborn.ui.arcade.ArcadePanelAccent
import com.example.starborn.ui.arcade.arcadeMarqueeColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.feature.exploration.presentation.canPresentLevelUp
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.viewmodel.ExplorationController
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DesktopRuntimeOverlays(
    services: DesktopAppServices,
    runtime: ExplorationController,
    ui: ExplorationUiState,
    externalModal: Boolean = false
) {
    if (ui.showBurgQuestAstraExitDialog) {
        DesktopConsoleModal(
            eyebrow = "Astra Flight Deck",
            title = "Explore the Astra",
            onDismiss = runtime::dismissBurgQuestAstraExitDialog,
            accent = FieldMenuDesign.gold,
            maxWidth = 520.dp,
            testTag = "astra-burgquest-exit-modal",
            footer = {
                Button(
                    onClick = runtime::dismissBurgQuestAstraExitDialog,
                    modifier = Modifier.desktopPointerHover(),
                    colors = ButtonDefaults.buttonColors(containerColor = FieldMenuDesign.gold, contentColor = Color(0xFF1A1408))
                ) {
                    Text("Continue exploring", fontWeight = FontWeight.Bold)
                }
            }
        ) {
            Text(
                "Disembarking is unavailable during the BurgQuest demo. Explore the ship, simulation deck or workbench before finishing your visit.",
                color = FieldMenuDesign.text,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }

    if (ui.isAstraRecreationVisible) {
        val entries: List<AstraArcadeStatusUi> = if (ui.astraArcadeEntries.isNotEmpty()) {
            ui.astraArcadeEntries
        } else {
            ui.astraArcades.map { arcade ->
                AstraArcadeStatusUi(
                    id = arcade.id,
                    title = arcade.title,
                    worldHint = arcade.worldHint,
                    discovered = true,
                    installed = true,
                    highScore = 0,
                    claimedTiers = emptySet()
                )
            }
        }
        val arcadeBackdrop = rememberDesktopAssetPainter(
            "images/rooms/astra/common_room_arcade_v1.webp",
            services.assetProvider
        )
        val dispenserPainter = rememberDesktopAssetPainter(
            "images/npcs/arcade_prize_dispenser_portrait_v2.webp",
            services.assetProvider
        )
        com.example.starborn.ui.arcade.AstraArcadeLoungeDialog(
            games = entries,
            tokenBalance = ui.astraArcadeTokens,
            prizesAvailable = ui.astraPrizesAvailable,
            backdropPainter = arcadeBackdrop,
            dispenserPainter = dispenserPainter,
            launchInstalledOnCardTap = true,
            onLaunchCabinet = runtime::openRecreationArcade,
            onOpenPrizes = runtime::openRecreationPrizes,
            onClose = runtime::closeAstraRecreation,
            testTag = "astra-recreation-console"
        )
    }

    ui.astraFacility?.let { facility ->
        DesktopConsoleModal(
            eyebrow = "Astra Shipboard Terminal",
            title = facility.title,
            onDismiss = runtime::closeAstraFacility,
            accent = FieldMenuDesign.cyan,
            maxWidth = 680.dp,
            testTag = "astra-facility-console",
            footer = {
                TextButton(onClick = runtime::closeAstraFacility, modifier = Modifier.desktopPointerHover()) {
                    Text("Close")
                }
            }
        ) {
            if (facility.recordSection != null && facility.recordSection != "records") {
                DesktopCargoRecordTabs(facility.recordSection.orEmpty(), runtime::selectCargoRecord)
            }
            DesktopConsoleLazyList(accent = FieldMenuDesign.cyan) {
                if (facility.entries.isEmpty()) {
                    item {
                        Text(if (facility.recordSection == null) "The crew is out just now." else "No entries recorded.",
                            color = FieldMenuDesign.textMuted)
                    }
                }
                items(facility.entries) { entry ->
                    val action = entry.action
                    if (action != null) {
                        OutlinedButton(
                            onClick = { runtime.selectAstraFacilityEntry(action) },
                            modifier = Modifier.fillMaxWidth().desktopPointerHover(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = FieldMenuDesign.cyan)
                                Text(entry.body, style = MaterialTheme.typography.bodySmall, color = FieldMenuDesign.textMuted)
                            }
                        }
                    } else {
                        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall)
                            if (entry.body.isNotBlank()) Text(entry.body, color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (ui.isCatchLogVisible) {
        val records = ui.fishingJournal.flatMap { it.species }.groupBy { it.itemId }
        val caughtCount = records.values.count { list -> list.any { it.caught } }
        val totalSpecies = records.size
        DesktopConsoleModal(
            eyebrow = "Specimen Archive",
            title = "Astra Catch Log",
            onDismiss = runtime::closeCatchLog,
            accent = FieldMenuDesign.cyan,
            maxWidth = 680.dp,
            testTag = "astra-catch-log-console",
            headerTrailing = {
                Surface(
                    color = FieldMenuDesign.cyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        "$caughtCount/$totalSpecies species recorded",
                        color = FieldMenuDesign.cyan,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            },
            footer = {
                TextButton(onClick = runtime::closeCatchLog, modifier = Modifier.desktopPointerHover()) {
                    Text("Close")
                }
            }
        ) {
            DesktopCargoRecordTabs("catch", runtime::selectCargoRecord)
            Text(
                "Cargo Bay specimen archive. Records remain after cooking or selling.",
                color = FieldMenuDesign.textMuted,
                style = MaterialTheme.typography.bodySmall
            )
            DesktopConsoleLazyList(accent = FieldMenuDesign.cyan) {
                if (ui.fishingJournal.isEmpty()) {
                    item(key = "catch-empty") {
                        Text("Your catches will appear here after fishing.", color = FieldMenuDesign.textMuted)
                    }
                }
                items(ui.fishingJournal, key = { it.zoneId }) { zone ->
                    Surface(
                        color = FieldMenuDesign.panel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                zone.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = FieldMenuDesign.gold
                            )
                            zone.species.forEach { fish ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (!fish.caught) "Undiscovered species"
                                        else fish.name + if (fish.clean) " - Clean catch" else " - Caught",
                                        color = if (fish.caught) FieldMenuDesign.text else FieldMenuDesign.textMuted,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (fish.caught && fish.clean) {
                                        Surface(
                                            color = Color(0xFF80E7A0).copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = BorderStroke(1.dp, Color(0xFF80E7A0).copy(alpha = 0.55f))
                                        ) {
                                            Text(
                                                "CLEAN",
                                                color = Color(0xFF80E7A0),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (ui.isMilestoneGalleryVisible) {
        DesktopConsoleModal(
            eyebrow = "Campaign Chronicle",
            title = "Milestone gallery",
            onDismiss = runtime::closeMilestoneGallery,
            accent = FieldMenuDesign.gold,
            maxWidth = 660.dp,
            testTag = "astra-milestone-gallery-console",
            footer = {
                TextButton(onClick = runtime::closeMilestoneGallery, modifier = Modifier.desktopPointerHover()) {
                    Text("Close")
                }
            }
        ) {
            DesktopConsoleLazyList(accent = FieldMenuDesign.gold) {
                if (ui.milestoneBands.isEmpty()) {
                    item(key = "milestones-empty") {
                        Text("Your journey's milestones will appear here.", color = FieldMenuDesign.textMuted)
                    }
                }
                itemsIndexed(ui.milestoneBands) { index, band ->
                    Surface(
                        color = FieldMenuDesign.panel,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = FieldMenuDesign.gold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    "%02d".format(index + 1),
                                    color = FieldMenuDesign.gold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                            Text(band.message, color = FieldMenuDesign.text, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }

    if (ui.isAstraNavConsoleVisible) {
        DesktopConsoleModal(
            eyebrow = "Astra Helm · Navigation",
            title = "Astra navigation",
            onDismiss = runtime::dismissAstraNavConsole,
            accent = FieldMenuDesign.cyan,
            maxWidth = 680.dp,
            testTag = "astra-nav-console",
            footer = {
                TextButton(
                    onClick = runtime::disembarkAstra,
                    enabled = ui.astraTransitTitle == null,
                    modifier = Modifier.desktopPointerHover(ui.astraTransitTitle == null)
                ) {
                    Text("Disembark", color = FieldMenuDesign.gold, fontWeight = FontWeight.SemiBold)
                }
                TextButton(onClick = runtime::dismissAstraNavConsole, modifier = Modifier.desktopPointerHover()) {
                    Text("Close")
                }
            }
        ) {
            Surface(
                color = FieldMenuDesign.panel,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        ui.astraTransitTitle ?: ui.astraArrivalTitle ?: "Docked: ${ui.astraDockedTitle}",
                        color = FieldMenuDesign.gold,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    if (ui.astraRouteHint.isNotBlank()) {
                        Text(ui.astraRouteHint, color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            DesktopConsoleLazyList(accent = FieldMenuDesign.cyan, maxHeight = 360.dp) {
                items(ui.astraDestinations, key = { "${it.worldId}:${it.hubId}:${it.roomId}" }) { destination ->
                    OutlinedButton(
                        onClick = {
                            runtime.travelToWorldFromAstra(
                                destination.worldId,
                                destination.hubId,
                                destination.roomId,
                                destination.nodeId
                            )
                        },
                        enabled = ui.astraTransitTitle == null,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.42f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF0B1924),
                            contentColor = FieldMenuDesign.text
                        ),
                        modifier = Modifier.fillMaxWidth().desktopPointerHover(ui.astraTransitTitle == null)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(destination.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = FieldMenuDesign.cyan)
                            Text(destination.desc, style = MaterialTheme.typography.bodySmall, color = FieldMenuDesign.textMuted)
                        }
                    }
                }
            }
        }
    }

    if (ui.isSimulationDeckVisible) {
        DesktopConsoleModal(
            eyebrow = "Combat Holodeck",
            title = "Simulation deck",
            onDismiss = runtime::dismissSimulationDeck,
            accent = FieldMenuDesign.cyan,
            maxWidth = 700.dp,
            testTag = "astra-simulation-console",
            footer = {
                TextButton(onClick = runtime::dismissSimulationDeck, modifier = Modifier.desktopPointerHover()) {
                    Text("Close")
                }
            }
        ) {
            DesktopConsoleLazyList(accent = FieldMenuDesign.cyan) {
                item(key = "sim-rules") {
                    Text(AstraCatalog.simulationRules, color = FieldMenuDesign.text, style = MaterialTheme.typography.bodyMedium)
                }
                item(key = "sim-hint") {
                    Text(
                        "More programs unlock as the crew completes campaign encounters.",
                        color = FieldMenuDesign.textMuted,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                ui.availableSimulations.groupBy { it.category }.forEach { (category, programs) ->
                    item(key = "sim-cat-$category") {
                        Text(
                            category.uppercase(),
                            color = FieldMenuDesign.gold,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        )
                    }
                    items(programs, key = { it.title }) { program ->
                        Surface(
                            color = FieldMenuDesign.panel,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { runtime.launchSimulationCombat(program.enemyIds) },
                                    modifier = Modifier.desktopPointerHover(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = FieldMenuDesign.cyan.copy(alpha = 0.22f),
                                        contentColor = FieldMenuDesign.text
                                    ),
                                    border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.6f))
                                ) {
                                    Text(program.title, fontWeight = FontWeight.Bold)
                                }
                                Text(program.description, color = FieldMenuDesign.textMuted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (ui.isTapeDeckVisible) {
        val ownedTapeIds = remember(ui.inventoryPreview) {
            ui.inventoryPreview.filter { it.quantity > 0 }.map { it.id }.toSet()
        }
        com.example.starborn.ui.vhs.GreatFrontierScreeningDeckDialog(
            ownedTapeIds = ownedTapeIds,
            screenedTapeIds = ui.screenedTapeIds,
            isCollectionComplete = ui.isGreatFrontierComplete,
            playingTapeId = ui.playingTapeId,
            isPaused = ui.isTapePaused,
            playbackMode = ui.tapePlaybackMode,
            audioDriver = services.audioDriver,
            cassettePainterFor = { path ->
                rememberDesktopAssetPainter(path, services.assetProvider)
            },
            onPlayTrack = { tapeId, cueId -> runtime.playTapeTrack(tapeId, cueId) },
            onSetPaused = { paused -> runtime.setTapePaused(paused) },
            onCyclePlaybackMode = runtime::cycleTapePlaybackMode,
            onStepAdjacentTape = runtime::stepAdjacentOwnedTape,
            onTrackEnded = runtime::onTapeTrackEnded,
            onStopTrack = runtime::stopTapeTrack,
            onDismiss = runtime::dismissTapeDeck,
            disableFlashes = ui.settings.disableFlashes,
            testTag = "astra-tape-deck-console"
        )
    }

    ui.levelUpPrompt?.takeIf { canPresentLevelUp(ui, externalModal) }?.let { level ->
        val portraitPath = "images/characters/emotes/${level.characterId}_cool.png"
        DesktopConsoleModal(
            eyebrow = "Progression",
            title = "${level.characterName} · Level ${level.newLevel}",
            onDismiss = runtime::dismissLevelUpPrompt,
            accent = FieldMenuDesign.gold,
            maxWidth = 540.dp,
            testTag = "exploration-level-up-modal",
            footer = {
                Button(
                    onClick = runtime::dismissLevelUpPrompt,
                    modifier = Modifier.desktopPointerHover(),
                    colors = ButtonDefaults.buttonColors(containerColor = FieldMenuDesign.gold, contentColor = Color(0xFF1A1408))
                ) {
                    Text("Continue", fontWeight = FontWeight.Bold)
                }
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().informationAcknowledgement(runtime::dismissLevelUpPrompt),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF0B0F15))
                        .border(1.dp, FieldMenuDesign.gold.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = rememberDesktopAssetPainter(portraitPath, services.assetProvider),
                        contentDescription = level.characterName,
                        modifier = Modifier.matchParentSize().padding(4.dp),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    level.statChanges.forEach { stat ->
                        Text("${stat.label}: ${stat.value}", color = FieldMenuDesign.text, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (level.unlockedSkills.isNotEmpty()) {
                HorizontalDivider(color = FieldMenuDesign.gold.copy(alpha = 0.25f))
                Text("Unlocked Abilities", color = FieldMenuDesign.gold, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    level.unlockedSkills.forEach { skill ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = FieldMenuDesign.gold.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                "Unlocked: ${skill.name}",
                                color = FieldMenuDesign.text,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    ui.skillTreeOverlay?.takeUnless { ui.isMenuOverlayVisible }?.let { tree ->
        DesktopFieldMenuTheme(services) {
            DesktopConsoleModal(
                eyebrow = "Skill Network · ${tree.availableAp} AP Available",
                title = "${tree.characterName} · ${tree.availableAp} AP available",
                onDismiss = runtime::closeSkillTreeOverlay,
                accent = FieldMenuDesign.gold,
                maxWidth = 1180.dp,
                maxHeightFraction = 0.90f,
                testTag = "standalone-skill-tree-console",
                footer = {
                    TextButton(onClick = runtime::closeSkillTreeOverlay, modifier = Modifier.desktopPointerHover()) {
                        Text("Close")
                    }
                }
            ) {
                Box(modifier = Modifier.fillMaxWidth().heightIn(min = 420.dp, max = 620.dp)) {
                    DesktopMenuSkillsContent(services, tree)
                }
            }
        }
    }

    ui.questDetail?.takeUnless { ui.isMenuOverlayVisible }?.let { quest ->
        DesktopConsoleModal(
            eyebrow = if (quest.tracked) "Tracked Mission" else "Mission Dossier",
            title = quest.title,
            onDismiss = runtime::closeQuestDetails,
            accent = FieldMenuDesign.gold,
            maxWidth = 640.dp,
            testTag = "standalone-quest-detail-console",
            footer = {
                OutlinedButton(
                    onClick = { runtime.toggleQuestTracking(quest.id) },
                    modifier = Modifier.desktopPointerHover(),
                    border = BorderStroke(1.dp, FieldMenuDesign.gold.copy(alpha = 0.6f))
                ) {
                    Text(if (quest.tracked) "Stop tracking" else "Track quest", color = FieldMenuDesign.gold)
                }
                TextButton(onClick = runtime::closeQuestDetails, modifier = Modifier.desktopPointerHover()) {
                    Text("Close")
                }
            }
        ) {
            DesktopMenuScrollPane(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                Text(quest.description ?: quest.summary, color = FieldMenuDesign.text, style = MaterialTheme.typography.bodyMedium)
                if (quest.objectives.isNotEmpty()) {
                    HorizontalDivider(color = FieldMenuDesign.gold.copy(alpha = 0.22f))
                    Text("Objectives", color = FieldMenuDesign.gold, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    quest.objectives.forEach { obj ->
                        Text(
                            "${if (obj.completed) "✓" else "○"} ${obj.text}",
                            color = if (obj.completed) Color(0xFF80E7A0) else FieldMenuDesign.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                if (quest.rewards.isNotEmpty()) {
                    HorizontalDivider(color = FieldMenuDesign.gold.copy(alpha = 0.22f))
                    Text("Rewards", color = FieldMenuDesign.cyan, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        quest.rewards.forEach { reward ->
                            Surface(
                                color = FieldMenuDesign.cyan.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, FieldMenuDesign.cyan.copy(alpha = 0.4f))
                            ) {
                                Text(reward, color = FieldMenuDesign.text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopCargoRecordTabs(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("records" to "Overview", "cargo" to "Supplies", "catch" to "Catch Log", "relics" to "Relics").forEach { (id, label) ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(id) },
                modifier = Modifier.desktopPointerHover(),
                label = { Text(label) }
            )
        }
    }
}
