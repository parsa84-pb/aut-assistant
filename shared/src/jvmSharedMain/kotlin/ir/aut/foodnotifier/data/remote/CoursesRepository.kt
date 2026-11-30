package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.local.CoursesStorage
import ir.aut.foodnotifier.data.local.PreferencesStore
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.ManualEvent
import ir.aut.foodnotifier.util.JalaliCalendar
import kotlinx.coroutines.flow.Flow

class CoursesRepository(
    private val storage: CoursesStorage,
    private val prefs: PreferencesStore,
    private val client: CoursesClient
) {
    fun observeAllDeadlines(): Flow<List<CourseDeadline>> = storage.observeAllDeadlines()

    fun observeManualEvents(): Flow<List<ManualEvent>> = storage.observeAllManualEvents()

    suspend fun addManualEvent(
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        storage.insertManualEvent(
            title = title.trim(),
            jalaliDate = JalaliCalendar.toAsciiDigits(jalaliDate.trim()),
            timeText = JalaliCalendar.toAsciiDigits(timeText.trim()),
            description = description.trim()
        )
    }

    suspend fun updateManualEvent(
        id: Long,
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        storage.updateManualEvent(
            id = id,
            title = title.trim(),
            jalaliDate = JalaliCalendar.toAsciiDigits(jalaliDate.trim()),
            timeText = JalaliCalendar.toAsciiDigits(timeText.trim()),
            description = description.trim()
        )
    }

    suspend fun deleteManualEvent(id: Long) {
        storage.deleteManualEvent(id)
    }

    suspend fun getManualEventsForDate(jalaliDate: String): List<ManualEvent> =
        storage.getManualEventsForDate(jalaliDate)

    suspend fun syncCoursesDeadlines(forceRescanPdfs: Boolean = false): CoursesSyncResult {
        val username = prefs.username
        val password = prefs.password
        check(username.isNotBlank() && password.isNotBlank()) {
            "اطلاعات ورود ثبت نشده است."
        }

        val res = client.fetchDeadlinesReadOnly(
            username = username,
            password = password,
            storage = storage,
            forceRescanPdfs = forceRescanPdfs
        )

        storage.replaceAllDeadlines(res.deadlines)
        prefs.lastCoursesSyncEpochMillis = System.currentTimeMillis()
        val coursesFa = JalaliCalendar.toPersianDigits(res.coursesCount.toString())
        val deadlinesFa = JalaliCalendar.toPersianDigits(res.deadlines.size.toString())
        prefs.lastCoursesStatusText = "$coursesFa درس · $deadlinesFa ددلاین یافت شد"
        return res
    }

    suspend fun getDeadlinesForDate(jalaliDate: String): List<CourseDeadline> =
        storage.getDeadlinesForDate(jalaliDate)

    suspend fun clearAll() {
        client.clearSession()
        storage.clearAllCoursesData()
    }
}
