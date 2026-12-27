package com.example.starborn.feature.arcade.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.example.starborn.ui.arcade.ArcadeKeyAction
import com.example.starborn.ui.arcade.ArcadeKeyEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext

@Composable
internal fun rememberAndroidArcadeBitmap(path: String): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(null, path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    return image
}

@Composable
internal fun rememberAndroidArcadeBackFlow(): Flow<ArcadeKeyEvent> {
    val flow = remember {
        MutableSharedFlow<ArcadeKeyEvent>(
            extraBufferCapacity = 8,
            onBufferOverflow = BufferOverflow.DROP_OLDEST
        )
    }
    BackHandler {
        flow.tryEmit(ArcadeKeyEvent(ArcadeKeyAction.BACK, true))
    }
    return flow
}
