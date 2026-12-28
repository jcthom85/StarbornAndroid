package com.example.starborn.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.starborn.core.platform.AssetProvider
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.desktop.ui.DesktopBitmapPainter
import com.example.starborn.desktop.ui.rememberDesktopAssetPainter
import com.example.starborn.domain.combat.CombatSide
import com.example.starborn.domain.combat.Combatant
import com.example.starborn.domain.combat.CombatantState
import com.example.starborn.domain.combat.StatBlock
import com.example.starborn.shared.combat.CombatConditionArt
import com.example.starborn.shared.combat.CombatConditionOverlay
import com.example.starborn.shared.combat.ConditionArtPreview
import com.example.starborn.shared.combat.ConditionPreviewControls
import com.example.starborn.shared.combat.LocalConditionArtPreview
import com.example.starborn.shared.combat.LocalConditionFlashesDisabled
import com.example.starborn.shared.combat.LocalConditionMotionDisabled
import com.example.starborn.shared.combat.LocalConditionTextureLoader
import com.example.starborn.shared.combat.supportsTickPulse

private const val REVIEW_ENEMY_LARGE_ID = "review_enemy_large"
private const val REVIEW_ENEMY_PHONE_ID = "review_enemy_phone"
private const val REVIEW_CREW_FACE_ID = "review_crew_face"

private val ReviewTargets = setOf(REVIEW_ENEMY_LARGE_ID, REVIEW_ENEMY_PHONE_ID, REVIEW_CREW_FACE_ID)

fun main() = application {
    val assetProvider = remember { DesktopAssetProvider() }
    val entries = CombatConditionArt.entries

    var preview by remember {
        mutableStateOf(
            ConditionArtPreview(
                effect = CombatConditionArt.FREEZE,
                replay = 1,
                targets = ReviewTargets,
                visible = true,
                tickReplay = 0
            )
        )
    }
    var autoCycle by remember { mutableStateOf(true) }
    var reducedMotion by remember { mutableStateOf(false) }
    var disableFlashes by remember { mutableStateOf(false) }
    var useBulwark by remember { mutableStateOf(false) }

    fun stepEffect(delta: Int) {
        val idx = entries.indexOf(preview.effect).coerceAtLeast(0)
        val next = entries[(idx + delta + entries.size) % entries.size]
        preview = preview.copy(effect = next, replay = preview.replay + 1, visible = true)
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Hold the Stars — Status VFX Reviewer",
        state = rememberWindowState(
            size = DpSize(1060.dp, 760.dp),
            position = WindowPosition.Aligned(Alignment.Center)
        ),
        onPreviewKeyEvent = { event ->
            if (event.type != KeyEventType.KeyDown) return@Window false
            when (event.key) {
                Key.DirectionLeft -> {
                    stepEffect(-1); true
                }
                Key.DirectionRight -> {
                    stepEffect(1); true
                }
                Key.Spacebar, Key.Enter -> {
                    preview = preview.copy(replay = preview.replay + 1, visible = true); true
                }
                Key.X -> {
                    preview = preview.copy(visible = false); true
                }
                Key.T -> {
                    preview = preview.copy(visible = true, tickReplay = preview.tickReplay + 1); true
                }
                Key.L -> {
                    autoCycle = !autoCycle; true
                }
                else -> false
            }
        }
    ) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            CompositionLocalProvider(
                LocalConditionArtPreview provides preview,
                LocalConditionMotionDisabled provides reducedMotion,
                LocalConditionFlashesDisabled provides disableFlashes,
                LocalConditionTextureLoader provides { path ->
                    rememberDesktopAssetPainter(path, assetProvider, Color.Transparent)
                        .takeIf { it is DesktopBitmapPainter }
                }
            ) {
                StatusVfxReviewerContent(
                    assetProvider = assetProvider,
                    preview = preview,
                    autoCycle = autoCycle,
                    reducedMotion = reducedMotion,
                    disableFlashes = disableFlashes,
                    useBulwark = useBulwark,
                    onChoose = { effect ->
                        preview = preview.copy(effect = effect, replay = preview.replay + 1, visible = true)
                    },
                    onReplayEnter = {
                        preview = preview.copy(replay = preview.replay + 1, visible = true)
                    },
                    onPlayExit = {
                        preview = preview.copy(visible = false)
                    },
                    onPlayTick = {
                        preview = preview.copy(visible = true, tickReplay = preview.tickReplay + 1)
                    },
                    onToggleAutoCycle = { autoCycle = !autoCycle },
                    onToggleReducedMotion = { reducedMotion = !reducedMotion },
                    onToggleDisableFlashes = { disableFlashes = !disableFlashes },
                    onToggleEnemy = { useBulwark = !useBulwark },
                    onClose = ::exitApplication
                )
            }
        }
    }
}

@Composable
private fun StatusVfxReviewerContent(
    assetProvider: AssetProvider,
    preview: ConditionArtPreview,
    autoCycle: Boolean,
    reducedMotion: Boolean,
    disableFlashes: Boolean,
    useBulwark: Boolean,
    onChoose: (CombatConditionArt) -> Unit,
    onReplayEnter: () -> Unit,
    onPlayExit: () -> Unit,
    onPlayTick: () -> Unit,
    onToggleAutoCycle: () -> Unit,
    onToggleReducedMotion: () -> Unit,
    onToggleDisableFlashes: () -> Unit,
    onToggleEnemy: () -> Unit,
    onClose: () -> Unit
) {
    val enemyPath = if (useBulwark) {
        "images/enemies/acoustic_bulwark_combat.png"
    } else {
        "images/enemies/pressure_hauler_combat.png"
    }
    val enemyName = if (useBulwark) "Acoustic Bulwark" else "Pressure Hauler"
    val crewPath = "images/characters/nova_portrait.png"

    val enemyLarge = remember { reviewerActor(REVIEW_ENEMY_LARGE_ID, "Enemy", CombatSide.ENEMY) }
    val enemyPhone = remember { reviewerActor(REVIEW_ENEMY_PHONE_ID, "Enemy", CombatSide.ENEMY) }
    val crewFace = remember { reviewerActor(REVIEW_CREW_FACE_ID, "Nova", CombatSide.PLAYER) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0F1A), Color(0xFF121A2A), Color(0xFF0B101B))
                )
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header + quick toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Combat Status VFX Reviewer",
                    color = Color(0xFFF1F5F9),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Keys: ←/→ step · Space Enter · T Tick · X Exit · L Loop",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
            }
            FilterChip(
                selected = useBulwark,
                onClick = onToggleEnemy,
                label = { Text("Enemy: $enemyName", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF25354D))
            )
            FilterChip(
                selected = reducedMotion,
                onClick = onToggleReducedMotion,
                label = { Text("Reduced Motion", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF334155))
            )
            FilterChip(
                selected = disableFlashes,
                onClick = onToggleDisableFlashes,
                label = { Text("No Flashes", fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFF334155))
            )
        }

        // Live stage showing Inspect Zoom + Phone Size + Crew Portrait simultaneously
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            color = Color(0xFF0D1422),
            border = BorderStroke(1.dp, Color(0xFF27354A)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1D283D), Color(0xFF0C121E)),
                            radius = 750f
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    StageCard(
                        title = "$enemyName · Inspect",
                        subtitle = "240dp · full detail",
                        spritePath = enemyPath,
                        actor = enemyLarge,
                        assetProvider = assetProvider,
                        size = 240.dp,
                        face = false
                    )
                    StageCard(
                        title = "$enemyName · Phone",
                        subtitle = "132dp · Pixel 8a scale",
                        spritePath = enemyPath,
                        actor = enemyPhone,
                        assetProvider = assetProvider,
                        size = 132.dp,
                        face = false
                    )
                    StageCard(
                        title = "Nova · Crew Face",
                        subtitle = "112dp · roster overlay",
                        spritePath = crewPath,
                        actor = crewFace,
                        assetProvider = assetProvider,
                        size = 112.dp,
                        face = true
                    )
                }

                // Live phase status pill in top-right of stage
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                    color = Color(0xCC0F172A),
                    border = BorderStroke(1.dp, preview.effect.accent.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = buildString {
                            append(if (preview.visible) "ACTIVE" else "EXITING / CLEARED")
                            if (preview.effect.supportsTickPulse()) append(" · DoT/HoT Tick")
                        },
                        color = preview.effect.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Shared ConditionPreviewControls
        ConditionPreviewControls(
            active = preview.effect,
            onChoose = onChoose,
            onClose = onClose,
            isVisible = preview.visible,
            autoCycle = autoCycle,
            onReplayEnter = onReplayEnter,
            onPlayExit = onPlayExit,
            onPlayTick = onPlayTick,
            onToggleAutoCycle = onToggleAutoCycle,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StageCard(
    title: String,
    subtitle: String,
    spritePath: String,
    actor: CombatantState,
    assetProvider: AssetProvider,
    size: Dp,
    face: Boolean
) {
    val painter = rememberDesktopAssetPainter(spritePath, assetProvider, Color.Transparent)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (face) {
                        Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF172235))
                    } else Modifier
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Image(
                painter = painter,
                contentDescription = title,
                contentScale = if (face) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            CombatConditionOverlay(
                actor = actor,
                log = emptyList(),
                modifier = Modifier.fillMaxSize(),
                face = face
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(title, color = Color(0xFFE2E8F0), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
    }
}

private fun reviewerActor(id: String, name: String, side: CombatSide): CombatantState {
    val stats = StatBlock(
        maxHp = 100,
        strength = 10,
        vitality = 10,
        agility = 10,
        focus = 10,
        luck = 5,
        speed = 10
    )
    return CombatantState(
        combatant = Combatant(id = id, name = name, side = side, stats = stats),
        hp = 100,
        stability = 35
    )
}
