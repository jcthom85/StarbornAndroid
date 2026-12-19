package com.example.starborn.feature.combat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.data.local.Theme
import com.example.starborn.feature.combat.ui.CombatNameFont
import com.example.starborn.ui.theme.themeColor
import com.example.starborn.ui.background.rememberCachedAssetPainterOrNull

internal val CombatCream = Color(0xFFFDF3D7)
internal val CombatGold = Color(0xFFEBB95C)
internal val CombatSky = Color(0xFF7BD3FF)
internal val CombatMuted = Color(0xFFA8B9CD)
internal val CombatMidnight = Color(0xFF070E18)
internal val CombatIndigo = listOf(Color(0xFF0D1829), CombatMidnight)

internal class CombatOutcomePalette(theme: Theme?, highContrast: Boolean) {
    val accent = themeColor(theme?.accent, CombatSky).copy(alpha = 1f)
    private val roomBackground = themeColor(theme?.bg, CombatMidnight).copy(alpha = 1f)
    private val roomBorder = themeColor(theme?.border, accent).copy(alpha = 1f)
    val background = listOf(
        lerp(roomBackground, accent, if (highContrast) 0.04f else 0.12f),
        lerp(roomBackground, Color.Black, 0.26f)
    )
    val card = lerp(roomBackground, accent, if (highContrast) 0.03f else 0.07f)
    val border = lerp(roomBorder, Color.White, if (highContrast) 0.35f else 0.12f)
        .copy(alpha = if (highContrast) 0.92f else 0.58f)
}

internal fun partyHpColor(currentHp: Int, maxHp: Int): Color {
    val fraction = currentHp.toFloat() / maxHp.coerceAtLeast(1)
    return when {
        fraction > 0.55f -> Color(0xFF34D399)
        fraction > 0.30f -> Color(0xFFFBBF24)
        else -> Color(0xFFFF6B6B)
    }
}

@Composable
internal fun CombatBust(portraitPath: String, signature: Color, modifier: Modifier) {
    val portrait = rememberCachedAssetPainterOrNull(portraitPath)
    Box(modifier.background(Brush.radialGradient(listOf(signature.copy(alpha = 0.28f), Color.Transparent)))) {
        if (portrait != null) {
            Image(portrait, contentDescription = null, modifier = Modifier.matchParentSize(), contentScale = ContentScale.Fit)
        }
    }
}

@Composable
internal fun CombatOutcomeHeading(eyebrow: String, title: String, accent: Color) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            eyebrow, color = accent, fontSize = 11.sp, letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
        )
        Text(
            title, modifier = Modifier.semantics { heading() }, color = CombatCream,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = CombatNameFont, fontWeight = FontWeight.Bold, fontSize = 25.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
internal fun CombatOutcomeButton(
    label: String,
    gradient: List<Color>,
    textColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    maxLines: Int = Int.MAX_VALUE
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = textColor,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = textColor.copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .background(Brush.verticalGradient(gradient.map { it.copy(alpha = if (enabled) 1f else 0.6f) }))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = CombatNameFont, fontWeight = FontWeight.Bold, fontSize = 15.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

internal fun Modifier.drawLeftAccent(color: Color, width: Dp): Modifier = drawBehind {
    drawRect(color, size = Size(width.toPx(), size.height))
}
