package ir.aut.foodnotifier

import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.CourseInfo
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.data.remote.CourseActivityLink
import ir.aut.foodnotifier.data.remote.CourseDeadlineExtractor
import ir.aut.foodnotifier.data.remote.CoursesClient
import ir.aut.foodnotifier.data.remote.CoursesParser
import ir.aut.foodnotifier.util.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoursesParserTest {

    @Test
    fun `extracts persian deadline from logical and reversed PDF text`() {
        val ref = JalaliDate(1405, 9, 5)
        val logicalText = "تمرین سری سوم\nموعد تحویل: شنبه ۷ آذر، انتهای کلاس درس"
        val res1 = CourseDeadlineExtractor.extractDeadlines(
            rawText = logicalText,
            courseId = 114497,
            courseName = "مقدمه ای بر رباتیک",
            itemTitle = "HW3_Intro_to_Robotics.pdf",
            source = DeadlineSource.FILE_PDF,
            url = "https://courses.aut.ac.ir/mod/resource/view.php?id=1193091",
            uniquePrefix = "RES_1",
            referenceJalali = ref
        )
        assertEquals(1, res1.size)
        assertEquals("1405/09/07", res1[0].jalaliDate)
        assertEquals("انتهای کلاس درس", res1[0].timeText)
        assertEquals(DeadlineSource.FILE_PDF, res1[0].source)

        val reversedLine = "موعد تحویل: شنبه 7 آذر، انتهای کلاس درس".reversed()
        val res2 = CourseDeadlineExtractor.extractDeadlines(
            rawText = reversedLine,
            courseId = 114497,
            courseName = "مقدمه ای بر رباتیک",
            itemTitle = "HW3_Intro_to_Robotics.pdf",
            source = DeadlineSource.FILE_PDF,
            url = "",
            uniquePrefix = "RES_2",
            referenceJalali = ref
        )
        assertEquals(1, res2.size)
        assertEquals("1405/09/07", res2[0].jalaliDate)

        // Exact glyph presentation-form visual-order text from HW3_Intro_to_Robotics.pdf (no spaces!)
        val xelatexRaw = "ﺱﺭﺩﺱﻼﮐﯼﺎﻬﺘﻧﺍ،ﺭﺫﺁ۷ﻪﺒﻨﺷ:ﻞﯾﻮﺤﺗﺪﻋﻮﻣ"
        val res3 = CourseDeadlineExtractor.extractDeadlines(
            rawText = xelatexRaw,
            courseId = 114497,
            courseName = "مقدمه ای بر رباتیک",
            itemTitle = "HW3",
            source = DeadlineSource.FILE_PDF,
            url = "",
            uniquePrefix = "RES_XELATEX",
            referenceJalali = ref
        )
        assertEquals(1, res3.size)
        assertEquals("1405/09/07", res3[0].jalaliDate)
        assertEquals("انتهایکلاسدرس", res3[0].timeText)

        // Exact word-reversed text output by PDFBox 2.0.27 on HW3_Intro_to_Robotics.pdf
        val pdfboxMultiLine = """
            HW3 با نام او
            درس کالس انتهای آذر، ۷ شنبه تحویل: موعد
            ی را مشاب ... چهارچوب ربات این برای یرد: ب نظر در زیر ش ل RP ربات ۱
        """.trimIndent()
        val res4 = CourseDeadlineExtractor.extractDeadlines(
            rawText = pdfboxMultiLine,
            courseId = 114497,
            courseName = "مقدمه ای بر رباتیک",
            itemTitle = "HW3",
            source = DeadlineSource.FILE_PDF,
            url = "",
            uniquePrefix = "RES_PDFBOX",
            referenceJalali = ref
        )
        assertEquals(1, res4.size)
        assertEquals("1405/09/07", res4[0].jalaliDate)
        assertEquals("انتهای کلاس درس", res4[0].timeText)
        assertEquals("موعد تحویل: شنبه 7 آذر، انتهای کلاس درس", res4[0].snippet)
        assertFalse(res4[0].snippet.contains("ش ل"))
        assertFalse(res4[0].snippet.contains("او نام"))

        // Corrupted PDF glyphs on the deadline line itself should drop the garbled snippet cleanly
        val corruptedLine = "موعد تحویل: شنبه 7 آذر ش ل ب یرد"
        val res5 = CourseDeadlineExtractor.extractDeadlines(
            rawText = corruptedLine,
            courseId = 114497,
            courseName = "مقدمه ای بر رباتیک",
            itemTitle = "HW3",
            source = DeadlineSource.FILE_PDF,
            url = "",
            uniquePrefix = "RES_CORRUPT",
            referenceJalali = ref
        )
        assertEquals(1, res5.size)
        assertEquals("", res5[0].snippet)
    }

    @Test
    fun `ignores random lecture slide dates without deadline keyword`() {
        val ref = JalaliDate(1405, 9, 5)
        val lectureSlideText = "فصل سوم: کنترل‌کننده‌های صنعتی\nجلسه ۸ آذر - بررسی پایداری سیستم"
        val res = CourseDeadlineExtractor.extractDeadlines(
            rawText = lectureSlideText,
            courseId = 115180,
            courseName = "کنترل صنعتی",
            itemTitle = "Lec8",
            source = DeadlineSource.FILE_PDF,
            url = "",
            uniquePrefix = "LEC_8",
            referenceJalali = ref
        )
        assertTrue(res.isEmpty())
    }

    @Test
    fun `extracts english deadline and converts to jalali`() {
        val ref = JalaliDate(1405, 9, 5)
        val text = "Assignment 4 Deadline: Nov 28, 2026"
        val res = CourseDeadlineExtractor.extractDeadlines(
            rawText = text,
            courseId = 10,
            courseName = "Test Course",
            itemTitle = "HW4.pdf",
            source = DeadlineSource.FILE_PDF,
            url = "",
            uniquePrefix = "RES_3",
            referenceJalali = ref
        )
        assertEquals(1, res.size)
        assertEquals("1405/09/07", res[0].jalaliDate)
    }

    @Test
    fun `parses moodle upcoming calendar cards and submission status`() {
        // 1796156940 = 2026-12-01T23:59:00+03:30 (1405/09/10)
        val upcomingHtml = """
            <div class="eventlist">
              <div class="event" data-type="event" data-event-id="555" data-course-id="116345" data-event-title="گزارش کار آزمایش سنسور فاصله">
                <div class="card-header">
                  <h3 class="name">گزارش کار آزمایش سنسور فاصله</h3>
                </div>
                <div class="description card-body">
                  <span class="date" data-timestamp="1796156940">سه‌شنبه، 10 آذر, 23:59</span>
                  <a href="https://courses.aut.ac.ir/course/view.php?id=116345">آز ابزار دقیق - گروه 02 - پیرمحمدی</a>
                </div>
                <div class="card-footer">
                  <a class="card-link" href="https://courses.aut.ac.ir/mod/assign/view.php?id=998877&action=editsubmission">تحویل تکلیف</a>
                </div>
              </div>
            </div>
        """.trimIndent()

        val events = CoursesParser.parseUpcomingCalendarEvents(upcomingHtml, "https://courses.aut.ac.ir")
        assertEquals(1, events.size)
        assertEquals("1405/09/10", events[0].deadline.jalaliDate)
        assertEquals("23:59", events[0].deadline.timeText)
        assertEquals(998877, events[0].assignCmid)
        assertEquals("آز ابزار دقیق - گروه 02 - پیرمحمدی", events[0].deadline.courseName)

        val unsubmittedHtml = """
            <div class="submissionsummarytable">
              <table class="generaltable">
                <tbody>
                  <tr><th class="cell c0">وضعیت تحویل</th><td class="cell c1">No submissions have been made yet</td></tr>
                </tbody>
              </table>
            </div>
        """.trimIndent()
        assertFalse(CoursesParser.parseAssignmentSubmissionStatus(unsubmittedHtml)!!)

        val submittedHtml = """
            <div class="submissionsummarytable">
              <table class="generaltable">
                <tbody>
                  <tr><th class="cell c0">وضعیت تحویل</th><td class="cell c1">تحویل داده شده برای نمره دهی</td></tr>
                </tbody>
              </table>
            </div>
        """.trimIndent()
        assertTrue(CoursesParser.parseAssignmentSubmissionStatus(submittedHtml)!!)
    }

    @Test
    fun `filters enrolled courses to latest semester term`() {
        val html = """
            <div class="block_course_list">
              <ul class="unlist">
                <li><div class="column c1"><a href="https://courses.aut.ac.ir/course/view.php?id=1" title="4051 - 2305251 - آز ابزار دقیق(02)">آز ابزار دقیق</a></div></li>
                <li><div class="column c1"><a href="https://courses.aut.ac.ir/course/view.php?id=2" title="4043 - 2300001 - کارآموزی">کارآموزی</a></div></li>
              </ul>
            </div>
        """.trimIndent()

        val courses = CoursesParser.parseEnrolledCoursesFromDashboard(html, "https://courses.aut.ac.ir")
        assertEquals(1, courses.size)
        assertEquals(1, courses[0].id)
    }

    @Test
    fun `ignores lecture PDFs with underscores and syllabus exam dates`() {
        assertFalse(
            CoursesClient.shouldScanResource(
                "lecture1_part1_1405.pdf",
                "https://courses.aut.ac.ir/mod/resource/view.php?id=9001"
            )
        )
        assertFalse(
            CoursesClient.shouldScanResource(
                "فصل اول",
                "https://courses.aut.ac.ir/pluginfile.php/123/mod_resource/content/1/lecture1_part1_1405.pdf"
            )
        )
        assertTrue(
            CoursesClient.shouldScanResource(
                "HW3_Intro_to_Robotics.pdf",
                "https://courses.aut.ac.ir/mod/resource/view.php?id=1193091"
            )
        )

        val ref = JalaliDate(1405, 9, 9)
        val syllabusSlideText = """
            نحوه ارزیابی
            تمرین و کوییز 30%
            میان ترم سه شنبه 10 آذر 35%
            پایان ترم 30 دی 35%
            امتحان هم سوال مفهومی و هم تحلیلی دارد.
        """.trimIndent()
        val extracted = CourseDeadlineExtractor.extractDeadlines(
            rawText = syllabusSlideText,
            courseId = 114500,
            courseName = "فیزیک الکترونیک - گروه 01 - شالچیان",
            itemTitle = "lecture1_part1_1405.pdf",
            source = DeadlineSource.FILE_PDF,
            url = "https://courses.aut.ac.ir/pluginfile.php/1/lecture1_part1_1405.pdf",
            uniquePrefix = "RES_LEC1",
            referenceJalali = ref
        )
        assertTrue(extracted.isEmpty())
    }

    @Test
    fun `resolves course name from month calendar attribute and moodle event ajax json`() {
        val monthHtml = """
            <table><tbody><tr>
              <td data-day-timestamp="1796675400">
                <a data-action="view-day-link" data-year="1405" data-month="9" data-day="16">16</a>
                <div data-region="day-content"><ul>
                  <li data-region="event-item" data-course-id="114504">
                    <a data-action="view-event" data-event-id="88412" href="https://courses.aut.ac.ir/calendar/view.php?view=day&time=1796675400#event_88412">
                      <span class="eventname">تکلیف شماره 4 is due</span>
                    </a>
                  </li>
                </ul></div>
              </td>
            </tr></tbody></table>
        """.trimIndent()

        val monthEvents = CoursesParser.parseMonthCalendarEvents(
            html = monthHtml,
            baseUrl = "https://courses.aut.ac.ir",
            courseNamesById = mapOf(114504 to "الکترونیک لیزر - گروه 01 - کاتوزیان")
        )
        assertEquals(1, monthEvents.size)
        assertEquals("الکترونیک لیزر - گروه 01 - کاتوزیان", monthEvents[0].courseName)
        assertEquals(114504, monthEvents[0].courseId)

        val ajaxJson = """
            [
              {
                "error": false,
                "data": {
                  "event": {
                    "id": 88412,
                    "name": "تکلیف شماره 4 is due",
                    "timestart": 1796761740,
                    "course": {
                      "id": 114504,
                      "fullname": "الکترونیک لیزر - گروه 01 - کاتوزیان",
                      "shortname": "4051 - 2325013 - الکترونیک لیزر(01)"
                    },
                    "action": {
                      "url": "https://courses.aut.ac.ir/mod/assign/view.php?id=1192186"
                    }
                  }
                }
              }
            ]
        """.trimIndent()
        val detail = CoursesParser.parseCalendarEventDetailJson(ajaxJson)!!
        assertEquals(114504, detail.courseId)
        assertEquals("الکترونیک لیزر - گروه 01 - کاتوزیان", detail.courseName)
        assertEquals(1192186, detail.assignCmid)
    }

    @Test
    fun `detects persian and english draft or unsubmitted statuses and matches scoped assignments`() {
        val draftUnsubmitted = """
            <div class="submissionsummarytable">
              <table class="generaltable"><tbody>
                <tr><th class="cell c0">وضعیت تحویل</th><td class="cell c1">پیش‌نویس (ارسال نشده)</td></tr>
              </tbody></table>
            </div>
        """.trimIndent()
        assertFalse(CoursesParser.parseAssignmentSubmissionStatus(draftUnsubmitted)!!)

        val notSubmittedEn = """
            <div class="submissionsummarytable">
              <table><tbody>
                <tr><th>Submission status</th><td>Draft (not submitted)</td></tr>
              </tbody></table>
            </div>
        """.trimIndent()
        assertFalse(CoursesParser.parseAssignmentSubmissionStatus(notSubmittedEn)!!)

        val c1 = CourseInfo(101, "مدار منطقی", "https://courses.aut.ac.ir/course/view.php?id=101")
        val c2 = CourseInfo(102, "ساختمان داده", "https://courses.aut.ac.ir/course/view.php?id=102")
        val assignments = listOf(
            c1 to CourseActivityLink(11, "تمرین ۱", "https://courses.aut.ac.ir/mod/assign/view.php?id=11"),
            c1 to CourseActivityLink(12, "تمرین ۱۰", "https://courses.aut.ac.ir/mod/assign/view.php?id=12"),
            c2 to CourseActivityLink(21, "تمرین ۱", "https://courses.aut.ac.ir/mod/assign/view.php?id=21")
        )

        val scopedPastDeadline = CourseDeadline(
            uniqueKey = "CAL_500",
            courseId = 102,
            courseName = "ساختمان داده",
            title = "تمرین ۱ سررسید",
            jalaliDate = "1405/09/01",
            timeText = "23:59",
            snippet = "",
            source = DeadlineSource.CALENDAR,
            isSubmitted = null,
            url = "https://courses.aut.ac.ir/calendar/view.php"
        )
        val matched = CoursesClient.findMatchingCourseAssignment(scopedPastDeadline, assignments)!!
        assertEquals(102, matched.first.id)
        assertEquals(21, matched.second.cmid)

        val exactPref = scopedPastDeadline.copy(courseId = 101, title = "تمرین ۱۰ سر رسید")
        val matchedExact = CoursesClient.findMatchingCourseAssignment(exactPref, assignments)!!
        assertEquals(12, matchedExact.second.cmid)

        val ambiguousNoCourse = scopedPastDeadline.copy(courseId = 0)
        assertNull(CoursesClient.findMatchingCourseAssignment(ambiguousNoCourse, assignments))
    }
}
