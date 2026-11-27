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

class AutoReserveOneTapWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as AutFoodApp
        if (!app.securePrefs.hasCredentials()) return Result.success()

        NotificationHelper.cancelOneTapAutoReserveNotification(applicationContext)
        val report = runCatching {
            app.foodRepository.executePendingOneTap()
        }.getOrNull()

        if (report != null && (report.reservedItems.isNotEmpty() || report.skippedOrFailed.isNotEmpty())) {
            NotificationHelper.showAutoReserveReportNotification(applicationContext, report)
        }
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "aut_auto_reserve_one_tap"

        fun enqueueNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<AutoReserveOneTapWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }
}
