package com.example.starborn

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.example.starborn.ui.theme.StarbornTheme

/** Pass -e reviewFontScale 1.3 to exercise large text without changing the phone's settings. */
@Composable
internal fun ServiceReviewTheme(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val scale = remember { InstrumentationRegistry.getArguments().getString("reviewFontScale")?.toFloat() }
    val reviewDensity = if (scale == null) density else Density(density.density, scale)
    CompositionLocalProvider(LocalDensity provides reviewDensity) { StarbornTheme(content) }
}
