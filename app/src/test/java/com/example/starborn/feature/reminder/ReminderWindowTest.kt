package com.example.starborn.feature.reminder

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderWindowTest {
    @Test
    fun nextDayWindowUsesLocalClockAcrossDaylightSaving() {
        val zone = ZoneId.of("America/New_York")
        val requested = ZonedDateTime.of(2026, 3, 7, 21, 30, 0, 0, zone)
        val window = ReminderWindow.tomorrow(requested.toInstant(), zone)
        assertEquals(Instant.parse("2026-03-08T16:00:00Z").toEpochMilli(), window.startsAt)
        assertFalse(window.contains(window.startsAt - 1))
        assertTrue(window.contains(window.startsAt))
        assertTrue(window.contains(window.expiresAt - 1))
        assertFalse(window.contains(window.expiresAt))
    }

    @Test
    fun daytimePolicySuppressesLateDeliveryAfterATimeZoneChange() {
        val now = Instant.parse("2026-12-04T18:00:00Z")
        assertTrue(ReminderWindow.isDaytime(now.atZone(ZoneId.of("America/New_York"))))
        assertFalse(ReminderWindow.isDaytime(now.atZone(ZoneId.of("Asia/Tokyo"))))
    }
}
