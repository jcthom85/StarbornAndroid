package com.example.starborn.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.starborn.core.platform.AssetProvider
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.feature.exploration.viewmodel.ExplorationUiState

private val DESKTOP_CINEMATIC_ALIASES = mapOf(
    "intro_title_space_backdrop_portrait" to "images/cinematics/intro_title_space_backdrop.webp",
    "intro_v3_01_breach_hall" to "images/desktop/cinematics/prologue_01_breach_hall.webp",
    "intro_v3_02_door_buckling" to "images/desktop/cinematics/prologue_02_door_buckling.webp",
    "intro_v3_04_chime_launch" to "images/desktop/cinematics/prologue_04_chime_launch.webp",
    "intro_v4_06_stasis_seal" to "images/desktop/cinematics/prologue_06a_stasis_seal.webp",
    "intro_v5_06_stasis_locked" to "images/desktop/cinematics/prologue_06b_stasis_locked.webp",
    "w6_ending_morning_v1" to "images/desktop/cinematics/morning.webp"
)

internal fun resolveDesktopWidescreenPath(path: String?, assets: AssetProvider): String? {
    if (path.isNullOrBlank()) return null
    if (path.startsWith("images/rooms/")) {
        val relative = path.removePrefix("images/rooms/")
        val stem = relative.substringBeforeLast('.')
        val worldDir = relative.substringBefore('/', "")
        val fileStem = relative.substringAfterLast('/').substringBeforeLast('.')
        return buildList {
            if (worldDir.isNotEmpty()) {
                add("images/desktop/rooms/$worldDir/${fileStem}_revised.webp")
            }
            add("images/desktop/rooms/$relative")
            add("images/desktop/rooms/$stem.webp")
            add("images/desktop/rooms/$stem.jpg")
            add("images/desktop/rooms/$stem.png")
        }.distinct().firstOrNull(assets::exists)
    }
    if (path.startsWith("images/cinematics/")) {
        val fileName = path.substringAfterLast('/')
        val stem = fileName.substringBeforeLast('.')
        return buildList {
            add("images/desktop/cinematics/$fileName")
            add("images/desktop/cinematics/$stem.webp")
            add("images/desktop/cinematics/$stem.jpg")
            add("images/desktop/cinematics/$stem.png")
            DESKTOP_CINEMATIC_ALIASES[stem]?.let(::add)
            add("images/desktop/cinematics/upgraded/$fileName")
            add("images/desktop/cinematics/upgraded/$stem.webp")
            add("images/desktop/cinematics/upgraded/$stem.jpg")
            add("images/desktop/cinematics/upgraded/$stem.png")
        }.distinct().firstOrNull(assets::exists)
    }
    return null
}

private fun wideRoomPath(path: String?, assets: AssetProvider): String? =
    resolveDesktopWidescreenPath(path, assets)

@Composable
internal fun rememberDesktopRoomPainter(path: String?, assets: AssetProvider) =
    rememberDesktopAssetPainter(remember(path, assets) { wideRoomPath(path, assets) ?: path }, assets)

/**
 * Center artwork travels with smooth, symmetrical parallax along the direction of travel;
 * ambient atmospheric extensions crossfade smoothly without displacement.
 */
@Composable
internal fun DesktopRoomTransitionBackdrop(
    services: DesktopAppServices,
    ui: ExplorationUiState,
    progress: Float,
    background: String?,
    isDark: Boolean = false,
    content: @Composable BoxWithConstraintsScope.(PortraitBackdropLayout) -> Unit
) {
    val painter = rememberDesktopRoomPainter(background, services.assetProvider)
    if (ui.currentRoom?.id == "astra_bridge") {
        rememberDesktopRoomPainter("images/rooms/astra/bridge_flight.webp", services.assetProvider)
        rememberDesktopRoomPainter("images/rooms/astra/bridge_shutters.webp", services.assetProvider)
    }
    val outgoing = rememberDesktopRoomPainter(ui.roomTransition?.fromBackgroundImage, services.assetProvider)
    val settings = LocalExplorationSettings.current
    val reducedMotion = settings.disableScreenshake || settings.disableFlashes
    val direction = ui.roomTransition?.direction

    // Physical travel direction:
    // Moving east means camera pans east: incoming enters from right (+X), outgoing exits left (-X).
    // Moving south means camera pans south: incoming enters from bottom (+Y), outgoing exits top (-Y).
    val moveSignX = when (direction?.lowercase()) { "east" -> 1f; "west" -> -1f; else -> 0f }
    val moveSignY = when (direction?.lowercase()) { "south" -> 1f; "north" -> -1f; else -> 0f }

    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val density = LocalDensity.current
        // Reserve the authored aspect ratio before the bitmap decodes.
        val hasWideArt = remember(background, services.assetProvider) {
            wideRoomPath(background, services.assetProvider) != null
        }
        val imageSize = if (hasWideArt) Size(16f, 9f) else Size(1088f, 1920f)
        val layout = portraitBackdropLayout(with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) }, imageSize)
        val moving = ui.roomTransition?.fromBackgroundImage != null && progress < 1f
        val clampedProgress = progress.coerceIn(0f, 1f)
        // Smooth hermite curve for tactile, fluid deceleration
        val eased = clampedProgress * clampedProgress * (3f - 2f * clampedProgress)

        val travelDistanceX = layout.center.width * 0.11f
        val travelDistanceY = layout.center.height * 0.11f

        val outgoingIsDark = ui.roomTransition?.fromIsDark == true
        // Extension background atmosphere crossfades cleanly (each layer carries its own darkness)
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (moving) eased else 1f }) {
            DesktopPortraitBackdrop(painter, null, showCenter = false)
            if (isDark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)))
        }
        if (moving) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - eased }) {
                DesktopPortraitBackdrop(outgoing, null, showCenter = false)
                if (outgoingIsDark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)))
            }
        }

        // Incoming center room artwork
        Box(Modifier.fillMaxSize().graphicsLayer {
            translationX = if (reducedMotion) 0f else moveSignX * travelDistanceX * (1f - eased)
            translationY = if (reducedMotion) 0f else moveSignY * travelDistanceY * (1f - eased)
            alpha = if (moving) (eased * 1.15f).coerceIn(0f, 1f) else 1f
            scaleX = if (reducedMotion) 1f else 0.99f + 0.01f * eased
            scaleY = scaleX
        }) {
            DesktopPortraitBackdrop(painter, ui.currentRoom?.title, showExtensions = false)
            if (isDark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)))
        }

        // Outgoing center room artwork
        if (moving) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                translationX = if (reducedMotion) 0f else -moveSignX * travelDistanceX * eased
                translationY = if (reducedMotion) 0f else -moveSignY * travelDistanceY * eased
                alpha = (1f - eased).coerceIn(0f, 1f)
                scaleX = if (reducedMotion) 1f else 1f - 0.01f * eased
                scaleY = scaleX
            }) {
                DesktopPortraitBackdrop(outgoing, null, showExtensions = false)
                if (outgoingIsDark) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.85f)))
            }
        }

        content(layout)
    }
}
