package ir.aut.foodnotifier.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Schedulers.ACTION_DAILY_CHECK -> {
                DailyReservationWorker.enqueueNow(context)
            }
            Schedulers.ACTION_WEDNESDAY_CHECK -> {
                WednesdayMenuCheckWorker.enqueueNow(context, requireNetwork = true)
            }
            Schedulers.ACTION_EXECUTE_ONE_TAP -> {
                AutoReserveOneTapWorker.enqueueNow(context)
            }
        }
    }
}
