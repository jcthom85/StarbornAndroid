package com.example.starborn.feature.exploration.ui.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.viewmodel.MinimapUiState
import com.example.starborn.ui.map.AreaMapCanvas
import com.example.starborn.ui.map.MapPalette

@Composable
fun MinimapWidget(
    minimap: MinimapUiState?,
    onLegend: () -> Unit,
    modifier: Modifier = Modifier,
    obscured: Boolean = false,
    accentColor: Color = MapPalette.visited
) {
    Surface(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !obscured, onClickLabel = "Open area map", onClick = onLegend),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            1.dp,
            if (obscured) Color.White.copy(alpha = 0.20f) else accentColor.copy(alpha = 0.48f)
        ),
        color = Color(0xD8070D15),
        shadowElevation = 6.dp
    ) {
        Box(Modifier.fillMaxSize()) {
            AreaMapCanvas(
                minimap?.cells.orEmpty(),
                Modifier.fillMaxSize(),
                minimap = true,
                obscured = obscured
            )
            if (!obscured) {
                Text(
                    text = "⤢",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = accentColor.copy(alpha = 0.80f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 4.dp, bottom = 1.dp)
                        .clearAndSetSemantics { }
                )
            }
        }
    }
}
