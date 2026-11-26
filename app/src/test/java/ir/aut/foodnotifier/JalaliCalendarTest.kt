package ir.aut.foodnotifier

import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.JalaliDate
import ir.aut.foodnotifier.worker.Schedulers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class JalaliCalendarTest {

    @Test
    fun `converts known gregorian dates to jalali accurately`() {
        assertEquals(JalaliDate(1405, 9, 5), JalaliCalendar.toJalali(LocalDate.of(2026, 11, 26)))
        assertEquals(JalaliDate(1405, 9, 7), JalaliCalendar.toJalali(LocalDate.of(2026, 11, 28)))
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.toJalali(LocalDate.of(2025, 3, 21)))
    }

    @Test
    fun `round trips jalali to gregorian across leap and normal years`() {
        var date = LocalDate.of(2024, 3, 20)
        repeat(800) {
            val j = JalaliCalendar.toJalali(date)
            val back = JalaliCalendar.toGregorian(j)
            assertEquals("Mismatch for $date -> $j", date, back)
            date = date.plusDays(1)
        }
    }

    @Test
    fun `wednesday scheduler runs at 10am, then every 30 min until completed`() {
        val zone = ZoneId.of("Asia/Tehran")
        // 2026-11-25 is Wednesday
        val wedBeforeTen = ZonedDateTime.of(2026, 11, 25, 9, 15, 0, 0, zone)
        val trigger1 = Instant.ofEpochMilli(
            Schedulers.computeNextWednesdayTriggerMillis(wedBeforeTen, isCurrentCycleCompleted = false)
        ).atZone(zone)
        assertEquals(ZonedDateTime.of(2026, 11, 25, 10, 0, 0, 0, zone), trigger1)

        val wedAtTenFifteen = ZonedDateTime.of(2026, 11, 25, 10, 15, 0, 0, zone)
        val trigger2 = Instant.ofEpochMilli(
            Schedulers.computeNextWednesdayTriggerMillis(wedAtTenFifteen, isCurrentCycleCompleted = false)
        ).atZone(zone)
        assertEquals(ZonedDateTime.of(2026, 11, 25, 10, 45, 0, 0, zone), trigger2)

        val triggerCompleted = Instant.ofEpochMilli(
            Schedulers.computeNextWednesdayTriggerMillis(wedAtTenFifteen, isCurrentCycleCompleted = true)
        ).atZone(zone)
        assertEquals(ZonedDateTime.of(2026, 12, 2, 10, 0, 0, 0, zone), triggerCompleted)

        val thursday = ZonedDateTime.of(2026, 11, 26, 14, 0, 0, 0, zone)
        val triggerFromThursday = Instant.ofEpochMilli(
            Schedulers.computeNextWednesdayTriggerMillis(thursday, isCurrentCycleCompleted = false)
        ).atZone(zone)
        assertTrue(triggerFromThursday.toLocalDate() == LocalDate.of(2026, 12, 2))
        assertEquals(10, triggerFromThursday.hour)
        assertEquals(0, triggerFromThursday.minute)
    }
}
