package com.example.starborn.desktop.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import com.example.starborn.core.platform.DesktopAssetProvider
import com.example.starborn.desktop.DesktopAppServices
import com.example.starborn.desktop.hasCue
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemUseController
import com.example.starborn.domain.model.itemIconAssetPath
import com.example.starborn.ui.cooking.CookingStation

@Composable
fun DesktopCookingScreen(
    craftingService: CraftingService,
    inventoryService: InventoryService,
    source: String?,
    onBack: () -> Unit,
    onPlayAudio: (String) -> Unit = {},
    onCookAndEat: (suspend (String, String?, Int, Boolean) -> ItemUseController.Result)? = null,
    modifier: Modifier = Modifier,
    highContrastMode: Boolean = false,
    largeTouchTargets: Boolean = false,
    characterName: (String) -> String = { it },
    services: DesktopAppServices? = null
) {
    DisposableEffect(services) {
        val music = if (services != null && services.audioDriver.hasCue("music_cooking_kitchen")) {
            services.audioRouter.temporaryMusic("music_cooking_kitchen").also {
                services.audioDriver.executeAll(it.enter)
            }
        } else null
        onDispose { music?.let { services?.audioDriver?.executeAll(it.restore()) } }
    }
    val assets = remember(services) { services?.assetProvider ?: DesktopAssetProvider() }
    CookingStation(
        crafting = craftingService,
        inventory = inventoryService,
        source = source,
        onBack = onBack,
        onPlayAudio = onPlayAudio,
        onCookAndEat = onCookAndEat,
        highContrast = highContrastMode,
        largeTouchTargets = largeTouchTargets,
        desktop = true,
        characterName = { characterName(it).replaceFirstChar(Char::uppercase) },
        itemArt = { id, artModifier ->
            val item = inventoryService.itemDetail(id)
            if (services != null) DesktopMenuItemArt(services, item, artModifier, item?.type)
            else Image(
                rememberDesktopAssetPainter(item?.resolvedIconAssetPath() ?: itemIconAssetPath(id), assets, Color.Transparent),
                contentDescription = null,
                modifier = artModifier
            )
        },
        modifier = modifier,
        chefArt = { id, artModifier ->
            val path = remember(id, assets) {
                val happy = "images/characters/emotes/${id}_happy.png"
                if (hasDesktopAsset(happy, assets)) happy else "images/characters/${id}_portrait.png"
            }
            Image(rememberDesktopAssetPainter(path, assets, Color.Transparent), contentDescription = null,
                modifier = artModifier, contentScale = ContentScale.Crop)
        }
    )
}
