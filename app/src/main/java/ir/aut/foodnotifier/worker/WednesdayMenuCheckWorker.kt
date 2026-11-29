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
            // Network or transient error: keep polling cadence alive
            Schedulers.scheduleNextWednesdayAlarm(
                context = applicationContext,
                isCurrentCycleCompleted = false,
                now = ZonedDateTime.now(),
                windows = prefs.autoCheckWindows,
                intervalMinutes = prefs.wednesdayCheckIntervalMinutes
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

        val prevOneTapKeys = prefs.pendingOneTapUniqueKeys.toSet()
        val (autoReport, oneTapCandidates) = runCatching {
            app.foodRepository.evaluateAndExecuteAutoReserve(includeOneTapInCheck = true)
        }.getOrElse { null to emptyList() }

        if (autoReport != null && (autoReport.reservedItems.isNotEmpty() || autoReport.skippedOrFailed.isNotEmpty())) {
            NotificationHelper.showAutoReserveReportNotification(applicationContext, autoReport)
        }

        val newOneTapKeys = oneTapCandidates.map { it.item.uniqueKey }.toSet()
        if (oneTapCandidates.isNotEmpty() && newOneTapKeys != prevOneTapKeys) {
            NotificationHelper.showOneTapAutoReserveNotification(applicationContext, oneTapCandidates)
        }

        Schedulers.scheduleNextWednesdayAlarm(
            context = applicationContext,
            isCurrentCycleCompleted = outcome.allPublished,
            now = ZonedDateTime.now(),
            windows = prefs.autoCheckWindows,
            intervalMinutes = prefs.wednesdayCheckIntervalMinutes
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
