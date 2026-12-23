package com.example.starborn.feature.exploration.ui.hud

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.starborn.feature.exploration.viewmodel.MinimapUiState
import com.example.starborn.ui.map.AreaMapCanvas
import com.example.starborn.ui.map.MapPalette

fun MinimapUiState?.hasMeaningfulRoute(obscured: Boolean = false): Boolean {
    if (obscured) return true
    val visible = this?.cells.orEmpty().filter { it.discovered || it.visited || it.isPreview || it.isCurrent }
    return visible.size > 1 || visible.any { it.nodeExits.isNotEmpty() || it.hubExit != null }
}

@Composable
fun MinimapWidget(
    minimap: MinimapUiState?,
    onLegend: () -> Unit,
    modifier: Modifier = Modifier,
    obscured: Boolean = false,
    accentColor: Color = MapPalette.visited
) {
    val showFullCanvas = minimap.hasMeaningfulRoute(obscured)
    if (!showFullCanvas) {
        Surface(
            modifier = modifier
                .heightIn(min = 36.dp)
                .semantics(mergeDescendants = true) { contentDescription = "Open area map" }
                .clip(RoundedCornerShape(999.dp))
                .clickable(enabled = !obscured, onClickLabel = "Open area map", onClick = onLegend),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.52f)),
            color = Color(0xDC060C14),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = null,
                    tint = accentColor.copy(alpha = 0.92f),
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Map",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp
                    ),
                    color = Color(0xFFF2F7FA)
                )
            }
        }
        return
    }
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
