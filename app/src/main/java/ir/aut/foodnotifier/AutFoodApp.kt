package ir.aut.foodnotifier

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import ir.aut.foodnotifier.data.local.AppDatabase
import ir.aut.foodnotifier.data.local.SecurePrefs
import ir.aut.foodnotifier.data.remote.AutFoodClient
import ir.aut.foodnotifier.data.remote.CoursesClient
import ir.aut.foodnotifier.data.remote.CoursesRepository
import ir.aut.foodnotifier.data.remote.FoodRepository
import ir.aut.foodnotifier.worker.NotificationHelper
import ir.aut.foodnotifier.worker.Schedulers

class AutFoodApp : Application() {

    val securePrefs: SecurePrefs by lazy { SecurePrefs(this) }
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val autFoodClient: AutFoodClient by lazy { AutFoodClient() }
    val coursesClient: CoursesClient by lazy { CoursesClient() }

    val foodRepository: FoodRepository by lazy {
        FoodRepository(
            database = database,
            prefs = securePrefs,
            client = autFoodClient
        )
    }

    val coursesRepository: CoursesRepository by lazy {
        CoursesRepository(
            database = database,
            prefs = securePrefs,
            client = coursesClient
        )
    }

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        NotificationHelper.createNotificationChannels(this)
        Schedulers.scheduleAll(this, securePrefs)
    }
}
