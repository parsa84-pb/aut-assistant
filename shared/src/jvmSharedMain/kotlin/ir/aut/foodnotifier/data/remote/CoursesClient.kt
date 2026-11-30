package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.local.CoursesStorage
import ir.aut.foodnotifier.data.local.PdfTextExtractor
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.CourseInfo
import ir.aut.foodnotifier.data.model.DeadlineSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class CoursesSyncResult(
    val coursesCount: Int,
    val deadlines: List<CourseDeadline>,
    val warnings: List<String> = emptyList()
)

private class CoursesMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host
        val list = store.getOrPut(host) { mutableListOf() }
        synchronized(list) {
            val now = System.currentTimeMillis()
            list.removeAll { it.expiresAt < now }
            for (incoming in cookies) {
                list.removeAll {
                    it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path
                }
                if (incoming.expiresAt >= now) {
                    list.add(incoming)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val result = mutableListOf<Cookie>()
        for ((_, list) in store) {
            synchronized(list) {
                list.removeAll { it.expiresAt < now }
                for (cookie in list) {
                    if (cookie.matches(url)) result.add(cookie)
                }
            }
        }
        return result
    }

    fun clear() = store.clear()
}

/**
 * Strictly READ-ONLY client for https://courses.aut.ac.ir/.
 * Authenticates via CAS SSO, reads Moodle calendar events (upcoming + monthly),
 * and scans enrolled course pages, announcements, folders, and PDF files for deadlines.
 */
class CoursesClient(
    private val pdfExtractor: PdfTextExtractor
) {

    private val cookieJar = CoursesMemoryCookieJar()
    private val mutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    fun clearSession() {
        cookieJar.clear()
    }

    suspend fun fetchDeadlinesReadOnly(
        username: String,
        password: String,
        storage: CoursesStorage,
        forceRescanPdfs: Boolean = false
    ): CoursesSyncResult = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dashboardHtml = ensureAuthenticatedLocked(username, password)
            val sesskey = CoursesParser.extractSesskey(dashboardHtml)

            val enrolledCourses = fetchEnrolledCoursesLocked(dashboardHtml, sesskey)
            val courseNamesById = enrolledCourses.associate { it.id to it.name }
            val warnings = mutableListOf<String>()

            val allDeadlines = linkedMapOf<String, CourseDeadline>()

            // 1. Read Moodle Calendar (upcoming events + submission status via read-only GET)
            val upcomingItems = runCatching {
                val upHtml = executeGetText(UPCOMING_CALENDAR_URL).second
                CoursesParser.parseUpcomingCalendarEvents(upHtml, BASE_URL, courseNamesById)
            }.getOrElse { err ->
                warnings.add("تقویم کورسز: ${err.message ?: "خطا"}")
                emptyList()
            }

            for (item in upcomingItems) {
                var deadline = item.deadline
                if (item.assignCmid != null && item.deadline.url.isNotBlank()) {
                    val submitted = runCatching {
                        val assignHtml = executeGetText(item.deadline.url).second
                        CoursesParser.parseAssignmentSubmissionStatus(assignHtml)
                    }.getOrNull()
                    if (submitted != null) {
                        deadline = deadline.copy(isSubmitted = submitted)
                    }
                }
                allDeadlines[deadline.uniqueKey] = deadline
            }

            // Also scan current monthly calendar view so recent/next month calendar events appear too
            runCatching {
                val monthHtml = executeGetText(MONTH_CALENDAR_URL).second
                val monthEvents = CoursesParser.parseMonthCalendarEvents(
                    html = monthHtml,
                    baseUrl = BASE_URL,
                    courseNamesById = courseNamesById
                )
                for (rawEv in monthEvents) {
                    if (allDeadlines.containsKey(rawEv.uniqueKey)) continue
                    var ev = rawEv
                    val needsDetail = ev.courseId <= 0 ||
                        ev.courseName == "تقویم کورسز" ||
                        ev.courseName == "درس نامشخص" ||
                        ev.isSubmitted == null
                    val numericEventId = ev.uniqueKey.removePrefix("CAL_").toLongOrNull()
                    if (needsDetail && sesskey != null && numericEventId != null) {
                        val detail = fetchCalendarEventDetailLocked(sesskey, numericEventId)
                        if (detail != null) {
                            val resolvedCourseId = if (detail.courseId > 0) detail.courseId else ev.courseId
                            val resolvedCourseName = courseNamesById[resolvedCourseId]
                                ?.ifBlank { null }
                                ?: detail.courseName.ifBlank { ev.courseName }
                            val resolvedUrl = if (detail.assignCmid != null) {
                                "$BASE_URL/mod/assign/view.php?id=${detail.assignCmid}"
                            } else {
                                detail.actionUrl.ifBlank { ev.url }
                            }
                            val resolvedTime = ev.timeText.ifBlank {
                                if (detail.timeStartSec > 0L) {
                                    val zdt = java.time.Instant.ofEpochSecond(detail.timeStartSec)
                                        .atZone(java.time.ZoneId.of("Asia/Tehran"))
                                    String.format("%02d:%02d", zdt.hour, zdt.minute)
                                } else ""
                            }
                            val submitted = if (detail.assignCmid != null) {
                                runCatching {
                                    val assignHtml = executeGetText(resolvedUrl).second
                                    CoursesParser.parseAssignmentSubmissionStatus(assignHtml)
                                }.getOrNull()
                            } else null
                            ev = ev.copy(
                                courseId = resolvedCourseId,
                                courseName = resolvedCourseName,
                                url = resolvedUrl,
                                timeText = resolvedTime,
                                isSubmitted = submitted ?: ev.isSubmitted
                            )
                        }
                    }
                    allDeadlines.putIfAbsent(ev.uniqueKey, ev)
                }
            }

            // 2. Scan each active course read-only for PDFs, folders, announcements, and assignments
            val courseAssignments = mutableListOf<Pair<CourseInfo, ir.aut.foodnotifier.data.remote.CourseActivityLink>>()
            for (course in enrolledCourses) {
                runCatching {
                    scanCourseReadOnly(
                        course = course,
                        storage = storage,
                        forceRescanPdfs = forceRescanPdfs,
                        outDeadlines = allDeadlines,
                        outAssignments = courseAssignments
                    )
                }.onFailure { err ->
                    warnings.add("${course.name}: ${err.message ?: "خطا"}")
                }
            }

            // Fallback: resolve any calendar event whose courseName stayed "تقویم کورسز" against parsed course assignments
            resolveUnknownCalendarCourses(allDeadlines, courseAssignments)

            CoursesSyncResult(
                coursesCount = enrolledCourses.size,
                deadlines = allDeadlines.values.toList(),
                warnings = warnings
            )
        }
    }

    private fun ensureAuthenticatedLocked(username: String, password: String): String {
        val (probeUrl, probeHtml) = executeGetText(DASHBOARD_URL)
        if (!CoursesParser.isLoginPage(probeUrl, probeHtml)) {
            return probeHtml
        }

        cookieJar.clear()
        val (casEntryUrl, casEntryHtml) = executeGetText(CAS_LOGIN_ENTRY_URL)
        if (!CoursesParser.isLoginPage(casEntryUrl, casEntryHtml)) {
            return casEntryHtml
        }

        val form = AutFoodParser.parseCasLoginForm(casEntryUrl, casEntryHtml)
            ?: throw IOException("فرم ورود سامانه یکپارچه برای کورسز یافت نشد.")
        if (form.hasCaptcha) {
            throw IOException("صفحه ورود دارای کپچا است و امکان بررسی خودکار وجود ندارد.")
        }

        val formBuilder = FormBody.Builder()
            .add("username", username)
            .add("password", password)
            .add("submit", "ورود")
        for ((k, v) in form.hiddenFields) {
            formBuilder.add(k, v)
        }

        val postReq = Request.Builder()
            .url(form.actionUrl)
            .post(formBuilder.build())
            .header("User-Agent", USER_AGENT)
            .header("Referer", casEntryUrl)
            .build()

        val (postFinalUrl, postFinalHtml) = httpClient.newCall(postReq).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && resp.code !in 300..399) {
                throw IOException("خطا در ورود CAS کورسز (HTTP ${resp.code})")
            }
            finalUrl to body
        }

        if (CoursesParser.isLoginPage(postFinalUrl, postFinalHtml)) {
            val casErr = AutFoodParser.parseCasErrorMessage(postFinalHtml)
            throw IOException(casErr ?: "ورود به سامانه کورسز ناموفق بود.")
        }

        if (postFinalUrl.contains("/my", ignoreCase = true)) {
            return postFinalHtml
        }
        val (dashUrl, dashHtml) = executeGetText(DASHBOARD_URL)
        if (CoursesParser.isLoginPage(dashUrl, dashHtml)) {
            throw IOException("سشن کورسز پس از لاگین برقرار نشد.")
        }
        return dashHtml
    }

    private fun fetchEnrolledCoursesLocked(
        dashboardHtml: String,
        sesskey: String?
    ): List<CourseInfo> {
        val fromDom = CoursesParser.parseEnrolledCoursesFromDashboard(dashboardHtml, BASE_URL)
        if (sesskey.isNullOrBlank()) return fromDom

        // Read-only Moodle AJAX query to get active "inprogress" semester courses
        val ajaxCourses = runCatching {
            val payload = JSONArray().put(
                JSONObject().apply {
                    put("index", 0)
                    put("methodname", "core_course_get_enrolled_courses_by_timeline_classification")
                    put("args", JSONObject().apply {
                        put("offset", 0)
                        put("limit", 40)
                        put("classification", "inprogress")
                        put("sort", "fullname")
                    })
                }
            ).toString()
            val req = Request.Builder()
                .url("$BASE_URL/lib/ajax/service.php?sesskey=$sesskey&info=core_course_get_enrolled_courses_by_timeline_classification")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("User-Agent", USER_AGENT)
                .header("Referer", DASHBOARD_URL)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                CoursesParser.parseEnrolledCoursesAjaxJson(resp.body?.string().orEmpty())
            }
        }.getOrNull().orEmpty()

        return if (ajaxCourses.isNotEmpty()) ajaxCourses else fromDom
    }

    private fun fetchCalendarEventDetailLocked(sesskey: String, eventId: Long): CalendarEventDetail? {
        return runCatching {
            val payload = JSONArray().apply {
                put(JSONObject().apply {
                    put("index", 0)
                    put("methodname", "core_calendar_get_calendar_event_by_id")
                    put("args", JSONObject().apply {
                        put("eventid", eventId)
                    })
                })
            }.toString()
            val req = Request.Builder()
                .url("$BASE_URL/lib/ajax/service.php?sesskey=$sesskey&info=core_calendar_get_calendar_event_by_id")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("User-Agent", USER_AGENT)
                .header("Referer", MONTH_CALENDAR_URL)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                CoursesParser.parseCalendarEventDetailJson(resp.body?.string().orEmpty())
            }
        }.getOrNull()
    }

    private suspend fun resolveUnknownCalendarCourses(
        allDeadlines: MutableMap<String, CourseDeadline>,
        courseAssignments: List<Pair<CourseInfo, CourseActivityLink>>
    ) {
        if (courseAssignments.isEmpty()) return
        for ((key, deadline) in allDeadlines.toList()) {
            val needsCourse = deadline.courseName == "تقویم کورسز" || deadline.courseName == "درس نامشخص"
            if (!needsCourse && deadline.isSubmitted != null) continue

            val candidate = findMatchingCourseAssignment(deadline, courseAssignments) ?: continue

            val (course, assignLink) = candidate
            val submitted = deadline.isSubmitted ?: runCatching {
                val assignHtml = executeGetText(assignLink.url).second
                CoursesParser.parseAssignmentSubmissionStatus(assignHtml)
            }.getOrNull()

            allDeadlines[key] = deadline.copy(
                courseId = if (deadline.courseId <= 0) course.id else deadline.courseId,
                courseName = if (needsCourse) course.name else deadline.courseName,
                url = if (deadline.url.contains("/calendar/")) assignLink.url else deadline.url,
                isSubmitted = submitted
            )
        }
    }

    private suspend fun scanCourseReadOnly(
        course: CourseInfo,
        storage: CoursesStorage,
        forceRescanPdfs: Boolean,
        outDeadlines: MutableMap<String, CourseDeadline>,
        outAssignments: MutableList<Pair<CourseInfo, CourseActivityLink>>
    ) {
        val courseUrl = course.url.ifBlank { "$BASE_URL/course/view.php?id=${course.id}" }
        val (_, html) = executeGetText(courseUrl)
        val parsed = CoursesParser.parseCoursePage(html, course, BASE_URL)
        parsed.assignments.forEach { outAssignments.add(course to it) }

        for (d in parsed.inlineDeadlines) {
            outDeadlines.putIfAbsent(d.uniqueKey, d)
        }

        // Check announcements forum if present (read-only GET)
        for (forum in parsed.forums.take(2)) {
            runCatching {
                val (_, forumHtml) = executeGetText(forum.url)
                val discussions = CoursesParser.parseForumDiscussionLinks(forumHtml, BASE_URL)
                for ((topicTitle, discussUrl) in discussions.take(5)) {
                    val (_, discussHtml) = executeGetText(discussUrl)
                    val postText = CoursesParser.parseForumDiscussionText(discussHtml)
                    val extracted = CourseDeadlineExtractor.extractDeadlines(
                        rawText = "$topicTitle\n$postText",
                        courseId = course.id,
                        courseName = course.name,
                        itemTitle = topicTitle,
                        source = DeadlineSource.ANNOUNCEMENT,
                        url = discussUrl,
                        uniquePrefix = "FORUM_${course.id}_${discussUrl.hashCode()}"
                    )
                    for (d in extracted) {
                        outDeadlines.putIfAbsent(d.uniqueKey, d)
                    }
                }
            }
        }

        // Collect all non-lecture PDF resources directly + inside non-lecture course folders
        val pdfTargets = mutableListOf<Triple<String, String, String>>() // (cacheKey, title, url)
        for (res in parsed.resources) {
            if (shouldScanResource(res.title, res.url)) {
                pdfTargets.add(Triple("RES_${res.cmid}_${res.title.hashCode()}", res.title, res.url))
            }
        }
        for (folder in parsed.folders.take(4)) {
            if (!shouldScanResource(folder.title, folder.url)) continue
            runCatching {
                val (_, folderHtml) = executeGetText(folder.url)
                val pdfs = CoursesParser.parseFolderPdfLinks(folderHtml, BASE_URL)
                for ((fileName, fileUrl) in pdfs) {
                    if (shouldScanResource(fileName, fileUrl)) {
                        pdfTargets.add(Triple("FLD_${folder.cmid}_${fileName.hashCode()}", fileName, fileUrl))
                    }
                }
            }
        }

        for ((cacheKey, title, url) in pdfTargets) {
            val cached = if (!forceRescanPdfs) storage.hasParsedResource(cacheKey) else false
            if (cached) {
                val previous = storage.getDeadlinesByPrefix("${cacheKey}_")
                for (d in previous) {
                    outDeadlines.putIfAbsent(d.uniqueKey, d)
                }
                continue
            }

            runCatching {
                val pdfBytes = downloadPdfIfAllowed(title, url)
                if (pdfBytes != null) {
                    val text = pdfExtractor.extractText(pdfBytes)
                    val extracted = CourseDeadlineExtractor.extractDeadlines(
                        rawText = "$title\n$text",
                        courseId = course.id,
                        courseName = course.name,
                        itemTitle = title,
                        source = DeadlineSource.FILE_PDF,
                        url = url,
                        uniquePrefix = cacheKey
                    )
                    for (d in extracted) {
                        outDeadlines.putIfAbsent(d.uniqueKey, d)
                    }
                }
                storage.markResourceParsed(
                    resourceKey = cacheKey,
                    courseId = course.id,
                    title = title
                )
            }
        }
    }

    private fun downloadPdfIfAllowed(title: String, url: String): ByteArray? {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", USER_AGENT)
            .build()

        return httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            val contentDisposition = resp.header("Content-Disposition").orEmpty()
            val finalUrl = resp.request.url.toString().lowercase()
            val isPdf = contentType.contains("application/pdf") ||
                finalUrl.contains(".pdf") ||
                contentDisposition.contains(".pdf", ignoreCase = true)
            if (!isPdf) return null

            if (!shouldScanResource(title, "$finalUrl $contentDisposition")) return null

            val contentLength = resp.header("Content-Length")?.toLongOrNull() ?: -1L
            if (contentLength > MAX_PDF_BYTES) return null

            val bytes = resp.body?.bytes() ?: return null
            if (bytes.size > MAX_PDF_BYTES) return null
            bytes
        }
    }

    private fun executeGetText(url: String): Pair<String, String> {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", USER_AGENT)
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && resp.code !in 300..399) {
                throw IOException("HTTP ${resp.code} on $url")
            }
            finalUrl to body
        }
    }

    companion object {
        const val BASE_URL = "https://courses.aut.ac.ir"
        const val CAS_LOGIN_ENTRY_URL = "$BASE_URL/login/index.php?authCASattras=CASattras"
        const val DASHBOARD_URL = "$BASE_URL/my/"
        const val UPCOMING_CALENDAR_URL = "$BASE_URL/calendar/view.php?view=upcoming"
        const val MONTH_CALENDAR_URL = "$BASE_URL/calendar/view.php?view=month"

        private const val MAX_PDF_BYTES = 4 * 1024 * 1024 // 4 MB safety cap per PDF
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"

        private val NON_PDF_EXTENSIONS = listOf(
            ".mp4", ".mkv", ".avi", ".zip", ".rar", ".pptx", ".ppt", ".docx", ".xlsx", ".m", ".py", ".slx"
        )
        private val SOLUTION_TOKEN_REGEX = Regex(
            """(?:^|[^a-z0-9])(sol\d*|solutions?\d*|ans\d*|answer\d*|key)(?:$|[^a-z0-9])"""
        )
        private val ASSIGNMENT_TOKEN_REGEX = Regex(
            """(?:^|[^a-z0-9])(hw\d*|homework\d*|assignment\d*|assgn\d*|quiz\d*|project\d*|proj\d*|lab\d*)(?:$|[^a-z0-9])"""
        )
        private val LECTURE_TOKEN_REGEX = Regex(
            """(?:^|[^a-z0-9])(lec\d*|lecture\d*|lectures|slides?\d*|ch\d*|chapter\d*|note\d*|notes\d*|handout\d*|syllabus|book\d*|textbook|sheet\d*|session\d*)(?:$|[^a-z0-9])"""
        )

        fun shouldScanResource(title: String, url: String): Boolean {
            val combined = CourseDeadlineExtractor.normalizePersian("$title $url").lowercase()
            if (NON_PDF_EXTENSIONS.any { combined.contains(it) }) return false

            val isSolution = SOLUTION_TOKEN_REGEX.containsMatchIn(combined) ||
                listOf("حل تمرین", "پاسخنامه", "پاسخ تمرین").any { combined.contains(it) }
            if (isSolution) return false

            val explicitAssignment = ASSIGNMENT_TOKEN_REGEX.containsMatchIn(combined) ||
                listOf("تمرین", "تکلیف", "کوییز", "کویز", "گزارش کار", "گزارش", "پروژه")
                    .any { combined.contains(it) }
            if (explicitAssignment) return true

            val isLectureOrSyllabus = LECTURE_TOKEN_REGEX.containsMatchIn(combined) ||
                listOf(
                    "جزوه", "اسلاید", "لکچر", "درسنامه", "کتاب",
                    "فصل", "جلسه", "اطلاعات درس", "طرح درس", "ویدئو", "فیلم"
                ).any { combined.contains(it) }
            return !isLectureOrSyllabus
        }

        fun normalizeAssignmentEventTitle(raw: String): String =
            CourseDeadlineExtractor.normalizePersian(raw)
                .removeSuffix("is due")
                .removeSuffix("سر رسیده است")
                .removeSuffix("سر رسید")
                .removeSuffix("سررسید")
                .trim()

        fun findMatchingCourseAssignment(
            deadline: CourseDeadline,
            courseAssignments: List<Pair<CourseInfo, CourseActivityLink>>
        ): Pair<CourseInfo, CourseActivityLink>? {
            if (courseAssignments.isEmpty()) return null
            val cleanCalTitle = normalizeAssignmentEventTitle(deadline.title)
            if (cleanCalTitle.isBlank()) return null

            val scoped = if (deadline.courseId > 0) {
                courseAssignments.filter { it.first.id == deadline.courseId }.ifEmpty { courseAssignments }
            } else {
                courseAssignments
            }

            val exact = scoped.filter { (_, link) ->
                normalizeAssignmentEventTitle(link.title) == cleanCalTitle
            }
            if (exact.distinctBy { it.first.id }.size == 1 && exact.distinctBy { it.second.url }.size == 1) {
                return exact.first()
            }

            val prefix = scoped.filter { (_, link) ->
                val cleanAssign = normalizeAssignmentEventTitle(link.title)
                cleanAssign.isNotBlank() && cleanCalTitle.startsWith("$cleanAssign ")
            }
            if (prefix.distinctBy { it.first.id }.size == 1 && prefix.distinctBy { it.second.url }.size == 1) {
                return prefix.first()
            }

            val contains = scoped.filter { (_, link) ->
                val cleanAssign = normalizeAssignmentEventTitle(link.title)
                cleanAssign.isNotBlank() && cleanCalTitle.contains(cleanAssign)
            }
            return if (contains.distinctBy { it.first.id }.size == 1) contains.first() else null
        }
    }
}
