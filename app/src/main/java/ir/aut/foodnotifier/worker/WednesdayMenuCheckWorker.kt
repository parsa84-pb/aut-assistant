package ir.aut.foodnotifier.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ir.aut.foodnotifier.AutFoodApp
import java.time.ZonedDateTime

class WednesdayMenuCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as AutFoodApp
        val prefs = app.securePrefs
        if (!prefs.hasCredentials() || !prefs.wednesdayWatcherEnabled) {
            return Result.success()
        }

        val outcomeResult = runCatching {
            app.foodRepository.checkNextWeekMenusForWednesday()
        }

        val outcome = outcomeResult.getOrNull()
        if (outcome == null) {
            // Network or transient error: keep Wednesday 30-min cadence alive
            Schedulers.scheduleNextWednesdayAlarm(
                context = applicationContext,
                isCurrentCycleCompleted = false,
                now = ZonedDateTime.now()
            )
            return Result.success()
        }

        val weekLabel = outcome.weekStartJalali ?: "هفته بعد"
        for (cafeteria in outcome.newlyNotifiedCafeterias) {
            NotificationHelper.showCafeteriaMenuPublishedNotification(
                context = applicationContext,
                cafeteria = cafeteria,
                weekStartJalali = weekLabel
            )
        }

        if (outcome.allPublished && outcome.newlyNotifiedCafeterias.isNotEmpty()) {
            NotificationHelper.showAllCafeteriasPublishedNotification(
                context = applicationContext,
                weekStartJalali = weekLabel,
                totalCount = outcome.totalCafeterias
            )
        }

        Schedulers.scheduleNextWednesdayAlarm(
            context = applicationContext,
            isCurrentCycleCompleted = outcome.allPublished,
            now = ZonedDateTime.now()
        )
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "aut_wednesday_menu_check"

        fun enqueueNow(context: Context, requireNetwork: Boolean = true) {
            val builder = OneTimeWorkRequestBuilder<WednesdayMenuCheckWorker>()
            if (requireNetwork) {
                builder.setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
            }
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                builder.build()
            )
        }
    }
}
