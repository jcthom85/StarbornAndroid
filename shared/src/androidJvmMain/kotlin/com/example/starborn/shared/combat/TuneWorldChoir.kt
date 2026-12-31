package com.example.starborn.shared.combat

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val TUNE_WORLD_ID = "source_art_tune_world"

// Recall the solved Choir phrase, including Nova in the third beat, even in a solo party.
private val voices = listOf(
    "Orion" to Color(0xFF67E8F9),
    "Gh0st" to Color(0xFFA78BFA),
    "Nova" to Color(0xFFE879F9),
    "Zeke" to Color(0xFF60A5FA)
)
val tuneWorldPortraits = voices.map { (name, _) -> "images/characters/${name.lowercase()}_combat.png" }

private val voicePanel = GenericShape { size, _ ->
    val slant = size.width * .15f
    moveTo(slant, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - slant, size.height)
    lineTo(0f, size.height)
    close()
}

@Composable
fun TuneWorldChoir(
    skillName: String,
    modifier: Modifier = Modifier,
    font: FontFamily = FontFamily.Default,
    portrait: @Composable (String) -> Painter?
) {
    Row(modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.fillMaxWidth(.47f).height(68.dp).semantics {
            contentDescription = "Orion, Gh0st, Nova and Zeke in harmony"
        }) {
            voices.forEachIndexed { index, (_, color) ->
                Box(Modifier.weight(1f).fillMaxHeight().clip(voicePanel)
                    .background(Brush.verticalGradient(listOf(color.copy(alpha = .65f), Color(0xFF17152C))))) {
                    portrait(tuneWorldPortraits[index])?.let {
                        Image(it, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = 1.36f
                                scaleY = 1.36f
                                transformOrigin = TransformOrigin(.5f, .18f)
                            })
                    }
                    Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(color))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        BoxWithConstraints {
            val compact = maxWidth < 176.dp
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(if (compact) "MAX" else "OVERCHARGE MAX", fontFamily = font, fontWeight = FontWeight.Black,
                    fontSize = 9.sp, lineHeight = 11.sp, maxLines = 1, color = Color(0xFF140C04),
                    modifier = Modifier.background(Color(0xFFFFD67B), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 1.dp))
                Text(skillName.uppercase(), fontFamily = font, fontWeight = FontWeight.Black,
                    fontSize = if (compact) 12.sp else 18.sp, lineHeight = 20.sp, letterSpacing = 0.sp,
                    maxLines = 1, color = Color.White)
                Text("FOUR VOICES", fontFamily = font, fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 9.sp else 10.sp, lineHeight = 12.sp, letterSpacing = 1.sp, maxLines = 1,
                    color = Color(0xFFA6EEFF))
            }
        }
    }
}
