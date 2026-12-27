package com.example.starborn.desktop.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.starborn.data.local.UserSettings
import com.example.starborn.desktop.DesktopAction
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.currentMusicPositionMs
import com.example.starborn.desktop.hasCue
import com.example.starborn.desktop.restartCurrentMusicFromStart
import com.example.starborn.desktop.setMusicPausedForOverlay
import com.example.starborn.desktop.ui.arcade.CanopyHopperArcadeScreen
import com.example.starborn.desktop.ui.arcade.DeepMineArcadeScreen
import com.example.starborn.desktop.ui.arcade.DesktopArcadeKeys
import com.example.starborn.desktop.ui.arcade.HarmonicPulseArcadeScreen
import com.example.starborn.desktop.ui.arcade.OrbitalDefenseArcadeScreen
import com.example.starborn.desktop.ui.arcade.SlagCatcherArcadeScreen
import com.example.starborn.desktop.ui.arcade.SpireInfiltratorArcadeScreen
import com.example.starborn.domain.audio.AudioCommand
import com.example.starborn.domain.audio.AudioCueType
import com.example.starborn.feature.arcade.domain.ArcadeIds
import com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi
import com.example.starborn.feature.exploration.presentation.AstraCatalog
import com.example.starborn.ui.arcade.AstraArcadeLoungeSurface
import java.awt.event.KeyEvent

@Composable
fun DesktopArcadeScreen(services: DesktopAppServices, onClose: () -> Unit) {
    val session by services.sessionStore.state.collectAsState()
    val settings by services.userSettingsStore.settings.collectAsState(initial = UserSettings())
    val inventory by services.inventoryService.state.collectAsState()
    val bindings = LocalDesktopKeyBindings.current
    val upKeyCode = bindings.awtKeyCode(DesktopAction.NORTH) ?: KeyEvent.VK_W
    val downKeyCode = bindings.awtKeyCode(DesktopAction.SOUTH) ?: KeyEvent.VK_S

    var playing by remember {
        mutableStateOf(
            services.activeArcadeCabinet?.takeIf { id ->
                val p = services.arcadeService.progress(id)
                p.repaired || p.installed
            }
        )
    }

    val entries = remember(session.arcadeProgress) {
        AstraCatalog.arcades.map { def ->
            val prog = session.arcadeProgress[def.id]
            val isInstalled = prog?.installed == true || prog?.repaired == true
            val isDiscovered = prog?.discovered == true || isInstalled
            AstraArcadeStatusUi(
                id = def.id,
                title = def.title,
                worldHint = def.worldHint,
                discovered = isDiscovered,
                installed = isInstalled,
                highScore = prog?.highScore ?: 0,
                claimedTiers = prog?.claimedTiers.orEmpty(),
                playCount = prog?.playCount ?: 0
            )
        }
    }

    var selectedIndex by remember {
        val initialIdx = services.activeArcadeCabinet
            ?.let { activeId -> entries.indexOfFirst { it.id == activeId } }
            ?.takeIf { it >= 0 }
            ?: entries.indexOfFirst { it.installed }.takeIf { it >= 0 }
            ?: 0
        mutableIntStateOf(initialIdx)
    }

    LaunchedEffect(playing) {
        services.gamepadService.context = services.gamepadService.context.copy(arcadeInGame = playing != null)
    }

    val back = {
        services.activeArcadeCabinet = null
        playing = null
    }
    val cue: (String) -> Unit = { cueName ->
        services.audioDriver.executeAll(services.audioRouter.commandsForUi(cueName))
    }

    DisposableEffect(playing) {
        val activeCabinet = playing
        if (activeCabinet != null) {
            val preferredCue = ArcadeIds.musicCueFor(activeCabinet)
            val resolvedCue = if (services.audioDriver.hasCue(preferredCue)) {
                preferredCue
            } else {
                ArcadeIds.DEFAULT_MUSIC_CUE
            }
            val music = services.audioRouter.temporaryMusic(resolvedCue)
            services.audioDriver.executeAll(music.enter)
            onDispose {
                services.audioDriver.setMusicPausedForOverlay(false, resolvedCue)
                services.audioDriver.executeAll(music.restore())
            }
        } else {
            onDispose {}
        }
    }

    if (playing == null) {
        DesktopArcadeKeys { keyCode, pressed ->
            if (pressed) {
                when (keyCode) {
                    KeyEvent.VK_UP, upKeyCode -> {
                        selectedIndex = (selectedIndex - 1 + entries.size) % entries.size
                        cue("action_inspect")
                    }
                    KeyEvent.VK_DOWN, downKeyCode -> {
                        selectedIndex = (selectedIndex + 1) % entries.size
                        cue("action_inspect")
                    }
                    KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                        val selected = entries.getOrNull(selectedIndex)
                        if (selected != null && selected.installed) {
                            playing = selected.id
                            cue("arcade_coin")
                        }
                    }
                    KeyEvent.VK_ESCAPE -> {
                        services.activeArcadeCabinet = null
                        onClose()
                    }
                }
            }
        }
    }

    when (playing) {
        ArcadeIds.DEEP_MINE -> DeepMineArcadeScreen(
            arcadeService = services.arcadeService,
            onBack = back,
            largeTouchTargets = settings.largeTouchTargets,
            reducedFlashes = settings.disableFlashes,
            onPlayCue = cue
        ) { id, isLooping ->
            val command = if (isLooping) {
                AudioCommand.Play(AudioCueType.UI, id, loop = true, gain = 0.65f, fadeMs = 0)
            } else {
                AudioCommand.Stop(AudioCueType.UI, id, fadeMs = 90)
            }
            services.audioDriver.execute(command)
        }
        ArcadeIds.CANOPY_HOPPER -> CanopyHopperArcadeScreen(
            services.arcadeService,
            back,
            settings.largeTouchTargets,
            settings.disableFlashes,
            cue
        )
        ArcadeIds.SPIRE_INFILTRATOR -> SpireInfiltratorArcadeScreen(
            services.arcadeService,
            back,
            settings.largeTouchTargets,
            settings.disableFlashes,
            cue
        )
        ArcadeIds.SLAG_CATCHER -> SlagCatcherArcadeScreen(
            services.arcadeService,
            back,
            settings.largeTouchTargets,
            settings.disableFlashes,
            cue
        )
        ArcadeIds.ORBITAL_DEFENSE -> OrbitalDefenseArcadeScreen(
            services.arcadeService,
            back,
            settings.largeTouchTargets,
            settings.disableFlashes,
            cue
        )
        ArcadeIds.HARMONIC_PULSE -> {
            val harmonicCueId = remember(services) {
                val preferred = ArcadeIds.musicCueFor(ArcadeIds.HARMONIC_PULSE)
                if (services.audioDriver.hasCue(preferred)) preferred else ArcadeIds.DEFAULT_MUSIC_CUE
            }
            HarmonicPulseArcadeScreen(
                arcadeService = services.arcadeService,
                onBack = back,
                largeTouchTargets = settings.largeTouchTargets,
                reducedFlashes = settings.disableFlashes,
                onPlayCue = cue,
                musicPositionSecondsProvider = {
                    services.audioDriver.currentMusicPositionMs(harmonicCueId)?.let { it / 1000f }
                },
                onRestartMusic = {
                    services.audioDriver.restartCurrentMusicFromStart(harmonicCueId)
                },
                onMusicPausedChanged = { isPaused ->
                    services.audioDriver.setMusicPausedForOverlay(isPaused, harmonicCueId)
                }
            )
        }
        else -> {
            val tokenCount = inventory.firstOrNull { it.item.id == ArcadeIds.TOKEN_ITEM_ID }?.quantity ?: 0
            val arcadeBackdrop = rememberDesktopAssetPainter(
                "images/rooms/astra/common_room_arcade_v1.webp",
                services.assetProvider
            )
            val dispenserPainter = rememberDesktopAssetPainter(
                "images/npcs/arcade_prize_dispenser_portrait_v2.webp",
                services.assetProvider
            )
            val prizesAvailable = remember(session.hubId, session.completedMilestones) {
                services.exploration.canOpenArcadePrizes
            }

            AstraArcadeLoungeSurface(
                games = entries,
                tokenBalance = tokenCount,
                prizesAvailable = prizesAvailable,
                backdropPainter = arcadeBackdrop,
                dispenserPainter = dispenserPainter,
                disableFlashes = settings.disableFlashes,
                isFullScreenParlor = true,
                launchInstalledOnCardTap = false,
                selectedIndexExternal = selectedIndex,
                onSelectedIndexChange = { selectedIndex = it },
                onInspectCue = { cue("action_inspect") },
                onLaunchCabinet = { cabinetId ->
                    playing = cabinetId
                    cue("arcade_coin")
                },
                onOpenPrizes = if (prizesAvailable) {
                    {
                        services.activeArcadeCabinet = null
                        services.exploration.openArcadePrizeDispenserFromParlor()
                        onClose()
                    }
                } else null,
                onClose = {
                    services.activeArcadeCabinet = null
                    onClose()
                }
            )
        }
    }
}
