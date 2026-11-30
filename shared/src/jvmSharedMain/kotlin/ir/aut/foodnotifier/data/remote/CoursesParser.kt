package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.CourseInfo
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.JalaliDate
import org.json.JSONArray
import org.jsoup.Jsoup
import java.time.Instant
import java.time.ZoneId

data class CourseActivityLink(
    val cmid: Int,
    val title: String,
    val url: String
)

data class ParsedCoursePage(
    val inlineDeadlines: List<CourseDeadline>,
    val resources: List<CourseActivityLink>,
    val folders: List<CourseActivityLink>,
    val forums: List<CourseActivityLink>,
    val assignments: List<CourseActivityLink>
)

data class CalendarEventDetail(
    val courseId: Int,
    val courseName: String,
    val actionUrl: String,
    val assignCmid: Int?,
    val timeStartSec: Long
)

data class UpcomingCalendarItem(
    val deadline: CourseDeadline,
    val assignCmid: Int?
)

object CoursesParser {

    private val TEHRAN_ZONE = ZoneId.of("Asia/Tehran")
    private val COURSE_ID_REGEX = Regex("""[?&]id=(\d+)""")
    private val ASSIGN_CMID_REGEX = Regex("""mod/assign/view\.php\?id=(\d+)""")
    private val TERM_PREFIX_REGEX = Regex("""\b(40\d{2})\b""")

    fun isLoginPage(url: String, html: String): Boolean {
        if (url.contains("accounts.aut.ac.ir/cas/login", ignoreCase = true)) return true
        if (url.contains("courses.aut.ac.ir/login", ignoreCase = true)) return true
        val doc = Jsoup.parse(html)
        return doc.selectFirst("form#login, form#fm1") != null
    }

    fun extractSesskey(html: String): String? {
        val doc = Jsoup.parse(html)
        val logoutHref = doc.selectFirst("a[href*='login/logout.php?sesskey=']")?.attr("href")
        if (!logoutHref.isNullOrBlank()) {
            val match = Regex("""sesskey=([A-Za-z0-9]+)""").find(logoutHref)
            if (match != null) return match.groupValues[1]
        }
        val scriptMatch = Regex(""""sesskey"\s*:\s*"([A-Za-z0-9]+)"""").find(html)
        return scriptMatch?.groupValues?.getOrNull(1)
    }

    fun parseEnrolledCoursesFromDashboard(html: String, baseUrl: String): List<CourseInfo> {
        val doc = Jsoup.parse(html, baseUrl)
        val byId = linkedMapOf<Int, CourseInfo>()

        // 1. Server-rendered My Courses block
        for (a in doc.select(".block_course_list ul.unlist a[href*='/course/view.php?id=']")) {
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            val id = COURSE_ID_REGEX.find(href)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: continue
            val name = a.attr("title").ifBlank { a.text() }.trim()
            if (name.isNotBlank()) {
                byId[id] = CourseInfo(id = id, name = name, url = href)
            }
        }

        // 2. Course overview cards if rendered
        for (card in doc.select(".card.course-card[data-course-id]")) {
            val id = card.attr("data-course-id").toIntOrNull() ?: continue
            val link = card.selectFirst("a.coursename[href*='/course/view.php?id=']") ?: continue
            val href = link.absUrl("href").ifBlank { link.attr("href") }
            val name = link.selectFirst("span.multiline")?.attr("title")
                ?.ifBlank { link.text() }?.trim() ?: link.text().trim()
            if (name.isNotBlank() && !byId.containsKey(id)) {
                byId[id] = CourseInfo(id = id, name = name, url = href)
            }
        }

        // 3. Calendar course filter dropdown fallback
        if (byId.isEmpty()) {
            for (opt in doc.select("select[name='course'] option")) {
                val id = opt.attr("value").trim().toIntOrNull() ?: continue
                if (id <= 1) continue
                val name = opt.text().trim()
                if (name.isNotBlank()) {
                    byId[id] = CourseInfo(
                        id = id,
                        name = name,
                        url = "$baseUrl/course/view.php?id=$id"
                    )
                }
            }
        }

        return filterLatestSemesterCourses(byId.values.toList())
    }

    fun parseEnrolledCoursesAjaxJson(jsonText: String): List<CourseInfo> {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val root = JSONArray(trimmed)
        if (root.length() == 0) return emptyList()
        val first = root.optJSONObject(0) ?: return emptyList()
        if (first.optBoolean("error", false)) return emptyList()
        val data = first.optJSONObject("data") ?: return emptyList()
        val courses = data.optJSONArray("courses") ?: return emptyList()
        val result = ArrayList<CourseInfo>(courses.length())
        for (i in 0 until courses.length()) {
            val c = courses.optJSONObject(i) ?: continue
            val id = c.optInt("id", -1)
            val name = c.optString("fullname").ifBlank { c.optString("shortname") }.trim()
            val url = c.optString("viewurl")
            if (id > 0 && name.isNotBlank()) {
                result.add(CourseInfo(id = id, name = name, url = url))
            }
        }
        return filterLatestSemesterCourses(result)
    }

    private fun filterLatestSemesterCourses(courses: List<CourseInfo>): List<CourseInfo> {
        val termNumbers = courses.mapNotNull { c ->
            TERM_PREFIX_REGEX.find(c.name)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        val maxTerm = termNumbers.maxOrNull() ?: return courses
        // Keep current term courses plus any courses without an explicit term prefix
        return courses.filter { c ->
            val term = TERM_PREFIX_REGEX.find(c.name)?.groupValues?.getOrNull(1)?.toIntOrNull()
            term == null || term >= maxTerm
        }
    }

    fun parseUpcomingCalendarEvents(
        html: String,
        baseUrl: String,
        courseNamesById: Map<Int, String> = emptyMap()
    ): List<UpcomingCalendarItem> {
        val doc = Jsoup.parse(html, baseUrl)
        val result = mutableListOf<UpcomingCalendarItem>()

        for (eventEl in doc.select(".eventlist .event[data-type='event']")) {
            val eventId = eventEl.attr("data-event-id").trim()
            val courseId = eventEl.attr("data-course-id").trim().toIntOrNull() ?: 0
            val title = eventEl.selectFirst(".card-header h3.name")?.text()?.trim()
                ?.ifBlank { null }
                ?: eventEl.attr("data-event-title").trim()
            if (title.isBlank()) continue

            val dateSpan = eventEl.selectFirst(".description.card-body span.date[data-timestamp]")
            val timestampSec = dateSpan?.attr("data-timestamp")?.trim()?.toLongOrNull() ?: continue
            val zdt = Instant.ofEpochSecond(timestampSec).atZone(TEHRAN_ZONE)
            val jalaliDate = JalaliCalendar.toJalali(zdt.toLocalDate()).formatSlashAscii()
            val timeText = String.format("%02d:%02d", zdt.hour, zdt.minute)

            val courseLinkEl = eventEl.selectFirst(".description.card-body a[href*='/course/view.php?id=']")
                ?: eventEl.selectFirst("a[href*='/course/view.php?id=']")
            val resolvedCourseId = if (courseId > 0) {
                courseId
            } else {
                courseLinkEl?.attr("href")?.let { COURSE_ID_REGEX.find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() } ?: 0
            }
            val courseName = courseLinkEl?.text()?.trim().orEmpty()
                .ifBlank { courseNamesById[resolvedCourseId].orEmpty() }
                .ifBlank { "درس نامشخص" }

            val actionLink = eventEl.selectFirst(".card-footer a.card-link")
                ?.let { it.absUrl("href").ifBlank { it.attr("href") } }
                .orEmpty()
            val cmid = ASSIGN_CMID_REGEX.find(actionLink)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val assignViewUrl = if (cmid != null) {
                "$baseUrl/mod/assign/view.php?id=$cmid"
            } else {
                actionLink
            }

            val key = if (eventId.isNotBlank()) "CAL_$eventId" else "CAL_${resolvedCourseId}_${timestampSec}_$title"
            val snippet = dateSpan.text().trim()

            result.add(
                UpcomingCalendarItem(
                    deadline = CourseDeadline(
                        uniqueKey = key,
                        courseId = resolvedCourseId,
                        courseName = courseName,
                        title = title,
                        jalaliDate = jalaliDate,
                        timeText = timeText,
                        snippet = snippet,
                        source = DeadlineSource.CALENDAR,
                        isSubmitted = null,
                        url = assignViewUrl
                    ),
                    assignCmid = cmid
                )
            )
        }
        return result
    }

    fun parseMonthCalendarEvents(
        html: String,
        baseUrl: String,
        courseNamesById: Map<Int, String>
    ): List<CourseDeadline> {
        val doc = Jsoup.parse(html, baseUrl)
        val result = mutableListOf<CourseDeadline>()

        for (td in doc.select("td[data-day-timestamp]")) {
            val dayLink = td.selectFirst("a[data-action='view-day-link']")
            val jalaliDate = if (dayLink != null) {
                val y = dayLink.attr("data-year").toIntOrNull()
                val m = dayLink.attr("data-month").toIntOrNull()
                val d = dayLink.attr("data-day").toIntOrNull()
                if (y != null && m != null && d != null) {
                    JalaliDate(y, m, d).formatSlashAscii()
                } else null
            } else null

            val tsFallback = td.attr("data-day-timestamp").toLongOrNull()
            val resolvedDate = jalaliDate ?: tsFallback?.let {
                val zdt = Instant.ofEpochSecond(it).atZone(TEHRAN_ZONE)
                JalaliCalendar.toJalali(zdt.toLocalDate()).formatSlashAscii()
            } ?: continue

            for (li in td.select("div[data-region='day-content'] ul li[data-region='event-item']")) {
                val link = li.selectFirst("a[data-action='view-event']") ?: continue
                val eventId = link.attr("data-event-id").trim()
                val title = link.selectFirst("span.eventname")?.text()?.trim()
                    ?.ifBlank { null }
                    ?: link.attr("title").trim()
                if (title.isBlank()) continue

                val courseLinkEl = li.selectFirst("a[href*='/course/view.php?id=']")
                val courseId = li.attr("data-course-id").trim().toIntOrNull()
                    ?: link.attr("data-course-id").trim().toIntOrNull()
                    ?: courseLinkEl?.attr("href")?.let { COURSE_ID_REGEX.find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
                    ?: 0
                val courseName = courseLinkEl?.text()?.trim().orEmpty()
                    .ifBlank { courseNamesById[courseId].orEmpty() }
                    .ifBlank { "تقویم کورسز" }

                val href = link.absUrl("href").ifBlank { link.attr("href") }
                val key = if (eventId.isNotBlank()) "CAL_$eventId" else "CAL_M_${resolvedDate}_$title"

                result.add(
                    CourseDeadline(
                        uniqueKey = key,
                        courseId = courseId,
                        courseName = courseName,
                        title = title,
                        jalaliDate = resolvedDate,
                        timeText = "",
                        snippet = title,
                        source = DeadlineSource.CALENDAR,
                        isSubmitted = null,
                        url = href
                    )
                )
            }
        }
        return result
    }

    fun parseCalendarEventDetailJson(jsonText: String): CalendarEventDetail? {
        val trimmed = jsonText.trim()
        if (!trimmed.startsWith("[")) return null
        val root = runCatching { JSONArray(trimmed) }.getOrNull() ?: return null
        if (root.length() == 0) return null
        val first = root.optJSONObject(0) ?: return null
        if (first.optBoolean("error", false)) return null
        val eventObj = first.optJSONObject("data")?.optJSONObject("event") ?: return null

        val courseObj = eventObj.optJSONObject("course")
        val courseId = courseObj?.optInt("id", 0) ?: 0
        val courseName = courseObj?.optString("fullname")?.trim().orEmpty()
            .ifBlank { courseObj?.optString("shortname")?.trim().orEmpty() }

        val actionUrl = eventObj.optJSONObject("action")?.optString("url")?.trim().orEmpty()
            .ifBlank { eventObj.optString("url").trim() }
        val cmid = ASSIGN_CMID_REGEX.find(actionUrl)?.groupValues?.getOrNull(1)?.toIntOrNull()
        val timeStart = eventObj.optLong("timestart", 0L)

        return CalendarEventDetail(
            courseId = courseId,
            courseName = courseName,
            actionUrl = actionUrl,
            assignCmid = cmid,
            timeStartSec = timeStart
        )
    }

    fun parseAssignmentSubmissionStatus(html: String): Boolean? {
        val doc = Jsoup.parse(html)
        for (row in doc.select(".submissionsummarytable table.generaltable tbody tr, .submissionsummarytable tr")) {
            val label = row.selectFirst("th.cell.c0, th")?.text()?.trim().orEmpty()
            if (label.contains("وضعیت تحویل") || label.contains("Submission status", ignoreCase = true)) {
                val statusText = row.selectFirst("td.cell.c1, td")?.text()?.trim().orEmpty()
                if (statusText.contains("ارسال نشده") ||
                    statusText.contains("تحویل داده نشده") ||
                    statusText.contains("ثبت نشده") ||
                    statusText.contains("پیش‌نویس") ||
                    statusText.contains("پیش نویس") ||
                    statusText.contains("هیچ") ||
                    statusText.contains("بدون") ||
                    statusText.contains("هنوز") ||
                    statusText.contains("No submissions", ignoreCase = true) ||
                    statusText.contains("Nothing has been submitted", ignoreCase = true) ||
                    statusText.contains("Not submitted", ignoreCase = true) ||
                    statusText.contains("No attempt", ignoreCase = true) ||
                    statusText.contains("Draft", ignoreCase = true)
                ) {
                    return false
                }
                if (statusText.contains("تحویل داده شده") ||
                    statusText.contains("ارسال شده") ||
                    statusText.contains("Submitted for grading", ignoreCase = true) ||
                    statusText.contains("Submitted", ignoreCase = true)
                ) {
                    return true
                }
            }
        }
        return null
    }

    fun parseCoursePage(html: String, course: CourseInfo, baseUrl: String): ParsedCoursePage {
        val doc = Jsoup.parse(html, baseUrl)
        val contentRoot = doc.selectFirst("ul.topics.section-list")
            ?: doc.selectFirst("div.course-content")
            ?: doc.body()

        val inlineDeadlines = mutableListOf<CourseDeadline>()
        val resources = mutableListOf<CourseActivityLink>()
        val folders = mutableListOf<CourseActivityLink>()
        val forums = mutableListOf<CourseActivityLink>()
        val assignments = mutableListOf<CourseActivityLink>()

        for (li in contentRoot.select("li.activity")) {
            val cmid = li.attr("data-id").toIntOrNull() ?: 0
            val descText = li.select(".contentwithoutlink, .activity-description").text().trim()
            val activityTitle = li.selectFirst("div.activity-item")?.attr("data-activityname")?.trim()
                ?.ifBlank { null }
                ?: li.selectFirst(".instancename")?.text()?.trim()
                ?: course.name

            if (descText.isNotBlank()) {
                inlineDeadlines.addAll(
                    CourseDeadlineExtractor.extractDeadlines(
                        rawText = "$activityTitle\n$descText",
                        courseId = course.id,
                        courseName = course.name,
                        itemTitle = activityTitle,
                        source = DeadlineSource.ANNOUNCEMENT,
                        url = course.url,
                        uniquePrefix = "ACT_${course.id}_$cmid"
                    )
                )
            }

            val link = li.selectFirst(".activityname a.aalink[href]") ?: continue
            val href = link.absUrl("href").ifBlank { link.attr("href") }
            val linkCmid = COURSE_ID_REGEX.find(href)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: cmid
            val cleanTitle = link.selectFirst(".instancename")?.ownText()?.trim()
                ?.ifBlank { link.selectFirst(".instancename")?.text()?.trim() }
                ?: activityTitle

            when {
                href.contains("/mod/resource/view.php") ->
                    resources.add(CourseActivityLink(linkCmid, cleanTitle, href))
                href.contains("/mod/folder/view.php") ->
                    folders.add(CourseActivityLink(linkCmid, cleanTitle, href))
                href.contains("/mod/forum/view.php") ->
                    forums.add(CourseActivityLink(linkCmid, cleanTitle, href))
                href.contains("/mod/assign/view.php") ->
                    assignments.add(CourseActivityLink(linkCmid, cleanTitle, href))
            }
        }

        // Also scan section summaries for embedded text deadlines
        for (summary in contentRoot.select("div.summarytext")) {
            val text = summary.text().trim()
            if (text.isNotBlank()) {
                inlineDeadlines.addAll(
                    CourseDeadlineExtractor.extractDeadlines(
                        rawText = text,
                        courseId = course.id,
                        courseName = course.name,
                        itemTitle = "توضیحات درس",
                        source = DeadlineSource.ANNOUNCEMENT,
                        url = course.url,
                        uniquePrefix = "SUM_${course.id}_${text.hashCode()}"
                    )
                )
            }
        }

        return ParsedCoursePage(
            inlineDeadlines = inlineDeadlines,
            resources = resources.distinctBy { it.url },
            folders = folders.distinctBy { it.url },
            forums = forums.distinctBy { it.url },
            assignments = assignments.distinctBy { it.url }
        )
    }

    fun parseFolderPdfLinks(html: String, baseUrl: String): List<Pair<String, String>> {
        val doc = Jsoup.parse(html, baseUrl)
        val links = mutableListOf<Pair<String, String>>()
        for (a in doc.select("ul.foldertree a[href*='/pluginfile.php/']")) {
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            if (href.contains(".pdf", ignoreCase = true)) {
                val name = a.text().trim().ifBlank { "فایل PDF" }
                links.add(name to href)
            }
        }
        return links
    }

    fun parseForumDiscussionLinks(html: String, baseUrl: String): List<Pair<String, String>> {
        val doc = Jsoup.parse(html, baseUrl)
        val links = mutableListOf<Pair<String, String>>()
        for (a in doc.select("a[href*='/mod/forum/discuss.php?d=']")) {
            val href = a.absUrl("href").ifBlank { a.attr("href") }
            val title = a.text().trim()
            if (title.isNotBlank()) {
                links.add(title to href)
            }
        }
        return links.distinctBy { it.second }
    }

    fun parseForumDiscussionText(html: String): String {
        val doc = Jsoup.parse(html)
        return doc.select(".forumpost .post-content-container, .posting.fullpost")
            .joinToString("\n") { it.text().trim() }
    }
}
