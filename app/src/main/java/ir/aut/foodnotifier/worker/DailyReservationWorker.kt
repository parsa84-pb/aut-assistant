package ir.aut.foodnotifier.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ir.aut.foodnotifier.AutFoodApp
import ir.aut.foodnotifier.util.JalaliCalendar
import java.time.LocalDate

class DailyReservationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as AutFoodApp
        val prefs = app.securePrefs
        if (!prefs.hasCredentials() || !prefs.dailyNotificationEnabled) {
            return Result.success()
        }

        // Refresh from server when possible; fall back to Room cache if offline
        runCatching {
            app.foodRepository.syncAllWeeks()
        }
        if (prefs.coursesSyncEnabled) {
            runCatching {
                app.coursesRepository.syncCoursesDeadlines(forceRescanPdfs = false)
            }
        }

        val todayLocal = LocalDate.now()
        val todayJalali = JalaliCalendar.toJalali(todayLocal).formatSlashAscii()
        val tomorrowJalali = JalaliCalendar.toJalali(todayLocal.plusDays(1)).formatSlashAscii()

        val reservedToday = app.foodRepository.getReservedFoodsForDate(todayJalali)
        if (reservedToday.isNotEmpty()) {
            NotificationHelper.showDailyReservedNotification(
                context = applicationContext,
                jalaliDate = todayJalali,
                reservedFoods = reservedToday
            )
        } else if (prefs.dailyNotifyWhenEmpty) {
            NotificationHelper.showDailyEmptyNotification(
                context = applicationContext,
                jalaliDate = todayJalali
            )
        }

        if (prefs.coursesSyncEnabled || app.coursesRepository.getManualEventsForDate(todayJalali).isNotEmpty() ||
            app.coursesRepository.getManualEventsForDate(tomorrowJalali).isNotEmpty()
        ) {
            val todayCourseDeadlines = if (prefs.coursesSyncEnabled) {
                app.coursesRepository.getDeadlinesForDate(todayJalali)
            } else emptyList()
            val tomorrowCourseDeadlines = if (prefs.coursesSyncEnabled) {
                app.coursesRepository.getDeadlinesForDate(tomorrowJalali)
            } else emptyList()

            val todayManual = app.coursesRepository.getManualEventsForDate(todayJalali).map { ev ->
                ir.aut.foodnotifier.data.model.CourseDeadline(
                    uniqueKey = "MAN_${ev.id}",
                    courseId = 0,
                    courseName = "رویداد شخصی",
                    title = ev.title,
                    jalaliDate = ev.jalaliDate,
                    timeText = ev.timeText,
                    snippet = ev.description,
                    source = ir.aut.foodnotifier.data.model.DeadlineSource.ANNOUNCEMENT
                )
            }
            val tomorrowManual = app.coursesRepository.getManualEventsForDate(tomorrowJalali).map { ev ->
                ir.aut.foodnotifier.data.model.CourseDeadline(
                    uniqueKey = "MAN_${ev.id}",
                    courseId = 0,
                    courseName = "رویداد شخصی",
                    title = ev.title,
                    jalaliDate = ev.jalaliDate,
                    timeText = ev.timeText,
                    snippet = ev.description,
                    source = ir.aut.foodnotifier.data.model.DeadlineSource.ANNOUNCEMENT
                )
            }

            val todayCombined = todayCourseDeadlines + todayManual
            val tomorrowCombined = tomorrowCourseDeadlines + tomorrowManual
            val pending = (todayCombined + tomorrowCombined).filter { it.isSubmitted != true }
            if (pending.isNotEmpty()) {
                NotificationHelper.showDeadlineReminderNotification(
                    context = applicationContext,
                    todayDeadlines = todayCombined,
                    tomorrowDeadlines = tomorrowCombined
                )
                prefs.markDeadlinesNotifiedForDay(todayJalali, pending.map { it.uniqueKey })
            }
        }

        Schedulers.scheduleNextDailyAlarm(
            context = applicationContext,
            hour = prefs.dailyNotificationHour,
            minute = prefs.dailyNotificationMinute
        )
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "aut_daily_reserved_food_check"

        fun enqueueNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<DailyReservationWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
