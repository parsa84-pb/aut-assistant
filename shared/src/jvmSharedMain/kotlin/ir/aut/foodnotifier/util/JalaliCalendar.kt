package ir.aut.foodnotifier.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {

    fun formatSlashAscii(): String =
        String.format(Locale.US, "%04d/%02d/%02d", year, month, day)

    fun formatSlashPersian(): String =
        JalaliCalendar.toPersianDigits(formatSlashAscii())

    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)
}

/**
 * Pure Kotlin Gregorian <-> Jalali (Persian) calendar conversion and formatting utilities.
 * Based on the jalaali-js / Borkowski algorithm accurate for years 1..3177.
 */
object JalaliCalendar {

    private val PERSIAN_MONTHS = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val BREAKS = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
        1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    fun toJalali(date: LocalDate): JalaliDate {
        val jdn = g2d(date.year, date.monthValue, date.dayOfMonth)
        return d2j(jdn)
    }

    fun toGregorian(year: Int, month: Int, day: Int): LocalDate {
        val jdn = j2d(year, month, day)
        return d2g(jdn)
    }

    fun toGregorian(jalali: JalaliDate): LocalDate =
        toGregorian(jalali.year, jalali.month, jalali.day)

    fun parseSlash(text: String): JalaliDate? {
        val ascii = toAsciiDigits(text).trim()
        val parts = ascii.split("/")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        if (y !in 1..3177 || m !in 1..12) return null
        if (d !in 1..monthLength(y, m)) return null
        return JalaliDate(y, m, d)
    }

    fun shiftMonth(year: Int, month: Int, delta: Int): Pair<Int, Int> {
        val total = year * 12 + (month - 1) + delta
        val nextYear = total.floorDiv(12)
        val nextMonth = total.mod(12) + 1
        return nextYear to nextMonth
    }

    fun normalizeOptionalTime(raw: String): String? {
        val trimmed = toAsciiDigits(raw).trim()
        if (trimmed.isEmpty()) return ""
        val parts = trimmed.split(":")
        if (parts.size != 2 || parts[1].length != 2) return null
        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    fun monthName(month: Int): String =
        PERSIAN_MONTHS.getOrElse(month - 1) { "" }

    fun monthLength(year: Int, month: Int): Int = when {
        month <= 6 -> 31
        month <= 11 -> 30
        isLeapYear(year) -> 30
        else -> 29
    }

    fun isLeapYear(jy: Int): Boolean = jalCal(jy).leap == 0

    fun dayOfWeekIndexSaturdayStart(dayOfWeek: DayOfWeek): Int = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> 0
        DayOfWeek.SUNDAY -> 1
        DayOfWeek.MONDAY -> 2
        DayOfWeek.TUESDAY -> 3
        DayOfWeek.WEDNESDAY -> 4
        DayOfWeek.THURSDAY -> 5
        DayOfWeek.FRIDAY -> 6
    }

    fun dayOfWeekNameFa(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"
        DayOfWeek.SUNDAY -> "یکشنبه"
        DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"
        DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنج‌شنبه"
        DayOfWeek.FRIDAY -> "جمعه"
    }

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(('۰'.code + (ch - '0')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '۰'..'۹' -> sb.append(('0'.code + (ch - '۰')).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatTomanFromRial(rial: Long): String {
        if (rial <= 0L) return "رایگان / نامشخص"
        val toman = rial / 10L
        val formatted = String.format(Locale.US, "%,d", toman)
        return "${toPersianDigits(formatted)} تومان"
    }

    fun formatRial(rial: Long): String {
        if (rial <= 0L) return "۰ ریال"
        val formatted = String.format(Locale.US, "%,d", rial)
        return "${toPersianDigits(formatted)} ریال"
    }

    /**
     * Parses a credit string like "1,200,000 ریال" or "-520,000 ریال" into signed Rial.
     */
    fun parseSignedRial(text: String): Long? {
        val ascii = toAsciiDigits(text)
            .replace(",", "")
            .replace("٬", "")
            .trim()
        if (ascii.isBlank()) return null
        val isNegative = ascii.contains("-")
        val digits = ascii.filter { it.isDigit() }
        val absVal = digits.toLongOrNull() ?: return null
        return if (isNegative) -absVal else absVal
    }

    fun dayOfWeekIndexFromJalali(jalaliDate: String): Int? {
        val parsed = parseSlash(jalaliDate) ?: return null
        val gregorian = toGregorian(parsed)
        return dayOfWeekIndexSaturdayStart(gregorian.dayOfWeek)
    }

    val SHORT_WEEKDAYS_FA = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")
    val FULL_WEEKDAYS_FA = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه")

    private data class JalCalResult(val leap: Int, val gy: Int, val march: Int)

    private fun jalCal(jy: Int): JalCalResult {
        val bl = BREAKS.size
        val gy = jy + 621
        var leapJ = -14
        var jp = BREAKS[0]
        var jump = 0

        for (i in 1 until bl) {
            val jm = BREAKS[i]
            jump = jm - jp
            if (jy < jm) break
            leapJ += (jump / 33) * 8 + (jump % 33) / 4
            jp = jm
        }

        var n = jy - jp
        leapJ += (n / 33) * 8 + ((n % 33) + 3) / 4
        if ((jump % 33) == 4 && (jump - n) == 4) {
            leapJ += 1
        }

        val leapG = (gy / 4) - (((gy / 100) + 1) * 3) / 4 - 150
        val march = 20 + leapJ - leapG

        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4

        return JalCalResult(leap, gy, march)
    }

    private fun j2d(jy: Int, jm: Int, jd: Int): Int {
        val r = jalCal(jy)
        return g2d(r.gy, 3, r.march) + (jm - 1) * 31 - (jm / 7) * (jm - 7) + jd - 1
    }

    private fun d2j(jdn: Int): JalaliDate {
        val g = d2g(jdn)
        var jy = g.year - 621
        val r = jalCal(jy)
        val jdn1f = g2d(g.year, 3, r.march)
        var k = jdn - jdn1f
        val jm: Int
        val jd: Int
        if (k >= 0) {
            if (k <= 185) {
                jm = 1 + k / 31
                jd = (k % 31) + 1
                return JalaliDate(jy, jm, jd)
            } else {
                k -= 186
            }
        } else {
            jy -= 1
            k += 179
            if (r.leap == 1) k += 1
        }
        jm = 7 + k / 30
        jd = (k % 30) + 1
        return JalaliDate(jy, jm, jd)
    }

    private fun g2d(gy: Int, gm: Int, gd: Int): Int {
        var d = ((gy + ((gm - 8) / 6) + 100100) * 1461) / 4 +
            (153 * ((gm + 9) % 12) + 2) / 5 +
            gd - 34840408
        d = d - (((gy + 100100 + ((gm - 8) / 6)) / 100) * 3) / 4 + 752
        return d
    }

    private fun d2g(jdn: Int): LocalDate {
        var j = 4 * jdn + 139361631
        j += (((4 * jdn + 183187720) / 146097) * 3) / 4 * 4 - 3908
        val i = ((j % 1461) / 4) * 5 + 308
        val gd = (i % 153) / 5 + 1
        val gm = ((i / 153) % 12) + 1
        val gy = j / 1461 - 100100 + (8 - gm) / 6
        return LocalDate.of(gy, gm, gd)
    }
}
