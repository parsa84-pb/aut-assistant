package ir.aut.foodnotifier.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ir.aut.foodnotifier.R
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveExecutionReport
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.ui.MainActivity
import ir.aut.foodnotifier.util.JalaliCalendar

object NotificationHelper {

    const val CHANNEL_DAILY_RESERVED = "daily_reserved_food"
    const val CHANNEL_WEDNESDAY_MENU = "wednesday_menu_published"
    const val CHANNEL_COURSE_DEADLINES = "course_deadlines"
    const val CHANNEL_AUTO_RESERVE = "auto_reserve_results"

    private const val DAILY_NOTIFICATION_ID = 10001
    private const val DEADLINE_NOTIFICATION_ID = 30001
    private const val WEDNESDAY_BASE_NOTIFICATION_ID = 20000
    private const val WEDNESDAY_COMPLETE_NOTIFICATION_ID = 29999
    private const val AUTO_RESERVE_REPORT_NOTIFICATION_ID = 40001
    private const val AUTO_RESERVE_ONETAP_NOTIFICATION_ID = 40002
    private const val ONE_TAP_ACTION_REQUEST_CODE = 5099

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val dailyChannel = NotificationChannel(
            CHANNEL_DAILY_RESERVED,
            "یادآور غذای رزرو شده روزانه",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "نمایش غذای رزرو شده امروز در سلف دانشگاه"
        }

        val wednesdayChannel = NotificationChannel(
            CHANNEL_WEDNESDAY_MENU,
            "اطلاع‌رسانی منوی هفته بعد سلف‌ها",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "هشدار فوری چهارشنبه‌ها به محض انتشار لیست غذای هفته بعد هر سلف"
        }

        val deadlineChannel = NotificationChannel(
            CHANNEL_COURSE_DEADLINES,
            "یادآور ددلاین‌های کورسز",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "یادآور ددلاین تمرین‌ها و آزمون‌های کورسز از یک روز قبل"
        }

        val autoReserveChannel = NotificationChannel(
            CHANNEL_AUTO_RESERVE,
            "رزرو خودکار و یک‌لمس",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "گزارش رزروهای خودکار و اعلان یک‌لمس رزرو سبد هفته بعد"
        }

        manager.createNotificationChannel(dailyChannel)
        manager.createNotificationChannel(wednesdayChannel)
        manager.createNotificationChannel(deadlineChannel)
        manager.createNotificationChannel(autoReserveChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showDailyReservedNotification(
        context: Context,
        jalaliDate: String,
        reservedFoods: List<FoodItem>
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val dateFa = JalaliCalendar.toPersianDigits(jalaliDate)
        val lines = reservedFoods.map { food ->
            "${food.mealName}: ${food.name} (${food.cafeteriaName})"
        }
        val shortSummary = if (lines.size == 1) {
            lines.first()
        } else {
            "${JalaliCalendar.toPersianDigits(lines.size.toString())} وعده برای امروز رزرو کرده‌اید"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_RESERVED)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle("غذای امروز ($dateFa)")
            .setContentText(shortSummary)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n"))
            )
            .setContentIntent(createMainPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(DAILY_NOTIFICATION_ID, notification)
    }

    fun showDailyEmptyNotification(context: Context, jalaliDate: String) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val dateFa = JalaliCalendar.toPersianDigits(jalaliDate)
        val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_RESERVED)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle("غذای امروز ($dateFa)")
            .setContentText("امروز هیچ غذایی در سلف‌ها رزرو نکرده‌اید.")
            .setContentIntent(createMainPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(DAILY_NOTIFICATION_ID, notification)
    }

    fun showCafeteriaMenuPublishedNotification(
        context: Context,
        cafeteria: Cafeteria,
        weekStartJalali: String
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val weekFa = JalaliCalendar.toPersianDigits(weekStartJalali)
        val text = "سلف «${cafeteria.name}» لیست غذای هفته بعد ($weekFa) رو منتشر کرد!"

        val notification = NotificationCompat.Builder(context, CHANNEL_WEDNESDAY_MENU)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle("لیست غذای هفته بعد اومد!")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(createMainPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(
            WEDNESDAY_BASE_NOTIFICATION_ID + cafeteria.id,
            notification
        )
    }

    fun showAllCafeteriasPublishedNotification(
        context: Context,
        weekStartJalali: String,
        totalCount: Int
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val weekFa = JalaliCalendar.toPersianDigits(weekStartJalali)
        val countFa = JalaliCalendar.toPersianDigits(totalCount.toString())
        val text = "لیست غذای هفته $weekFa برای هر $countFa سلف منتشر شد. بررسی نیم‌ساعته این هفته متوقف شد."

        val notification = NotificationCompat.Builder(context, CHANNEL_WEDNESDAY_MENU)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle("همه سلف‌ها منتشر شدند")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(createMainPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        NotificationManagerCompat.from(context).notify(
            WEDNESDAY_COMPLETE_NOTIFICATION_ID,
            notification
        )
    }

    fun showDeadlineReminderNotification(
        context: Context,
        todayDeadlines: List<CourseDeadline>,
        tomorrowDeadlines: List<CourseDeadline>
    ) {
        val pendingToday = todayDeadlines.filter { it.isSubmitted != true }
        val pendingTomorrow = tomorrowDeadlines.filter { it.isSubmitted != true }
        if (pendingToday.isEmpty() && pendingTomorrow.isEmpty()) return
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val lines = buildList {
            for (d in pendingToday) {
                val timePart = if (d.timeText.isNotBlank()) " (${JalaliCalendar.toPersianDigits(d.timeText)})" else ""
                add("امروز: ${d.title} - ${d.courseName}$timePart")
            }
            for (d in pendingTomorrow) {
                val timePart = if (d.timeText.isNotBlank()) " (${JalaliCalendar.toPersianDigits(d.timeText)})" else ""
                add("فردا: ${d.title} - ${d.courseName}$timePart")
            }
        }

        val title = when {
            pendingToday.isNotEmpty() && pendingTomorrow.isNotEmpty() ->
                "یادآور ددلاین‌های امروز و فردا"
            pendingToday.isNotEmpty() ->
                "ددلاین امروز (${JalaliCalendar.toPersianDigits(pendingToday.size.toString())} مورد)"
            else ->
                "ددلاین فردا (${JalaliCalendar.toPersianDigits(pendingTomorrow.size.toString())} مورد)"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_COURSE_DEADLINES)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle(title)
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(createMainPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(DEADLINE_NOTIFICATION_ID, notification)
    }

    fun showAutoReserveReportNotification(
        context: Context,
        report: AutoReserveExecutionReport
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val reservedLines = report.reservedItems.map { cand ->
            val dateFa = JalaliCalendar.toPersianDigits(cand.item.jalaliDate)
            val pricePart = if (cand.item.priceRial > 0L) " (${cand.item.priceFormatted})" else ""
            "✓ $dateFa | ${cand.item.mealName}: ${cand.item.name} - ${cand.item.cafeteriaName}$pricePart"
        }
        val errorLines = report.skippedOrFailed.map { "✗ $it" }
        val creditLine = if (report.remainingCreditText.isNotBlank()) {
            listOf("اعتبار فعلی: ${report.remainingCreditText}")
        } else {
            emptyList()
        }
        val allLines = reservedLines + errorLines + creditLine
        if (allLines.isEmpty()) return

        val countFa = JalaliCalendar.toPersianDigits(report.reservedItems.size.toString())
        val title = if (report.reservedItems.isNotEmpty()) {
            "رزرو خودکار انجام شد ($countFa مورد)"
        } else {
            "گزارش رزرو خودکار"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_AUTO_RESERVE)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle(title)
            .setContentText(allLines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(allLines.joinToString("\n")))
            .setContentIntent(createMainPendingIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(
            AUTO_RESERVE_REPORT_NOTIFICATION_ID,
            notification
        )
    }

    fun showOneTapAutoReserveNotification(
        context: Context,
        candidates: List<AutoReserveCandidate>
    ) {
        if (candidates.isEmpty() || !hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val countFa = JalaliCalendar.toPersianDigits(candidates.size.toString())
        val lines = candidates.take(8).map { cand ->
            val dateFa = JalaliCalendar.toPersianDigits(cand.item.jalaliDate)
            "• $dateFa | ${cand.item.mealName}: ${cand.item.name} (${cand.item.cafeteriaName})"
        }.toMutableList()
        if (candidates.size > 8) {
            val extraFa = JalaliCalendar.toPersianDigits((candidates.size - 8).toString())
            lines.add("و $extraFa مورد دیگر...")
        }

        val oneTapIntent = Intent(context, AlarmTriggerReceiver::class.java).apply {
            action = Schedulers.ACTION_EXECUTE_ONE_TAP
        }
        val oneTapPendingIntent = PendingIntent.getBroadcast(
            context,
            ONE_TAP_ACTION_REQUEST_CODE,
            oneTapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_AUTO_RESERVE)
            .setSmallIcon(R.drawable.ic_food_notification)
            .setContentTitle("سبد یک‌لمس هفته بعد آماده است ($countFa مورد)")
            .setContentText("برای ثبت هم‌زمان طبق اولویت، دکمه زیر را لمس کنید.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(lines.joinToString("\n")))
            .setContentIntent(createMainPendingIntent(context))
            .addAction(
                R.drawable.ic_food_notification,
                "رزرو خودکار الان",
                oneTapPendingIntent
            )
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context).notify(
            AUTO_RESERVE_ONETAP_NOTIFICATION_ID,
            notification
        )
    }

    fun cancelOneTapAutoReserveNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(AUTO_RESERVE_ONETAP_NOTIFICATION_ID)
    }

    private fun createMainPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
