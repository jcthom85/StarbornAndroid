package com.example.starborn.feature.crafting.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.starborn.domain.crafting.CraftingService
import com.example.starborn.domain.inventory.InventoryService
import com.example.starborn.domain.inventory.ItemUseController
import com.example.starborn.feature.exploration.ui.components.rememberItemIconPainter
import com.example.starborn.ui.cooking.CookingStation
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull

@Composable
fun CookingScreen(
    craftingService: CraftingService,
    inventoryService: InventoryService,
    source: String?,
    onBack: () -> Unit,
    onPlayAudio: (String) -> Unit = {},
    onCookAndEat: (suspend (String, String?, Int, Boolean) -> ItemUseController.Result)? = null,
    modifier: Modifier = Modifier,
    highContrastMode: Boolean = false,
    largeTouchTargets: Boolean = false
) {
    CookingStation(
        crafting = craftingService,
        inventory = inventoryService,
        source = source,
        onBack = onBack,
        onPlayAudio = onPlayAudio,
        onCookAndEat = onCookAndEat,
        highContrast = highContrastMode,
        largeTouchTargets = largeTouchTargets,
        desktop = false,
        characterName = { it.replaceFirstChar(Char::uppercase) },
        itemArt = { id, artModifier ->
            val item = inventoryService.itemDetail(id)
            Image(
                rememberItemIconPainter(id, fallbackType = item?.type ?: "food", explicitIconPath = item?.icon),
                contentDescription = null,
                modifier = artModifier
            )
        },
        modifier = modifier,
        chefArt = { id, artModifier ->
            val portrait = rememberCachedAssetPainterOrNull("images/characters/emotes/${id}_happy.png")
                ?: rememberCachedAssetPainterOrNull("images/characters/${id}_portrait.png")
            if (portrait != null) Image(portrait, contentDescription = null, modifier = artModifier)
        },
        handleBack = { enabled, back -> BackHandler(enabled = enabled, onBack = back) }
    )
}
