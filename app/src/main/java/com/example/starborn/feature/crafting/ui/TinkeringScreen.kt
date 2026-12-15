package com.example.starborn.feature.crafting.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.starborn.R
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.crafting.CraftingOutcome
import com.example.starborn.domain.fishing.FishingJournalEntry
import com.example.starborn.domain.prompt.UIPromptManager
import com.example.starborn.feature.common.ui.StationBackground
import com.example.starborn.feature.common.ui.StationHeader
import com.example.starborn.feature.crafting.CraftingViewModel
import com.example.starborn.feature.crafting.TinkeringFilter
import com.example.starborn.feature.exploration.ui.UIPromptOverlay
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuHighContrast
import com.example.starborn.feature.exploration.ui.menu.LocalFieldMenuLargeTargets
import com.example.starborn.feature.exploration.ui.menu.LocalModernFieldMenu
import com.example.starborn.feature.exploration.ui.tabs.TinkerTabContent
import com.example.starborn.ui.theme.themeColor

@Composable
fun TinkeringRoute(
    viewModel: CraftingViewModel,
    onBack: () -> Unit,
    onCrafted: (CraftingOutcome.Success) -> Unit,
    onClosed: () -> Unit,
    source: String?,
    initialFilter: TinkeringFilter? = null,
    promptManager: UIPromptManager,
    highContrastMode: Boolean,
    largeTouchTargets: Boolean,
    theme: Theme? = null,
    fishingJournal: List<FishingJournalEntry> = emptyList(),
    onPlayAudio: (String) -> Unit = {}
) {
    val promptState by promptManager.state.collectAsState()
    val latestOnClosed by rememberUpdatedState(onClosed)
    val accent = if (highContrastMode) FieldMenuDesign.cyan else themeColor(theme?.accent, FieldMenuDesign.cyan)
    val border = if (highContrastMode) FieldMenuDesign.border else themeColor(theme?.border, FieldMenuDesign.border)

    LaunchedEffect(viewModel, initialFilter) {
        viewModel.setInitialFilter(initialFilter)
    }
    DisposableEffect(viewModel) {
        onDispose { latestOnClosed() }
    }

    StationBackground(highContrastMode, backgroundRes = R.drawable.tinkeringtable_1) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 680.dp).fillMaxSize().navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StationHeader(
                title = tinkeringTitle(source),
                iconRes = R.drawable.tinkering_icon,
                onBack = onBack,
                highContrastMode = highContrastMode,
                largeTouchTargets = largeTouchTargets,
                actionContentDescription = "Close Tinkering"
            )
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .background(if (highContrastMode) Color.Black else FieldMenuDesign.shell.copy(alpha = 0.82f))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                CompositionLocalProvider(
                    LocalModernFieldMenu provides true,
                    LocalFieldMenuHighContrast provides highContrastMode,
                    LocalFieldMenuLargeTargets provides largeTouchTargets
                ) {
                    TinkerTabContent(
                        craftingViewModel = viewModel,
                        accentColor = accent,
                        borderColor = border,
                        onPlayAudio = onPlayAudio,
                        fishingJournal = fishingJournal,
                        onCrafted = onCrafted
                    )
                }
            }
        }

        UIPromptOverlay(
            prompt = promptState.current,
            onDismiss = { promptManager.dismissCurrent() },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
        )
    }
}

private fun tinkeringTitle(source: String?): String = when (source?.trim()?.lowercase()) {
    "jeds_bench", "jed_bench", "workshop_floor" -> "Jed's Bench"
    "astra_bench" -> "Astra Bench"
    else -> "Tinkering"
}
