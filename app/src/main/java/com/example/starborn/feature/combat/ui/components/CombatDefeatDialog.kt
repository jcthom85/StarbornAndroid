package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.starborn.data.local.Theme
import com.example.starborn.domain.model.Player
import com.example.starborn.feature.combat.presentation.CombatDefeatPresentation
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun CombatDefeatDialog(
    presentation: CombatDefeatPresentation,
    party: List<Player>,
    highContrastMode: Boolean,
    reducedMotion: Boolean,
    theme: Theme? = null,
    onFinished: () -> Unit
) {
    val palette = CombatOutcomePalette(theme, highContrastMode)
    val scrim = remember { Animatable(0f) }
    val card = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }
    val finish by rememberUpdatedState(onFinished)
    val ready = card.value == 1f && !leaving
    val continueFocus = remember { FocusRequester() }
    val accent = if (highContrastMode) Color(0xFFFFB8B1) else Color(0xFFF19A92)

    LaunchedEffect(leaving) {
        if (leaving) {
            if (!reducedMotion) {
                launch { card.animateTo(0f, tween(200)) }
                scrim.animateTo(1f, tween(440))
            }
            finish()
        } else if (reducedMotion) {
            scrim.snapTo(0.80f)
            card.snapTo(1f)
        } else {
            launch { scrim.animateTo(0.80f, tween(570)) }
            delay(150)
            card.animateTo(1f, tween(420))
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setDimAmount(0f)
            window?.setWindowAnimations(0)
        }
        LaunchedEffect(ready) { if (ready) continueFocus.requestFocus() }

        Box(Modifier.fillMaxSize().testTag("combat-defeat"), contentAlignment = Alignment.Center) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = scrim.value }.background(Color.Black))
            Box(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center) {
                Surface(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth()
                        .graphicsLayer { alpha = card.value }
                        .semantics { paneTitle = "Defeated" },
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        Modifier.background(Brush.verticalGradient(palette.background))
                    ) {
                        Box(
                            Modifier.fillMaxWidth().height(3.dp).background(
                                Brush.horizontalGradient(listOf(Color.Transparent, palette.accent, accent, Color.Transparent))
                            )
                        )
                        Column(
                            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            CombatOutcomeHeading("CREW OVERWHELMED", "Defeated", accent)
                            OutcomePartyPortraits(party, victory = false, accentColor = accent)
                            Text(
                                presentation.recovery, Modifier.fillMaxWidth(),
                                color = Color(0xFFF4E9EB), style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                            presentation.tip?.let { TacticalNote(it, accent) }
                            CombatOutcomeButton(
                                label = presentation.continueLabel,
                                gradient = listOf(Color(0xFFF3A69E), Color(0xFFD8746B)),
                                textColor = Color(0xFF210E12),
                                borderColor = Color(0xFFFFD6D2).copy(alpha = 0.45f),
                                onClick = { leaving = true },
                                enabled = ready,
                                modifier = Modifier.focusRequester(continueFocus)
                                    .onPreviewKeyEvent { event ->
                                        if (ready && event.key == Key.ButtonA) {
                                            if (event.type == KeyEventType.KeyUp) leaving = true
                                            true
                                        } else false
                                    }
                                    .testTag("combat-defeat-continue")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TacticalNote(tip: String, accent: Color) {
    val shape = RoundedCornerShape(13.dp)
    Box(
        Modifier.fillMaxWidth().clip(shape).background(accent.copy(alpha = 0.09f))
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
    ) {
        Box(Modifier.matchParentSize().drawLeftAccent(accent, 3.5.dp))
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                "TACTICAL NOTE", color = accent, fontSize = 10.sp,
                letterSpacing = 0.8.sp, fontWeight = FontWeight.Bold
            )
            Text(tip, color = Color(0xFFE8D2D5), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
