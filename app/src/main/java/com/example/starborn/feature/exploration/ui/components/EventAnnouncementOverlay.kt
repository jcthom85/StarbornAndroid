package com.example.starborn.feature.exploration.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.data.local.Theme
import com.example.starborn.feature.exploration.ui.menu.FieldMenuDesign
import com.example.starborn.feature.exploration.viewmodel.EventAnnouncementUi
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull
import com.example.starborn.ui.components.maestroTag
import com.example.starborn.ui.theme.themeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun EventAnnouncementOverlay(
    announcement: EventAnnouncementUi,
    theme: Theme?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHeroRecruit = !announcement.portraitPath.isNullOrBlank()
    val eventAccent = Color(announcement.accentColor)
    val accentColor = if (isHeroRecruit) eventAccent else themeColor(theme?.accent, eventAccent)
    val backgroundColor = FieldMenuDesign.panel.copy(alpha = 0.97f)
    val hasTitle = !announcement.title.isNullOrBlank()
    val hasEyebrow = !announcement.eyebrow.isNullOrBlank()
    val hasBadge = !announcement.badge.isNullOrBlank()

    val entranceScale = remember(announcement.id) { Animatable(0.90f) }
    val entranceAlpha = remember(announcement.id) { Animatable(0f) }
    val beamProgress = remember(announcement.id) { Animatable(0f) }

    LaunchedEffect(announcement.id) {
        launch {
            entranceAlpha.animateTo(1f, animationSpec = tween(180, easing = FastOutSlowInEasing))
        }
        launch {
            entranceScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(80L)
        beamProgress.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = (if (isHeroRecruit) 0.56f else 0.42f) * entranceAlpha.value))
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .graphicsLayer {
                    scaleX = entranceScale.value
                    scaleY = entranceScale.value
                    alpha = entranceAlpha.value
                }
                .maestroTag("event-advance")
                .semantics { contentDescription = "Event Announcement" }
                .clickable(onClick = onDismiss),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                1.25.dp,
                Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.65f),
                        accentColor.copy(alpha = 0.22f),
                        accentColor.copy(alpha = 0.48f)
                    )
                )
            ),
            color = backgroundColor,
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accentColor.copy(alpha = if (isHeroRecruit) 0.16f else 0.10f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.18f)
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (hasEyebrow) {
                    Text(
                        text = (if (isHeroRecruit) "✦ " else "") + announcement.eyebrow.orEmpty().uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = accentColor,
                        textAlign = TextAlign.Center
                    )
                }

                if (isHeroRecruit) {
                    HeroPortraitBay(
                        portraitPath = announcement.portraitPath,
                        speaker = announcement.title.orEmpty(),
                        accentColor = accentColor
                    )
                }

                if (hasTitle) {
                    Text(
                        text = announcement.title.orEmpty(),
                        style = (if (isHeroRecruit) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium).copy(
                            fontWeight = FontWeight.Bold,
                            shadow = Shadow(color = accentColor.copy(alpha = 0.35f), blurRadius = 14f)
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                if (hasBadge) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = accentColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = announcement.badge.orEmpty().uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            ),
                            color = accentColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                // Expanding tapered horizon divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = beamProgress.value.coerceIn(0f, 1f)
                        if (p > 0.01f) {
                            val cy = size.height * 0.5f
                            val halfSpan = (size.width * 0.5f) * p
                            val left = size.width * 0.5f - halfSpan
                            val right = size.width * 0.5f + halfSpan
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        accentColor.copy(alpha = 0.8f),
                                        Color.White.copy(alpha = 0.9f),
                                        accentColor.copy(alpha = 0.8f),
                                        Color.Transparent
                                    ),
                                    startX = left,
                                    endX = right
                                ),
                                start = Offset(left, cy),
                                end = Offset(right, cy),
                                strokeWidth = 1.5.dp.toPx()
                            )
                            val r = 3.2.dp.toPx() * p
                            val cx = size.width * 0.5f
                            val diamond = Path().apply {
                                moveTo(cx, cy - r)
                                lineTo(cx + r, cy)
                                lineTo(cx, cy + r)
                                lineTo(cx - r, cy)
                                close()
                            }
                            drawPath(diamond, color = Color.White.copy(alpha = 0.9f * p))
                        }
                    }
                }

                Text(
                    text = announcement.message,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                if (announcement.items.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        announcement.items.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White.copy(alpha = 0.92f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPortraitBay(
    portraitPath: String?,
    speaker: String,
    accentColor: Color
) {
    val painter = rememberCachedAssetPainterOrNull(portraitPath, async = true)
    Box(
        modifier = Modifier
            .size(116.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(FieldMenuDesign.deepCard),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.30f),
                        accentColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = center
            )
            // Precision HUD corner brackets
            val pad = 7.dp.toPx()
            val arm = 11.dp.toPx()
            val stroke = 1.6.dp.toPx()
            val c = accentColor.copy(alpha = 0.72f)
            drawLine(c, Offset(pad, pad), Offset(pad + arm, pad), stroke)
            drawLine(c, Offset(pad, pad), Offset(pad, pad + arm), stroke)
            drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad - arm, pad), stroke)
            drawLine(c, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), stroke)
            drawLine(c, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), stroke)
            drawLine(c, Offset(pad, size.height - pad), Offset(pad, size.height - pad - arm), stroke)
            drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad - arm, size.height - pad), stroke)
            drawLine(c, Offset(size.width - pad, size.height - pad), Offset(size.width - pad, size.height - pad - arm), stroke)
        }
        if (painter != null) {
            Image(
                painter = painter,
                contentDescription = speaker,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
        }
    }
}
