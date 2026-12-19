package com.example.starborn.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.starborn.ui.theme.OxaniumFont

object StarbornDialogTokens {
    val Cream = Color(0xFFFDF3D7)
    val Gold = Color(0xFFEBB95C)
    val Sky = Color(0xFF7BD3FF)
    val Muted = Color(0xFFA9BDD4)
    val BodyText = Color(0xFFDCE7F3)
    val Coral = Color(0xFFF19A92)
    val Emerald = Color(0xFF34D399)
    val Amber = Color(0xFFFBBF24)
    val Violet = Color(0xFFC084FC)
    val Ember = Color(0xFFFF922B)
    val MidnightTop = Color(0xFF0D1829)
    val MidnightBottom = Color(0xFF070E18)
    val SubtleSurface = Color(0xFF101D30)
}

data class StarbornDialogTone(
    val accent: Color,
    val hairlineStops: List<Color>,
    val glassTop: Color,
    val glassBottom: Color,
    val borderAlpha: Float,
    val ctaTop: Color,
    val ctaBottom: Color,
    val ctaText: Color
) {
    fun withRoomAccent(color: Color): StarbornDialogTone {
        if (color == Color.Unspecified) return this
        val roomAccent = color.copy(alpha = 1f)
        return copy(
            accent = roomAccent,
            hairlineStops = listOf(Color.Transparent, roomAccent, Color.Transparent),
            glassTop = lerp(Color(0xFF10141D), roomAccent, 0.13f).copy(alpha = glassTop.alpha),
            glassBottom = lerp(Color(0xFF070A10), roomAccent, 0.045f).copy(alpha = glassBottom.alpha),
            ctaTop = lerp(roomAccent, Color.White, 0.18f),
            ctaBottom = roomAccent
        )
    }

    companion object {
        val SKY = StarbornDialogTone(
            accent = StarbornDialogTokens.Sky,
            hairlineStops = listOf(Color.Transparent, Color(0xFF7BD3FF), Color(0xFFEBB95C), Color.Transparent),
            glassTop = Color(0xF50D1829),
            glassBottom = Color(0xFA070E18),
            borderAlpha = 0.34f,
            ctaTop = Color(0xFF8DE0FF),
            ctaBottom = Color(0xFF55BCE8),
            ctaText = Color(0xFF04111B)
        )
        val GOLD = StarbornDialogTone(
            accent = StarbornDialogTokens.Gold,
            hairlineStops = listOf(Color.Transparent, Color(0xFFEBB95C), Color.Transparent),
            glassTop = Color(0xF50D1829),
            glassBottom = Color(0xFA070E18),
            borderAlpha = 0.38f,
            ctaTop = Color(0xFFF3CB78),
            ctaBottom = Color(0xFFDDA543),
            ctaText = Color(0xFF161005)
        )
        val CORAL = StarbornDialogTone(
            accent = StarbornDialogTokens.Coral,
            hairlineStops = listOf(Color.Transparent, Color(0xFFF19A92), Color.Transparent),
            glassTop = Color(0xF51D1117),
            glassBottom = Color(0xFA0E090D),
            borderAlpha = 0.40f,
            ctaTop = Color(0xFFF5A69E),
            ctaBottom = Color(0xFFE07167),
            ctaText = Color(0xFF1B0807)
        )
        val VIOLET = StarbornDialogTone(
            accent = StarbornDialogTokens.Violet,
            hairlineStops = listOf(Color.Transparent, Color(0xFFC084FC), Color.Transparent),
            glassTop = Color(0xF511162B),
            glassBottom = Color(0xFA080B16),
            borderAlpha = 0.38f,
            ctaTop = Color(0xFFD4A5FF),
            ctaBottom = Color(0xFFA855F7),
            ctaText = Color(0xFF12061E)
        )
        val EMBER = StarbornDialogTone(
            accent = StarbornDialogTokens.Ember,
            hairlineStops = listOf(Color.Transparent, Color(0xFFFF922B), Color.Transparent),
            glassTop = Color(0xF51E150F),
            glassBottom = Color(0xFA0D0A08),
            borderAlpha = 0.38f,
            ctaTop = Color(0xFFFFA94D),
            ctaBottom = Color(0xFFE87822),
            ctaText = Color(0xFF1B0D03)
        )
    }
}

@Composable
fun StarbornDialogHairline(
    tone: StarbornDialogTone,
    modifier: Modifier = Modifier,
    height: Dp = 2.5.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(Brush.horizontalGradient(tone.hairlineStops))
    )
}

@Composable
fun StarbornDialogBadge(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f))
    ) {
        Text(
            text = label.uppercase(),
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StarbornDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    tone: StarbornDialogTone = StarbornDialogTone.SKY,
    maxWidth: Dp = 420.dp,
    scrollableBody: Boolean = true,
    properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
    headerBadge: (@Composable () -> Unit)? = null,
    bodyText: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        StarbornDialogCard(
            title = title,
            kicker = kicker,
            tone = tone,
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = maxWidth),
            scrollableBody = scrollableBody,
            headerBadge = headerBadge,
            bodyText = bodyText,
            content = content,
            actions = actions
        )
    }
}

@Composable
fun StarbornDialogCard(
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    tone: StarbornDialogTone = StarbornDialogTone.SKY,
    scrollableBody: Boolean = true,
    headerBadge: (@Composable () -> Unit)? = null,
    bodyText: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
    actions: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(tone.glassTop, tone.glassBottom)))
            .border(1.dp, tone.accent.copy(alpha = tone.borderAlpha), shape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            StarbornDialogHairline(tone = tone)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (headerBadge != null) {
                        headerBadge()
                    } else if (!kicker.isNullOrBlank()) {
                        Text(
                            text = kicker.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = OxaniumFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                letterSpacing = 1.4.sp
                            ),
                            color = tone.accent
                        )
                    }
                    Text(
                        text = title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OxaniumFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp
                        ),
                        color = StarbornDialogTokens.Cream
                    )
                }

                val hasBody = !bodyText.isNullOrBlank() || content != null
                if (hasBody) {
                    val bodyModifier = if (scrollableBody) {
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState())
                    } else {
                        Modifier.fillMaxWidth()
                    }
                    Column(
                        modifier = bodyModifier,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!bodyText.isNullOrBlank()) {
                            Text(
                                text = bodyText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 17.5.sp,
                                    lineHeight = 25.sp
                                ),
                                color = StarbornDialogTokens.BodyText
                            )
                        }
                        if (content != null) {
                            content()
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
                actions()
            }
        }
    }
}

@Composable
fun StarbornDialogPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: StarbornDialogTone = StarbornDialogTone.SKY,
    enabled: Boolean = true,
    maxLines: Int = 1,
    fillWidth: Boolean = true
) {
    val shape = RoundedCornerShape(13.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = shape,
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) Color.White.copy(alpha = 0.22f) else tone.accent.copy(alpha = 0.16f)
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = tone.ctaText,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = StarbornDialogTokens.Muted.copy(alpha = 0.55f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier.widthIn(min = 132.dp))
                .heightIn(min = 48.dp)
                .background(
                    if (enabled) {
                        Brush.verticalGradient(listOf(tone.ctaTop, tone.ctaBottom))
                    } else {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1C293B).copy(alpha = 0.65f),
                                Color(0xFF131D2B).copy(alpha = 0.65f)
                            )
                        )
                    }
                )
                .padding(horizontal = 20.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = OxaniumFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 0.4.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StarbornDialogGhostButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = StarbornDialogTokens.Muted,
    maxLines: Int = 1
) {
    val shape = RoundedCornerShape(13.dp)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = shape,
        border = BorderStroke(
            width = 1.dp,
            color = accentColor.copy(alpha = if (enabled) 0.30f else 0.14f)
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.White.copy(alpha = if (enabled) 0.045f else 0.02f),
            contentColor = if (accentColor == StarbornDialogTokens.Muted) {
                Color(0xFFC7D7E8)
            } else {
                accentColor
            },
            disabledContainerColor = Color.White.copy(alpha = 0.02f),
            disabledContentColor = StarbornDialogTokens.Muted.copy(alpha = 0.42f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = OxaniumFont,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                letterSpacing = 0.3.sp
            ),
            textAlign = TextAlign.Center,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StarbornDialogActionRow(
    primaryLabel: String,
    onPrimary: () -> Unit,
    modifier: Modifier = Modifier,
    tone: StarbornDialogTone = StarbornDialogTone.SKY,
    primaryEnabled: Boolean = true,
    primaryModifier: Modifier = Modifier,
    dismissLabel: String? = null,
    onDismiss: (() -> Unit)? = null,
    dismissModifier: Modifier = Modifier,
    primaryWeight: Float = 1f,
    primaryMaxLines: Int = 1
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!dismissLabel.isNullOrBlank() && onDismiss != null) {
            StarbornDialogGhostButton(
                label = dismissLabel,
                onClick = onDismiss,
                modifier = dismissModifier.weight(1f)
            )
        }
        StarbornDialogPrimaryButton(
            label = primaryLabel,
            onClick = onPrimary,
            tone = tone,
            enabled = primaryEnabled,
            modifier = primaryModifier.weight(primaryWeight),
            maxLines = primaryMaxLines
        )
    }
}
