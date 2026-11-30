package ir.aut.foodnotifier.data.local

import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.data.model.AppThemePalette
import ir.aut.foodnotifier.data.model.AutoCheckWindow
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveExecutionReport
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CafeteriaSummary
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.FoodAutoReserveConfig
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.ManualEvent
import ir.aut.foodnotifier.data.model.SportAutoReserveConfig
import kotlinx.coroutines.flow.Flow

enum class PlatformTarget(val labelFa: String) {
    ANDROID("اندروید"),
    WINDOWS("ویندوز"),
    LINUX("لینوکس"),
    MACOS("مک‌اواس")
}

data class AppBuildInfo(
    val versionName: String,
    val versionCode: Int,
    val platformTarget: PlatformTarget
)

interface PreferencesStore {
    var username: String
    var password: String
    var gender: Gender?
    var userFullName: String
    var userCredit: String
    var excludedFacilityKeys: Set<String>
    fun isFacilityExcluded(personGroupId: Int, cafeteriaId: Int): Boolean

    var dailyNotificationEnabled: Boolean
    var dailyNotifyWhenEmpty: Boolean
    var dailyNotificationHour: Int
    var dailyNotificationMinute: Int
    var wednesdayWatcherEnabled: Boolean
    var wednesdayCheckIntervalMinutes: Int
    var autoCheckWindows: List<AutoCheckWindow>
    var themeMode: AppThemeMode
    var themePalette: AppThemePalette
    var coursesSyncEnabled: Boolean
    var lastCoursesSyncEpochMillis: Long
    var lastCoursesStatusText: String
    var lastSyncEpochMillis: Long
    var lastWednesdayCheckEpochMillis: Long
    var lastWednesdayStatusText: String
    var lastSeenChangelogVersionCode: Int
    var lastAutoReserveReportText: String
    var manualCancelledSlots: Set<String>
    var foodAutoReserveConfig: FoodAutoReserveConfig
    var sportAutoReserveConfig: SportAutoReserveConfig
    var breakfastAutoReserveConfig: BreakfastAutoReserveConfig
    var pendingOneTapUniqueKeys: List<String>

    fun hasCredentials(): Boolean
    fun getNotifiedCafeteriasForWeek(weekStartJalali: String): Set<Int>
    fun markCafeteriaNotifiedForWeek(weekStartJalali: String, cafeteriaId: Int)
    fun isWeekCompleted(weekStartJalali: String): Boolean
    fun markWeekCompleted(weekStartJalali: String)
    fun getNotifiedDeadlinesForDay(dayJalali: String): Set<String>
    fun markDeadlinesNotifiedForDay(dayJalali: String, deadlineKeys: Collection<String>)
    fun recordManualCancellation(slotKey: String)
    fun clearManualCancellation(slotKey: String)
    fun clearAllUserData()
}

interface FoodStorage {
    fun observeCafeterias(): Flow<List<CafeteriaSummary>>
    suspend fun getCafeterias(): List<CafeteriaSummary>
    suspend fun upsertCafeterias(items: List<CafeteriaSummary>)
    suspend fun replaceCafeterias(items: List<CafeteriaSummary>)

    fun observeAllFoods(): Flow<List<FoodItem>>
    suspend fun getAllFoods(): List<FoodItem>
    suspend fun getFoodsByUniqueKeys(keys: List<String>): List<FoodItem>
    suspend fun getReservedFoodsForDate(jalaliDate: String): List<FoodItem>
    suspend fun replaceDatesFoods(dates: List<String>, items: List<FoodItem>)
    suspend fun replaceCafeteriaDatesFoods(
        cafeteriaId: Int,
        personGroupId: Int,
        dates: List<String>,
        items: List<FoodItem>
    )
    suspend fun clearAllFoods()
}

interface CoursesStorage {
    fun observeAllDeadlines(): Flow<List<CourseDeadline>>
    suspend fun getDeadlinesForDate(jalaliDate: String): List<CourseDeadline>
    suspend fun getDeadlinesByPrefix(prefix: String): List<CourseDeadline>
    suspend fun replaceAllDeadlines(items: List<CourseDeadline>)

    suspend fun hasParsedResource(resourceKey: String): Boolean
    suspend fun markResourceParsed(resourceKey: String, courseId: Int, title: String)

    fun observeAllManualEvents(): Flow<List<ManualEvent>>
    suspend fun getManualEventsForDate(jalaliDate: String): List<ManualEvent>
    suspend fun insertManualEvent(
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ): Long
    suspend fun updateManualEvent(
        id: Long,
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    )
    suspend fun deleteManualEvent(id: Long)
    suspend fun clearAllCoursesData()
}

fun interface PdfTextExtractor {
    fun extractText(pdfBytes: ByteArray): String
}

interface PlatformBridge {
    val buildInfo: AppBuildInfo
    val supportsInAppUpdate: Boolean get() = false
    fun openExternalUrl(url: String)
    suspend fun downloadAndInstallUpdate(
        release: ir.aut.foodnotifier.data.remote.AppReleaseInfo,
        onProgressText: (String) -> Unit
    ): Result<Unit> = Result.failure(UnsupportedOperationException("آپدیت درون‌برنامه‌ای در این پلتفرم پشتیبانی نمی‌شود."))
    fun rescheduleAlarms()
    fun cancelAllAlarms()
    fun showDailyReservedNotification(jalaliDate: String, reservedFoods: List<FoodItem>)
    fun showDailyEmptyNotification(jalaliDate: String)
    fun showDeadlineReminderNotification(
        todayDeadlines: List<CourseDeadline>,
        tomorrowDeadlines: List<CourseDeadline>
    )
    fun showCafeteriaPublishedNotification(cafeteria: Cafeteria, weekStartJalali: String)
    fun showAllCafeteriasPublishedNotification(weekStartJalali: String, totalCount: Int)
    fun showAutoReserveReportNotification(report: AutoReserveExecutionReport)
    fun showOneTapAutoReserveNotification(candidates: List<AutoReserveCandidate>)
    fun cancelOneTapAutoReserveNotification()
}
