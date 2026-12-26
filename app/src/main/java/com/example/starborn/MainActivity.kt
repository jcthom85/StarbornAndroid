package com.example.starborn

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.example.starborn.navigation.NavigationHost
import com.example.starborn.feature.reminder.ReturnReminder
import com.example.starborn.ui.theme.StarbornTheme

class MainActivity : ComponentActivity() {

    internal var explorationMovementKeys: ((KeyEvent) -> Boolean)? = null

    // Activity.dispatchKeyEvent is public Android SDK API; androidx.core's base class shadows it with @RestrictTo.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return explorationMovementKeys?.invoke(event) == true || super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (BuildConfig.ENABLE_SCENARIO_MENU) ReturnReminder.get(this).handleTap(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            StarbornTheme {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                    NavigationHost(showCombatActionText = true)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (BuildConfig.ENABLE_SCENARIO_MENU) ReturnReminder.get(this).handleTap(intent)
    }

    override fun onStart() {
        super.onStart()
        if (BuildConfig.ENABLE_SCENARIO_MENU) ReturnReminder.get(this).apply {
            isForeground = true
            refresh()
        }
    }

    override fun onStop() {
        if (BuildConfig.ENABLE_SCENARIO_MENU) ReturnReminder.get(this).isForeground = false
        super.onStop()
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    StarbornTheme {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            NavigationHost(showCombatActionText = true)
        }
    }
}
