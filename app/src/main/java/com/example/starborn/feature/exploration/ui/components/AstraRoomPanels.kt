package com.example.starborn.feature.exploration.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.starborn.feature.exploration.presentation.AstraArcadeStatusUi
import com.example.starborn.ui.arcade.AstraArcadeLoungeDialog
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull

@Composable
internal fun CargoRecordTabs(selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("records" to "Overview", "cargo" to "Supplies", "catch" to "Catch Log", "relics" to "Relics").forEach { (id, label) ->
            FilterChip(selected = selected == id, onClick = { onSelect(id) }, label = { Text(label) })
        }
    }
}

@Composable
internal fun AstraRecreationDialog(
    games: List<AstraArcadeStatusUi>,
    tokenBalance: Int,
    prizesAvailable: Boolean,
    disableFlashes: Boolean = false,
    onGame: (String) -> Unit,
    onPrizes: () -> Unit,
    onClose: () -> Unit
) {
    val backdrop = rememberCachedAssetPainterOrNull("images/rooms/astra/common_room_arcade_v1.webp")
    val dispenser = rememberCachedAssetPainterOrNull("images/npcs/arcade_prize_dispenser_portrait_v2.webp")
    AstraArcadeLoungeDialog(
        games = games,
        tokenBalance = tokenBalance,
        prizesAvailable = prizesAvailable,
        backdropPainter = backdrop,
        dispenserPainter = dispenser,
        disableFlashes = disableFlashes,
        launchInstalledOnCardTap = true,
        onLaunchCabinet = onGame,
        onOpenPrizes = onPrizes,
        onClose = onClose
    )
}
