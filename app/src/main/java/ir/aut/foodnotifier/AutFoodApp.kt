package ir.aut.foodnotifier

import android.app.Application
import android.content.Intent
import androidx.core.net.toUri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import ir.aut.foodnotifier.data.local.AndroidCoursesStorage
import ir.aut.foodnotifier.data.local.AndroidFoodStorage
import ir.aut.foodnotifier.data.local.AppBuildInfo
import ir.aut.foodnotifier.data.local.AppDatabase
import ir.aut.foodnotifier.data.local.PdfTextExtractor
import ir.aut.foodnotifier.data.local.PlatformBridge
import ir.aut.foodnotifier.data.local.PlatformTarget
import ir.aut.foodnotifier.data.local.SecurePrefs
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveExecutionReport
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.remote.AutFoodClient
import ir.aut.foodnotifier.data.remote.CoursesClient
import ir.aut.foodnotifier.data.remote.CoursesRepository
import ir.aut.foodnotifier.data.remote.FoodRepository
import ir.aut.foodnotifier.worker.NotificationHelper
import ir.aut.foodnotifier.worker.Schedulers
import java.io.ByteArrayInputStream

class AutFoodApp : Application() {

    val securePrefs: SecurePrefs by lazy { SecurePrefs(this) }
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val foodStorage: AndroidFoodStorage by lazy { AndroidFoodStorage(database.foodDao()) }
    val coursesStorage: AndroidCoursesStorage by lazy {
        AndroidCoursesStorage(database.courseDeadlineDao(), database.manualEventDao())
    }
    val autFoodClient: AutFoodClient by lazy { AutFoodClient() }
    val pdfExtractor: PdfTextExtractor by lazy {
        PdfTextExtractor { pdfBytes ->
            ByteArrayInputStream(pdfBytes).use { input ->
                PDDocument.load(input).use { doc ->
                    val stripper = PDFTextStripper().apply {
                        sortByPosition = true
                        startPage = 1
                        endPage = minOf(doc.numberOfPages, 6)
                    }
                    stripper.getText(doc)
                }
            }
        }
    }
    val coursesClient: CoursesClient by lazy { CoursesClient(pdfExtractor) }

    val foodRepository: FoodRepository by lazy {
        FoodRepository(
            storage = foodStorage,
            prefs = securePrefs,
            client = autFoodClient
        )
    }

    val coursesRepository: CoursesRepository by lazy {
        CoursesRepository(
            storage = coursesStorage,
            prefs = securePrefs,
            client = coursesClient
        )
    }

    val platformBridge: PlatformBridge by lazy {
        object : PlatformBridge {
            override val buildInfo = AppBuildInfo(
                versionName = BuildConfig.VERSION_NAME,
                versionCode = BuildConfig.VERSION_CODE,
                platformTarget = PlatformTarget.ANDROID
            )

            override fun openExternalUrl(url: String) {
                val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(intent)
            }

            override fun rescheduleAlarms() {
                Schedulers.scheduleAll(this@AutFoodApp, securePrefs)
            }

            override fun cancelAllAlarms() {
                Schedulers.cancelAll(this@AutFoodApp)
            }

            override fun showDailyReservedNotification(jalaliDate: String, reservedFoods: List<FoodItem>) {
                NotificationHelper.showDailyReservedNotification(this@AutFoodApp, jalaliDate, reservedFoods)
            }

            override fun showDailyEmptyNotification(jalaliDate: String) {
                NotificationHelper.showDailyEmptyNotification(this@AutFoodApp, jalaliDate)
            }

            override fun showDeadlineReminderNotification(
                todayDeadlines: List<CourseDeadline>,
                tomorrowDeadlines: List<CourseDeadline>
            ) {
                NotificationHelper.showDeadlineReminderNotification(
                    this@AutFoodApp,
                    todayDeadlines,
                    tomorrowDeadlines
                )
            }

            override fun showCafeteriaPublishedNotification(cafeteria: Cafeteria, weekStartJalali: String) {
                NotificationHelper.showCafeteriaMenuPublishedNotification(
                    this@AutFoodApp,
                    cafeteria,
                    weekStartJalali
                )
            }

            override fun showAllCafeteriasPublishedNotification(weekStartJalali: String, totalCount: Int) {
                NotificationHelper.showAllCafeteriasPublishedNotification(
                    this@AutFoodApp,
                    weekStartJalali,
                    totalCount
                )
            }

            override fun showAutoReserveReportNotification(report: AutoReserveExecutionReport) {
                NotificationHelper.showAutoReserveReportNotification(this@AutFoodApp, report)
            }

            override fun showOneTapAutoReserveNotification(candidates: List<AutoReserveCandidate>) {
                NotificationHelper.showOneTapAutoReserveNotification(this@AutFoodApp, candidates)
            }

            override fun cancelOneTapAutoReserveNotification() {
                NotificationHelper.cancelOneTapAutoReserveNotification(this@AutFoodApp)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        NotificationHelper.createNotificationChannels(this)
        Schedulers.scheduleAll(this, securePrefs)
    }
}
