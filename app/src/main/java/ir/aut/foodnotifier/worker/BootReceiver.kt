package ir.aut.foodnotifier.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import ir.aut.foodnotifier.AutFoodApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            val app = context.applicationContext as AutFoodApp
            Schedulers.scheduleAll(context, app.securePrefs)
        }
    }
}
