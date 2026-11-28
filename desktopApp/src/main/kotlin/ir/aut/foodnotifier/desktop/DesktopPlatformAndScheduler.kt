package ir.aut.foodnotifier.desktop

import androidx.compose.ui.window.Notification
import androidx.compose.ui.window.TrayState
import ir.aut.foodnotifier.data.local.AppBuildInfo
import ir.aut.foodnotifier.data.local.PdfTextExtractor
import ir.aut.foodnotifier.data.local.PlatformBridge
import ir.aut.foodnotifier.data.local.PlatformTarget
import ir.aut.foodnotifier.data.local.PreferencesStore
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveExecutionReport
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.remote.AppUpdateManager
import ir.aut.foodnotifier.data.remote.CoursesRepository
import ir.aut.foodnotifier.data.remote.FoodRepository
import ir.aut.foodnotifier.util.JalaliCalendar
import ir.aut.foodnotifier.util.ScheduleTiming
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.Desktop
import java.io.ByteArrayInputStream
import java.net.URI
import java.time.LocalDate
import java.time.ZonedDateTime

class DesktopPdfTextExtractor : PdfTextExtractor {
    override fun extractText(pdfBytes: ByteArray): String {
        return ByteArrayInputStream(pdfBytes).use { input ->
            PDDocument.load(input).use { doc ->
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    startPage = 1
                    endPage = minOf(doc.numberOfPages, 6)
                }
                stripper.getText(doc)
            }
        }
    }
}

class DesktopBackgroundScheduler(
    private val scope: CoroutineScope,
    private val prefs: PreferencesStore,
    private val foodRepository: FoodRepository,
    private val coursesRepository: CoursesRepository,
    private val bridge: PlatformBridge
) {
    private var nextDailyTriggerAt: Long = Long.MAX_VALUE
    private var nextWednesdayTriggerAt: Long = Long.MAX_VALUE
    private var loopJob: Job? = null

    fun start() {
        reschedule()
        if (loopJob?.isActive == true) return
        loopJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                delay(45_000L)
                if (!prefs.hasCredentials()) continue
                val nowMs = System.currentTimeMillis()
                val nowZoned = ZonedDateTime.now()

                if (prefs.dailyNotificationEnabled && nowMs >= nextDailyTriggerAt) {
                    runDailyCheck()
                    nextDailyTriggerAt = ScheduleTiming.computeNextDailyTriggerMillis(
                        nowZoned,
                        prefs.dailyNotificationHour,
                        prefs.dailyNotificationMinute
                    )
                }

                if (prefs.wednesdayWatcherEnabled && nowMs >= nextWednesdayTriggerAt) {
                    val completed = runWednesdayCheck()
                    nextWednesdayTriggerAt = ScheduleTiming.computeNextWednesdayTriggerMillis(
                        ZonedDateTime.now(),
                        isCurrentCycleCompleted = completed,
                        intervalMinutes = prefs.wednesdayCheckIntervalMinutes
                    )
                }
            }
        }
    }

    fun reschedule() {
        if (!prefs.hasCredentials()) {
            cancelAll()
            return
        }
        val now = ZonedDateTime.now()
        nextDailyTriggerAt = if (prefs.dailyNotificationEnabled) {
            ScheduleTiming.computeNextDailyTriggerMillis(
                now,
                prefs.dailyNotificationHour,
                prefs.dailyNotificationMinute
            )
        } else Long.MAX_VALUE

        nextWednesdayTriggerAt = if (prefs.wednesdayWatcherEnabled) {
            ScheduleTiming.computeNextWednesdayTriggerMillis(
                now,
                isCurrentCycleCompleted = false,
                intervalMinutes = prefs.wednesdayCheckIntervalMinutes
            )
        } else Long.MAX_VALUE
    }

    fun cancelAll() {
        nextDailyTriggerAt = Long.MAX_VALUE
        nextWednesdayTriggerAt = Long.MAX_VALUE
    }

    private suspend fun runDailyCheck() {
        runCatching { foodRepository.syncAllWeeks() }
        if (prefs.coursesSyncEnabled) {
            runCatching { coursesRepository.syncCoursesDeadlines(forceRescanPdfs = false) }
        }
        val today = LocalDate.now()
        val todayJalali = JalaliCalendar.toJalali(today).formatSlashAscii()
        val tomorrowJalali = JalaliCalendar.toJalali(today.plusDays(1)).formatSlashAscii()

        val reserved = foodRepository.getReservedFoodsForDate(todayJalali)
        if (reserved.isNotEmpty()) {
            bridge.showDailyReservedNotification(todayJalali, reserved)
        } else if (prefs.dailyNotifyWhenEmpty) {
            bridge.showDailyEmptyNotification(todayJalali)
        }

        val todayDeadlines = if (prefs.coursesSyncEnabled) {
            coursesRepository.getDeadlinesForDate(todayJalali)
        } else emptyList()
        val tomorrowDeadlines = if (prefs.coursesSyncEnabled) {
            coursesRepository.getDeadlinesForDate(tomorrowJalali)
        } else emptyList()
        val pending = (todayDeadlines + tomorrowDeadlines).filter { it.isSubmitted != true }
        if (pending.isNotEmpty()) {
            bridge.showDeadlineReminderNotification(todayDeadlines, tomorrowDeadlines)
            prefs.markDeadlinesNotifiedForDay(todayJalali, pending.map { it.uniqueKey })
        }
    }

    private suspend fun runWednesdayCheck(): Boolean {
        val outcome = runCatching { foodRepository.checkNextWeekMenusForWednesday() }.getOrNull()
            ?: return false

        val weekLabel = outcome.weekStartJalali ?: "هفته بعد"
        for (caf in outcome.newlyNotifiedCafeterias) {
            bridge.showCafeteriaPublishedNotification(caf, weekLabel)
        }
        if (outcome.allPublished && outcome.newlyNotifiedCafeterias.isNotEmpty()) {
            bridge.showAllCafeteriasPublishedNotification(weekLabel, outcome.totalCafeterias)
        }

        val prevOneTap = prefs.pendingOneTapUniqueKeys.toSet()
        val (autoReport, oneTapBatch) = runCatching {
            foodRepository.evaluateAndExecuteAutoReserve(includeOneTapInCheck = true)
        }.getOrElse { null to emptyList() }
        if (autoReport != null && (autoReport.reservedItems.isNotEmpty() || autoReport.skippedOrFailed.isNotEmpty())) {
            bridge.showAutoReserveReportNotification(autoReport)
        }
        if (oneTapBatch.isNotEmpty() && oneTapBatch.map { it.item.uniqueKey }.toSet() != prevOneTap) {
            bridge.showOneTapAutoReserveNotification(oneTapBatch)
        }
        return outcome.allPublished
    }
}

class DesktopPlatformBridge(
    private val trayState: TrayState,
    private val schedulerProvider: () -> DesktopBackgroundScheduler?
) : PlatformBridge {

    override val buildInfo = AppBuildInfo(
        versionName = "3.0.0",
        versionCode = 10,
        platformTarget = detectDesktopPlatform()
    )

    override fun openExternalUrl(url: String) {
        if (!AppUpdateManager.isAllowedGitHubUrl(url)) return
        runCatching {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI(url))
                return
            }
            val os = System.getProperty("os.name").lowercase()
            when {
                os.contains("mac") -> ProcessBuilder("open", url).start()
                else -> ProcessBuilder("xdg-open", url).start()
            }
        }
    }

    override fun rescheduleAlarms() {
        schedulerProvider()?.reschedule()
    }

    override fun cancelAllAlarms() {
        schedulerProvider()?.cancelAll()
    }

    override fun showDailyReservedNotification(jalaliDate: String, reservedFoods: List<FoodItem>) {
        val dateFa = JalaliCalendar.toPersianDigits(jalaliDate)
        val summary = reservedFoods.joinToString("\n") {
            "${it.mealName}: ${it.name} (${it.cafeteriaName})"
        }
        notifyDesktop("غذای امروز ($dateFa)", summary)
    }

    override fun showDailyEmptyNotification(jalaliDate: String) {
        val dateFa = JalaliCalendar.toPersianDigits(jalaliDate)
        notifyDesktop("غذای امروز ($dateFa)", "امروز هیچ غذایی در سلف‌ها رزرو نکرده‌اید.")
    }

    override fun showDeadlineReminderNotification(
        todayDeadlines: List<CourseDeadline>,
        tomorrowDeadlines: List<CourseDeadline>
    ) {
        val pendingToday = todayDeadlines.filter { it.isSubmitted != true }
        val pendingTomorrow = tomorrowDeadlines.filter { it.isSubmitted != true }
        if (pendingToday.isEmpty() && pendingTomorrow.isEmpty()) return
        val lines = buildList {
            pendingToday.forEach { add("امروز: ${it.title} - ${it.courseName}") }
            pendingTomorrow.forEach { add("فردا: ${it.title} - ${it.courseName}") }
        }
        notifyDesktop("یادآور ددلاین‌های کورسز", lines.joinToString("\n"))
    }

    override fun showCafeteriaPublishedNotification(cafeteria: Cafeteria, weekStartJalali: String) {
        val weekFa = JalaliCalendar.toPersianDigits(weekStartJalali)
        notifyDesktop(
            "لیست غذای هفته بعد اومد!",
            "سلف «${cafeteria.name}» لیست هفته $weekFa را منتشر کرد."
        )
    }

    override fun showAllCafeteriasPublishedNotification(weekStartJalali: String, totalCount: Int) {
        val weekFa = JalaliCalendar.toPersianDigits(weekStartJalali)
        notifyDesktop("همه سلف‌ها منتشر شدند", "برنامه هفته $weekFa برای همه سلف‌ها منتشر شد.")
    }

    override fun showAutoReserveReportNotification(report: AutoReserveExecutionReport) {
        val countFa = JalaliCalendar.toPersianDigits(report.reservedItems.size.toString())
        val lines = report.reservedItems.take(5).map {
            "${JalaliCalendar.toPersianDigits(it.item.jalaliDate)} | ${it.item.name}"
        }
        notifyDesktop("رزرو خودکار ($countFa مورد)", lines.joinToString("\n").ifBlank { "انجام شد" })
    }

    override fun showOneTapAutoReserveNotification(candidates: List<AutoReserveCandidate>) {
        if (candidates.isEmpty()) return
        val countFa = JalaliCalendar.toPersianDigits(candidates.size.toString())
        notifyDesktop(
            "سبد یک‌لمس آماده است ($countFa مورد)",
            "وارد تب «خودکار» شوید و با یک کلیک کل هفته را رزرو کنید."
        )
    }

    override fun cancelOneTapAutoReserveNotification() {
        // Handled cleanly inside the Desktop window banner
    }

    private fun notifyDesktop(title: String, message: String) {
        runCatching {
            trayState.sendNotification(Notification(title, message, Notification.Type.Info))
        }
    }

    companion object {
        fun detectDesktopPlatform(): PlatformTarget {
            val os = System.getProperty("os.name").lowercase()
            return when {
                os.contains("win") -> PlatformTarget.WINDOWS
                os.contains("mac") || os.contains("darwin") -> PlatformTarget.MACOS
                else -> PlatformTarget.LINUX
            }
        }
    }
}
