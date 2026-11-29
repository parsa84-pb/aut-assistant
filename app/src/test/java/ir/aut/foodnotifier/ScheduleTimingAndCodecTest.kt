package ir.aut.foodnotifier

import ir.aut.foodnotifier.data.local.ConfigCodec
import ir.aut.foodnotifier.data.model.AppThemePalette
import ir.aut.foodnotifier.data.model.AutoCheckWindow
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import ir.aut.foodnotifier.util.ScheduleTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleTimingAndCodecTest {

    @Test
    fun pollingScheduler_clampsIntervalTo15MinutesAndSupportsCustomWindows() {
        val tehran = ZoneId.of("Asia/Tehran")
        // Tuesday 2026-12-01 at 10:05 AM
        val tuesdayMorning = ZonedDateTime.of(2026, 12, 1, 10, 5, 0, 0, tehran)
        val windows = listOf(
            AutoCheckWindow(id = "tue", dayIndex = 3, startHour = 10, startMinute = 0, endHour = 12, endMinute = 0),
            AutoCheckWindow(id = "wed", dayIndex = 4, startHour = 11, startMinute = 0, endHour = 17, endMinute = 0)
        )

        // Trying intervalMinutes=5 must be clamped to >= 15 min
        val nextMs = ScheduleTiming.computeNextPollingTriggerMillis(
            now = tuesdayMorning,
            isCurrentCycleCompleted = false,
            windows = windows,
            intervalMinutes = 5
        )
        val nextTime = Instant.ofEpochMilli(nextMs).atZone(tehran)
        assertEquals(10, nextTime.hour)
        assertEquals(20, nextTime.minute)

        // When outside Tuesday window (Tuesday 12:30 PM), must jump to Wednesday 11:00 AM
        val tuesdayAfternoon = ZonedDateTime.of(2026, 12, 1, 12, 30, 0, 0, tehran)
        val nextWedMs = ScheduleTiming.computeNextPollingTriggerMillis(
            now = tuesdayAfternoon,
            isCurrentCycleCompleted = false,
            windows = windows,
            intervalMinutes = 15
        )
        val nextWed = Instant.ofEpochMilli(nextWedMs).atZone(tehran)
        assertEquals(2, nextWed.dayOfMonth)
        assertEquals(11, nextWed.hour)
        assertEquals(0, nextWed.minute)
    }

    @Test
    fun configCodec_roundTripsBreakfastAndWindows() {
        val breakfast = BreakfastAutoReserveConfig(
            mode = AutoReserveMode.FULL_AUTO,
            allowedDayIndices = setOf(0, 2, 4),
            cafeteriaPriorityKeys = listOf("28_35"),
            itemKeywordPriority = listOf("صبحانه"),
            blockedKeywords = listOf("گرون"),
            maxPriceToman = 75_000L,
            minRemainingCreditToman = 10_000L
        )
        val decodedB = ConfigCodec.decodeBreakfastConfig(ConfigCodec.encodeBreakfastConfig(breakfast))
        assertEquals(breakfast, decodedB)

        val windows = listOf(
            AutoCheckWindow(id = "w1", dayIndex = 3, startHour = 10, startMinute = 0, endHour = 12, endMinute = 0, enabled = true),
            AutoCheckWindow(id = "w2", dayIndex = 4, startHour = 11, startMinute = 15, endHour = 17, endMinute = 30, enabled = false)
        )
        val decodedW = ConfigCodec.decodeAutoCheckWindows(ConfigCodec.encodeAutoCheckWindows(windows))
        assertEquals(windows, decodedW)

        assertTrue(AppThemePalette.entries.size >= 12)
    }
}
