package com.example.starborn.desktop.ui.arcade

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.loadImageBitmap
import com.example.starborn.core.platform.DesktopAssetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun arcadeBackdrop(path: String): ImageBitmap? {
    val image by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching { DesktopAssetProvider().open(path)?.use(::loadImageBitmap) }.getOrNull()
        }
    }
    return image
}
