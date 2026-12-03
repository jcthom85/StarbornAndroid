package com.example.starborn.navigation

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenAwakePolicyTest {
    @Test
    fun onlyTheCurrentDestinationCanKeepTheScreenAwake() {
        val requests = ScreenAwakeRequests()
        val outgoing = destination()
        val current = destination()
        requests.report(outgoing, true)

        assertTrue(requests.shouldKeepAwake(outgoing))
        assertFalse(requests.shouldKeepAwake(null))
        assertFalse(requests.shouldKeepAwake(current))

        requests.report(current, true)
        requests.remove(outgoing)
        assertTrue(requests.shouldKeepAwake(current))
    }

    @Test
    fun pauseAndLeavingTheDestinationReleaseTheDisplay() {
        val requests = ScreenAwakeRequests()
        val arcade = destination()
        assertFalse(requests.shouldKeepAwake(arcade))
        requests.report(arcade, true)
        assertTrue(requests.shouldKeepAwake(arcade))
        requests.report(arcade, false)
        assertFalse(requests.shouldKeepAwake(arcade))
        requests.report(arcade, true)
        assertTrue(requests.shouldKeepAwake(arcade))
        requests.remove(arcade)
        assertFalse(requests.shouldKeepAwake(arcade))
    }

    private fun destination(): LifecycleOwner = object : LifecycleOwner {
        override val lifecycle: Lifecycle get() = error("Only destination identity is required")
    }
}
