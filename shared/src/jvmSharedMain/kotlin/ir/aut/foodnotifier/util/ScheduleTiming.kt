package ir.aut.foodnotifier.util

import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

object ScheduleTiming {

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
     * Computes next Wednesday polling trigger:
     * - On Wednesday before 10:00 -> today at 10:00 AM
     * - On Wednesday >= 10:00 and not all cafeterias published -> now + intervalMinutes
     * - Otherwise (all published or non-Wednesday) -> next Wednesday at 10:00 AM
     */
    fun computeNextWednesdayTriggerMillis(
        now: ZonedDateTime,
        isCurrentCycleCompleted: Boolean,
        intervalMinutes: Int = 30
    ): Long {
        val safeInterval = intervalMinutes.coerceIn(10, 60).toLong()
        val targetTime = if (!isCurrentCycleCompleted && now.dayOfWeek == DayOfWeek.WEDNESDAY) {
            val todayTenAm = now.withHour(10).withMinute(0).withSecond(0).withNano(0)
            if (now.isBefore(todayTenAm)) {
                todayTenAm
            } else {
                now.plusMinutes(safeInterval).withSecond(0).withNano(0)
            }
        } else {
            now.with(TemporalAdjusters.next(DayOfWeek.WEDNESDAY))
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0)
        }
        return targetTime.toInstant().toEpochMilli()
    }
}
