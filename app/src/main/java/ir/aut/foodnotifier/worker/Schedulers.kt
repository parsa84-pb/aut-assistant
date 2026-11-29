package ir.aut.foodnotifier.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ir.aut.foodnotifier.data.local.SecurePrefs
import ir.aut.foodnotifier.data.model.AutoCheckWindow
import ir.aut.foodnotifier.util.ScheduleTiming
import java.time.ZonedDateTime

object Schedulers {

    const val ACTION_DAILY_CHECK = "ir.aut.foodnotifier.ACTION_DAILY_CHECK"
    const val ACTION_WEDNESDAY_CHECK = "ir.aut.foodnotifier.ACTION_WEDNESDAY_CHECK"
    const val ACTION_EXECUTE_ONE_TAP = "ir.aut.foodnotifier.ACTION_EXECUTE_ONE_TAP"

    private const val DAILY_REQUEST_CODE = 5001
    private const val WEDNESDAY_REQUEST_CODE = 5002

    fun scheduleAll(context: Context, prefs: SecurePrefs) {
        if (!prefs.hasCredentials()) {
            cancelAll(context)
            return
        }
        if (prefs.dailyNotificationEnabled) {
            scheduleNextDailyAlarm(context, prefs.dailyNotificationHour, prefs.dailyNotificationMinute)
        } else {
            cancelAlarm(context, ACTION_DAILY_CHECK, DAILY_REQUEST_CODE)
        }

        if (prefs.wednesdayWatcherEnabled) {
            scheduleNextWednesdayAlarm(
                context = context,
                isCurrentCycleCompleted = false,
                windows = prefs.autoCheckWindows,
                intervalMinutes = prefs.wednesdayCheckIntervalMinutes
            )
        } else {
            cancelAlarm(context, ACTION_WEDNESDAY_CHECK, WEDNESDAY_REQUEST_CODE)
        }
    }

    fun scheduleNextDailyAlarm(context: Context, hour: Int, minute: Int) {
        val triggerAtMillis = computeNextDailyTriggerMillis(ZonedDateTime.now(), hour, minute)
        setAlarm(context, ACTION_DAILY_CHECK, DAILY_REQUEST_CODE, triggerAtMillis)
    }

    fun scheduleNextWednesdayAlarm(
        context: Context,
        isCurrentCycleCompleted: Boolean,
        now: ZonedDateTime = ZonedDateTime.now(),
        windows: List<AutoCheckWindow> = AutoCheckWindow.defaultWindows(),
        intervalMinutes: Int = 30
    ) {
        val triggerAtMillis = computeNextPollingTriggerMillis(now, isCurrentCycleCompleted, windows, intervalMinutes)
        setAlarm(context, ACTION_WEDNESDAY_CHECK, WEDNESDAY_REQUEST_CODE, triggerAtMillis)
    }

    fun cancelAll(context: Context) {
        cancelAlarm(context, ACTION_DAILY_CHECK, DAILY_REQUEST_CODE)
        cancelAlarm(context, ACTION_WEDNESDAY_CHECK, WEDNESDAY_REQUEST_CODE)
    }

    fun computeNextDailyTriggerMillis(
        now: ZonedDateTime,
        hour: Int,
        minute: Int
    ): Long = ScheduleTiming.computeNextDailyTriggerMillis(now, hour, minute)

    fun computeNextPollingTriggerMillis(
        now: ZonedDateTime,
        isCurrentCycleCompleted: Boolean,
        windows: List<AutoCheckWindow> = AutoCheckWindow.defaultWindows(),
        intervalMinutes: Int = 30
    ): Long = ScheduleTiming.computeNextPollingTriggerMillis(now, isCurrentCycleCompleted, windows, intervalMinutes)

    fun computeNextWednesdayTriggerMillis(
        now: ZonedDateTime,
        isCurrentCycleCompleted: Boolean,
        intervalMinutes: Int = 30
    ): Long = ScheduleTiming.computeNextWednesdayTriggerMillis(now, isCurrentCycleCompleted, intervalMinutes)

    private fun setAlarm(
        context: Context,
        action: String,
        requestCode: Int,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = createReceiverPendingIntent(context, action, requestCode)

        val canUseExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canUseExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAlarm(context: Context, action: String, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(createReceiverPendingIntent(context, action, requestCode))
    }

    private fun createReceiverPendingIntent(
        context: Context,
        action: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
