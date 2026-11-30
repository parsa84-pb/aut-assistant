package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.JalaliDate
import java.text.Normalizer
import java.time.LocalDate
import java.time.Month

/**
 * Extracts assignment/quiz/project deadlines (Jalali dates + context) from course PDFs,
 * resource descriptions, and forum announcements in both logical and visual-ordered Persian/English text.
 */
object CourseDeadlineExtractor {

    private val PERSIAN_MONTHS = mapOf(
        "فروردین" to 1, "فروردين" to 1,
        "اردیبهشت" to 2, "ارديبهشت" to 2,
        "خرداد" to 3,
        "تیر" to 4, "تير" to 4,
        "مرداد" to 5,
        "شهریور" to 6, "شهريور" to 6,
        "مهر" to 7,
        "آبان" to 8, "ابان" to 8,
        "آذر" to 9, "اذر" to 9,
        "دی" to 10, "دي" to 10,
        "بهمن" to 11,
        "اسفند" to 12
    )

    private val ENGLISH_MONTHS = mapOf(
        "jan" to Month.JANUARY, "january" to Month.JANUARY,
        "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
        "mar" to Month.MARCH, "march" to Month.MARCH,
        "apr" to Month.APRIL, "april" to Month.APRIL,
        "may" to Month.MAY,
        "jun" to Month.JUNE, "june" to Month.JUNE,
        "jul" to Month.JULY, "july" to Month.JULY,
        "aug" to Month.AUGUST, "august" to Month.AUGUST,
        "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
        "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
        "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
        "dec" to Month.DECEMBER, "december" to Month.DECEMBER
    )

    private val DEADLINE_KEYWORDS = listOf(
        "موعد", "مهلت", "تحویل", "تحويل", "ددلاین", "ددلاين",
        "کوییز", "كوييز", "کویز", "كويز", "میانترم", "ميانتـرم", "میان‌ترم",
        "آزمون", "ازمون", "امتحان", "deadline", "due", "submit by", "submission", "quiz", "exam", "midterm"
    )

    private val PDF_SUBMISSION_KEYWORDS = listOf(
        "موعد", "مهلت", "تحویل", "تحويل", "ارسال", "ددلاین", "ددلاين",
        "کوییز", "كوييز", "کویز", "كويز", "تکلیف", "تكليف", "تمرین", "تمرين",
        "deadline", "due", "submit", "submission", "quiz", "assignment", "homework"
    )

    private val HOMEWORK_TITLE_KEYWORDS = listOf(
        "hw", "homework", "assignment", "quiz", "project", "lab", "report",
        "تمرین", "تمرين", "تکلیف", "تكليف", "پروژه", "گزارش", "کوییز", "کویز"
    )

    private val MONTH_NAMES_ALT = PERSIAN_MONTHS.keys.sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    private val PERSIAN_NAMED_DATE_REGEX = Regex(
        """(?<!\d)(\d{1,2})[\s،,:;\-]*($MONTH_NAMES_ALT)(?!\p{L})(?:[\s،,:;\-]*(14\d{2}))?"""
    )

    private val PERSIAN_NAMED_REVERSED_REGEX = Regex(
        """(?<!\p{L})($MONTH_NAMES_ALT)[\s،,:;\-]*(\d{1,2})(?!\d)(?:[\s،,:;\-]*(14\d{2}))?"""
    )

    private val NUMERIC_JALALI_FULL_REGEX = Regex(
        """(14\d{2})\s*[/\-]\s*(\d{1,2})\s*[/\-]\s*(\d{1,2})"""
    )

    private val NUMERIC_JALALI_SHORT_REGEX = Regex(
        """(?<!\d)(\d{1,2})\s*/\s*(\d{1,2})(?!\s*/\d)"""
    )

    private val GREGORIAN_NUMERIC_REGEX = Regex(
        """(20\d{2})\s*[/\-]\s*(\d{1,2})\s*[/\-]\s*(\d{1,2})"""
    )

    private val ENG_MONTHS_ALT = ENGLISH_MONTHS.keys.sortedByDescending { it.length }
        .joinToString("|") { Regex.escape(it) }

    private val ENG_NAMED_DATE_1 = Regex(
        """\b(\d{1,2})\s+($ENG_MONTHS_ALT)(?:\s*,?\s*(20\d{2}))?\b""",
        RegexOption.IGNORE_CASE
    )
    private val ENG_NAMED_DATE_2 = Regex(
        """\b($ENG_MONTHS_ALT)\s+(\d{1,2})(?:\s*,?\s*(20\d{2}))?\b""",
        RegexOption.IGNORE_CASE
    )

    private val TIME_REGEX = Regex(
        """(?:ساعت\s*)?(\d{1,2}:\d{2})(?:\s*(?:صبح|عصر|شب|am|pm))?|(?:انتهای\s*(?:کلاس|کالس)|(?:کلاس|کالس)\s*انتهای)(?:\s*درس)?""",
        RegexOption.IGNORE_CASE
    )

    fun extractDeadlines(
        rawText: String,
        courseId: Int,
        courseName: String,
        itemTitle: String,
        source: DeadlineSource,
        url: String,
        uniquePrefix: String,
        referenceJalali: JalaliDate = JalaliCalendar.toJalali(LocalDate.now())
    ): List<CourseDeadline> {
        if (rawText.isBlank()) return emptyList()
        if (source == DeadlineSource.FILE_PDF && !CoursesClient.shouldScanResource(itemTitle, url)) {
            return emptyList()
        }

        val normalizedTitle = normalizePersian(itemTitle)
        val titleLooksRelevant = HOMEWORK_TITLE_KEYWORDS.any {
            normalizedTitle.contains(it, ignoreCase = true)
        }

        val candidates = linkedMapOf<String, CourseDeadline>()
        val variants = buildTextVariants(rawText)

        for (text in variants) {
            extractFromNormalizedText(
                text = text,
                courseId = courseId,
                courseName = courseName,
                itemTitle = itemTitle,
                source = source,
                url = url,
                uniquePrefix = uniquePrefix,
                referenceJalali = referenceJalali,
                titleLooksRelevant = titleLooksRelevant,
                out = candidates
            )
        }

        return candidates.values.toList()
    }

    private fun buildTextVariants(rawText: String): List<String> {
        val hasPresentationForms = rawText.any { it in '\uFE70'..'\uFEFF' }
        val norm = normalizePersian(rawText)
        val hasWordReversedOrder = norm.contains("تحویل: موعد") ||
            norm.contains("تحویل: مهلت") ||
            norm.contains("ارسال: مهلت") ||
            norm.contains("کالس انتهای") ||
            norm.contains("کلاس انتهای")

        val hasCharReversedHints = hasPresentationForms ||
            norm.contains("رذآ") || norm.contains("لیوحت") ||
            norm.contains("دعوم") || norm.contains("تلهم") ||
            norm.contains("نابآ") || norm.contains("نمهب") ||
            norm.contains("دنفسا") || norm.contains("نیدروفر")

        val variants = mutableListOf<String>()
        if (hasWordReversedOrder) {
            val wordReversed = norm.lines().joinToString("\n") { line ->
                line.trim()
                    .split(Regex("""\s+"""))
                    .reversed()
                    .joinToString(" ")
                    .replace("کالس", "کلاس")
            }
            variants.add(wordReversed)
        }
        variants.add(norm)
        if (hasCharReversedHints) {
            val lineReversed = rawText.lines().joinToString("\n") { line ->
                line.trim().reversed()
            }
            variants.add(normalizePersian(lineReversed))
        }
        return variants
    }

    fun normalizePersian(raw: String): String {
        val nfkc = Normalizer.normalize(raw, Normalizer.Form.NFKC)
        val asciiDigits = JalaliCalendar.toAsciiDigits(nfkc)
        return asciiDigits
            .replace('ي', 'ی')
            .replace('ى', 'ی')
            .replace('ك', 'ک')
            .replace('ة', 'ه')
            .replace('\u200C', ' ')
            .replace('\u200E', ' ')
            .replace('\u200F', ' ')
            .replace('\u00A0', ' ')
            .replace(Regex("""[ \t]+"""), " ")
    }

    private fun extractFromNormalizedText(
        text: String,
        courseId: Int,
        courseName: String,
        itemTitle: String,
        source: DeadlineSource,
        url: String,
        uniquePrefix: String,
        referenceJalali: JalaliDate,
        titleLooksRelevant: Boolean,
        out: MutableMap<String, CourseDeadline>
    ) {
        fun tryAdd(matchRange: IntRange, date: JalaliDate, requireStrongKeyword: Boolean = false) {
            val ctxStart = maxOf(0, matchRange.first - 140)
            val ctxEnd = minOf(text.length, matchRange.last + 140)
            val context = text.substring(ctxStart, ctxEnd).replace('\n', ' ').trim()

            val keywords = if (source == DeadlineSource.FILE_PDF) PDF_SUBMISSION_KEYWORDS else DEADLINE_KEYWORDS
            val hasKeyword = keywords.any { context.contains(it, ignoreCase = true) }
            if (requireStrongKeyword && !hasKeyword) return
            if (!hasKeyword && !titleLooksRelevant) return
            if (source == DeadlineSource.FILE_PDF && !hasKeyword) return

            // Ignore dates far in the past (more than ~120 days older than reference)
            val refG = JalaliCalendar.toGregorian(referenceJalali)
            val dateG = runCatching { JalaliCalendar.toGregorian(date) }.getOrNull() ?: return
            if (dateG.isBefore(refG.minusDays(120)) || dateG.isAfter(refG.plusDays(240))) return

            val timeMatch = TIME_REGEX.find(context)?.value?.trim().orEmpty()
            val cleanSnippet = buildCleanSnippet(text, matchRange)
            val dateKey = date.formatSlashAscii()
            val uniqueKey = "${uniquePrefix}_$dateKey"
            if (!out.containsKey(uniqueKey)) {
                out[uniqueKey] = CourseDeadline(
                    uniqueKey = uniqueKey,
                    courseId = courseId,
                    courseName = courseName,
                    title = itemTitle,
                    jalaliDate = dateKey,
                    timeText = timeMatch,
                    snippet = cleanSnippet,
                    source = source,
                    isSubmitted = null,
                    url = url
                )
            }
        }

        for (m in PERSIAN_NAMED_DATE_REGEX.findAll(text)) {
            val day = m.groupValues[1].toIntOrNull() ?: continue
            val month = PERSIAN_MONTHS[m.groupValues[2]] ?: continue
            val explicitYear = m.groupValues[3].toIntOrNull()
            val year = explicitYear ?: inferJalaliYear(month, referenceJalali)
            if (day in 1..JalaliCalendar.monthLength(year, month)) {
                tryAdd(m.range, JalaliDate(year, month, day))
            }
        }

        for (m in PERSIAN_NAMED_REVERSED_REGEX.findAll(text)) {
            val month = PERSIAN_MONTHS[m.groupValues[1]] ?: continue
            val day = m.groupValues[2].toIntOrNull() ?: continue
            val explicitYear = m.groupValues[3].toIntOrNull()
            val year = explicitYear ?: inferJalaliYear(month, referenceJalali)
            if (day in 1..JalaliCalendar.monthLength(year, month)) {
                tryAdd(m.range, JalaliDate(year, month, day))
            }
        }

        for (m in NUMERIC_JALALI_FULL_REGEX.findAll(text)) {
            val y = m.groupValues[1].toIntOrNull() ?: continue
            val mo = m.groupValues[2].toIntOrNull() ?: continue
            val d = m.groupValues[3].toIntOrNull() ?: continue
            if (mo in 1..12 && d in 1..JalaliCalendar.monthLength(y, mo)) {
                tryAdd(m.range, JalaliDate(y, mo, d))
            }
        }

        for (m in NUMERIC_JALALI_SHORT_REGEX.findAll(text)) {
            val mo = m.groupValues[1].toIntOrNull() ?: continue
            val d = m.groupValues[2].toIntOrNull() ?: continue
            if (mo in 1..12) {
                val y = inferJalaliYear(mo, referenceJalali)
                if (d in 1..JalaliCalendar.monthLength(y, mo)) {
                    // Require explicit deadline keyword near short MM/DD to avoid matching scores/fractions
                    tryAdd(m.range, JalaliDate(y, mo, d), requireStrongKeyword = true)
                }
            }
        }

        for (m in GREGORIAN_NUMERIC_REGEX.findAll(text)) {
            val y = m.groupValues[1].toIntOrNull() ?: continue
            val mo = m.groupValues[2].toIntOrNull() ?: continue
            val d = m.groupValues[3].toIntOrNull() ?: continue
            val gDate = runCatching { LocalDate.of(y, mo, d) }.getOrNull() ?: continue
            tryAdd(m.range, JalaliCalendar.toJalali(gDate))
        }

        for (m in ENG_NAMED_DATE_1.findAll(text)) {
            val d = m.groupValues[1].toIntOrNull() ?: continue
            val month = ENGLISH_MONTHS[m.groupValues[2].lowercase()] ?: continue
            val refG = JalaliCalendar.toGregorian(referenceJalali)
            val y = m.groupValues[3].toIntOrNull() ?: inferGregorianYear(month.value, refG)
            val gDate = runCatching { LocalDate.of(y, month, d) }.getOrNull() ?: continue
            tryAdd(m.range, JalaliCalendar.toJalali(gDate))
        }

        for (m in ENG_NAMED_DATE_2.findAll(text)) {
            val month = ENGLISH_MONTHS[m.groupValues[1].lowercase()] ?: continue
            val d = m.groupValues[2].toIntOrNull() ?: continue
            val refG = JalaliCalendar.toGregorian(referenceJalali)
            val y = m.groupValues[3].toIntOrNull() ?: inferGregorianYear(month.value, refG)
            val gDate = runCatching { LocalDate.of(y, month, d) }.getOrNull() ?: continue
            tryAdd(m.range, JalaliCalendar.toJalali(gDate))
        }
    }

    private fun buildCleanSnippet(text: String, matchRange: IntRange): String {
        val lineStart = text.lastIndexOf('\n', matchRange.first).let { if (it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', matchRange.last).let { if (it < 0) text.length else it }
        var line = text.substring(lineStart, lineEnd)
            .replace('\r', ' ')
            .replace("کالس", "کلاس")
            .replace(Regex("""\s+"""), " ")
            .trim()

        if (line.isBlank()) return ""

        val relMatchStart = (matchRange.first - lineStart).coerceIn(0, line.length)
        val relMatchEnd = (matchRange.last + 1 - lineStart).coerceIn(relMatchStart, line.length)

        // If a PDF question statement starts after the deadline on the same line, trim before it.
        val tailStart = minOf(line.length, relMatchEnd + 28)
        if (tailStart < line.length) {
            val questionSplit = Regex("""(?:\s+[1-9]\s+[آ-یA-Za-z]|\s+سوال\s+[۱1])""")
                .find(line, startIndex = tailStart)
            if (questionSplit != null) {
                line = line.substring(0, questionSplit.range.first).trim()
            }
        }

        // If the single line is long (e.g., announcement paragraph), center around the matched date cleanly.
        if (line.length > 130) {
            val start = line.lastIndexOfAny(charArrayOf('.', '؛', '|'), startIndex = relMatchStart)
                .let { if (it >= 0 && relMatchStart - it <= 75) it + 1 else maxOf(0, relMatchStart - 55) }
            val end = line.indexOfAny(charArrayOf('.', '؛', '|'), startIndex = relMatchEnd)
                .let { if (it >= 0 && it - relMatchEnd <= 75) it else minOf(line.length, relMatchEnd + 55) }

            val adjustedStart = if (start > 0) {
                line.indexOf(' ', start).let { if (it in start until relMatchStart) it + 1 else start }
            } else {
                0
            }
            val adjustedEnd = if (end < line.length) {
                line.lastIndexOf(' ', end).let { if (it > relMatchEnd) it else end }
            } else {
                line.length
            }
            line = line.substring(adjustedStart, adjustedEnd).trim()
        }

        return if (looksCorruptedPdfText(line)) "" else line
    }

    private fun looksCorruptedPdfText(line: String): Boolean {
        if (line.contains('\uFFFD')) return true
        // Isolated 1-letter Persian glyphs (excluding "و" / "ی") strongly indicate broken PDF ToUnicode extraction.
        val brokenGlyphs = Regex("""(?<!\p{L})[آابپتثجچحخدذرزژسشصضطظعغفقکگلمنه](?!\p{L})""")
            .findAll(line)
            .count()
        return brokenGlyphs >= 2
    }

    private fun inferJalaliYear(targetMonth: Int, ref: JalaliDate): Int = when {
        ref.month >= 11 && targetMonth <= 2 -> ref.year + 1
        ref.month <= 2 && targetMonth >= 11 -> ref.year - 1
        else -> ref.year
    }

    private fun inferGregorianYear(targetMonth: Int, ref: LocalDate): Int = when {
        ref.monthValue >= 11 && targetMonth <= 2 -> ref.year + 1
        ref.monthValue <= 2 && targetMonth >= 11 -> ref.year - 1
        else -> ref.year
    }
}
