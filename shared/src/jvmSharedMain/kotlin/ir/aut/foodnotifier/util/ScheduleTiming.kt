package ir.aut.foodnotifier.util

import ir.aut.foodnotifier.data.model.AutoCheckWindow
import java.time.DayOfWeek
import java.time.ZonedDateTime

object ScheduleTiming {

    const val MIN_INTERVAL_MINUTES = AutoCheckWindow.MIN_CHECK_INTERVAL_MINUTES

    fun dayOfWeekFromJalaliIndex(dayIndex: Int): DayOfWeek = when (dayIndex) {
        0 -> DayOfWeek.SATURDAY
        1 -> DayOfWeek.SUNDAY
        2 -> DayOfWeek.MONDAY
        3 -> DayOfWeek.TUESDAY
        4 -> DayOfWeek.WEDNESDAY
        5 -> DayOfWeek.THURSDAY
        6 -> DayOfWeek.FRIDAY
        else -> DayOfWeek.WEDNESDAY
    }

    fun jalaliDayNameFromIndex(dayIndex: Int): String = when (dayIndex) {
        0 -> "شنبه"
        1 -> "یکشنبه"
        2 -> "دوشنبه"
        3 -> "سه‌شنبه"
        4 -> "چهارشنبه"
        5 -> "پنجشنبه"
        6 -> "جمعه"
        else -> "چهارشنبه"
    }

    fun computeNextDailyTriggerMillis(
        now: ZonedDateTime,
        hour: Int,
        minute: Int
    ): Long {
        var target = now
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    /**
     * Computes next polling trigger within user-defined weekday/time windows.
     * Enforces minimum [MIN_INTERVAL_MINUTES] (15 minutes).
     */
    fun computeNextPollingTriggerMillis(
        now: ZonedDateTime,
        isCurrentCycleCompleted: Boolean,
        windows: List<AutoCheckWindow> = AutoCheckWindow.defaultWindows(),
        intervalMinutes: Int = 30
    ): Long {
        val safeInterval = intervalMinutes.coerceIn(MIN_INTERVAL_MINUTES, 120).toLong()
        val enabledWindows = windows.filter { it.enabled }.ifEmpty {
            AutoCheckWindow.defaultWindows()
        }

        val skipThreshold = if (isCurrentCycleCompleted) {
            now.plusDays(4).withHour(0).withMinute(0).withSecond(0).withNano(0)
        } else {
            now
        }

        val candidates = mutableListOf<ZonedDateTime>()
        for (offset in 0L..14L) {
            val date = now.toLocalDate().plusDays(offset)
            val matching = enabledWindows.filter { dayOfWeekFromJalaliIndex(it.dayIndex) == date.dayOfWeek }
            for (win in matching) {
                val startH = win.startHour.coerceIn(0, 23)
                val startM = win.startMinute.coerceIn(0, 59)
                val endH = win.endHour.coerceIn(0, 23)
                val endM = win.endMinute.coerceIn(0, 59)

                val winStart = date.atTime(startH, startM).atZone(now.zone)
                var winEnd = date.atTime(endH, endM).atZone(now.zone)
                if (!winEnd.isAfter(winStart)) {
                    winEnd = winStart.plusMinutes(safeInterval)
                }

                if (isCurrentCycleCompleted) {
                    if (!winStart.isBefore(skipThreshold)) {
                        candidates.add(winStart)
                    }
                    continue
                }

                when {
                    now.isBefore(winStart) -> candidates.add(winStart)
                    !now.isAfter(winEnd) -> {
                        val nextSlot = now.plusMinutes(safeInterval).withSecond(0).withNano(0)
                        if (!nextSlot.isAfter(winEnd)) {
                            candidates.add(nextSlot)
                        }
                    }
                }
            }
        }

        val earliest = candidates.minOrNull()
            ?: now.plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0)
        return earliest.toInstant().toEpochMilli()
    }

    fun computeNextWednesdayTriggerMillis(
        now: ZonedDateTime,
        isCurrentCycleCompleted: Boolean,
        intervalMinutes: Int = 30
    ): Long = computeNextPollingTriggerMillis(
        now = now,
        isCurrentCycleCompleted = isCurrentCycleCompleted,
        windows = AutoCheckWindow.defaultWindows(),
        intervalMinutes = intervalMinutes
    )
}
