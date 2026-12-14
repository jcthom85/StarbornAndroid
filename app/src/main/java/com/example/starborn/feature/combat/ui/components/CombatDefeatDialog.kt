package com.example.starborn.feature.combat.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.starborn.domain.model.Player
import com.example.starborn.feature.combat.presentation.CombatDefeatPresentation
import com.example.starborn.feature.combat.ui.CombatNameFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun CombatDefeatDialog(
    presentation: CombatDefeatPresentation,
    party: List<Player>,
    highContrastMode: Boolean,
    reducedMotion: Boolean,
    onFinished: () -> Unit
) {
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
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF151014),
                    border = BorderStroke(1.dp, accent.copy(alpha = if (highContrastMode) 0.92f else 0.52f))
                ) {
                    Column(
                        Modifier.background(Brush.verticalGradient(listOf(Color(0xFF30191E), Color.Transparent)))
                            .verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Defeated",
                            modifier = Modifier.semantics { heading() },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = CombatNameFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Box(Modifier.fillMaxWidth().height(1.dp).background(accent.copy(alpha = 0.48f)))
                        OutcomePartyPortraits(party, victory = false, accentColor = accent)
                        Text(presentation.recovery, color = Color(0xFFF4E9EB), style = MaterialTheme.typography.bodyLarge)
                        presentation.tip?.let { tip ->
                            Text(tip, color = Color(0xFFE0C9CD), style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(
                            onClick = { leaving = true },
                            enabled = ready,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).focusRequester(continueFocus)
                                .onPreviewKeyEvent { event ->
                                    if (ready && event.key == Key.ButtonA) {
                                        if (event.type == KeyEventType.KeyUp) leaving = true
                                        true
                                    } else false
                                }
                                .testTag("combat-defeat-continue"),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color(0xFF251217))
                        ) {
                            Text(presentation.continueLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
