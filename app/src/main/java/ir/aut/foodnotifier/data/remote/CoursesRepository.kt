package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.local.AppDatabase
import ir.aut.foodnotifier.data.local.CourseDeadlineEntity
import ir.aut.foodnotifier.data.local.ManualEventEntity
import ir.aut.foodnotifier.data.local.SecurePrefs
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.ManualEvent
import ir.aut.foodnotifier.util.JalaliCalendar
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CoursesRepository(
    private val database: AppDatabase,
    private val prefs: SecurePrefs,
    private val client: CoursesClient
) {
    private val dao = database.courseDeadlineDao()
    private val manualDao = database.manualEventDao()

    fun observeAllDeadlines(): Flow<List<CourseDeadline>> =
        dao.observeAllDeadlines().map { list -> list.map { it.toDomain() } }

    fun observeManualEvents(): Flow<List<ManualEvent>> =
        manualDao.observeAllManualEvents().map { list -> list.map { it.toDomain() } }

    suspend fun addManualEvent(
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        manualDao.insertEvent(
            ManualEventEntity(
                title = title.trim(),
                jalaliDate = JalaliCalendar.toAsciiDigits(jalaliDate.trim()),
                timeText = JalaliCalendar.toAsciiDigits(timeText.trim()),
                description = description.trim()
            )
        )
    }

    suspend fun deleteManualEvent(id: Long) {
        manualDao.deleteEvent(id)
    }

    suspend fun getManualEventsForDate(jalaliDate: String): List<ManualEvent> =
        manualDao.getManualEventsForDate(jalaliDate).map { it.toDomain() }

    suspend fun syncCoursesDeadlines(forceRescanPdfs: Boolean = false): CoursesSyncResult {
        val username = prefs.username
        val password = prefs.password
        check(username.isNotBlank() && password.isNotBlank()) {
            "اطلاعات ورود ثبت نشده است."
        }

        val res = client.fetchDeadlinesReadOnly(
            username = username,
            password = password,
            dao = dao,
            forceRescanPdfs = forceRescanPdfs
        )

        dao.replaceAllDeadlines(res.deadlines.map(CourseDeadlineEntity::fromDomain))
        prefs.lastCoursesSyncEpochMillis = System.currentTimeMillis()
        val coursesFa = JalaliCalendar.toPersianDigits(res.coursesCount.toString())
        val deadlinesFa = JalaliCalendar.toPersianDigits(res.deadlines.size.toString())
        prefs.lastCoursesStatusText = "$coursesFa درس · $deadlinesFa ددلاین یافت شد"
        return res
    }

    suspend fun getDeadlinesForDate(jalaliDate: String): List<CourseDeadline> =
        dao.getDeadlinesForDate(jalaliDate).map { it.toDomain() }

    suspend fun clearAll() {
        client.clearSession()
        dao.clearAllDeadlines()
        dao.clearParsedResources()
        manualDao.clearAll()
    }
}
