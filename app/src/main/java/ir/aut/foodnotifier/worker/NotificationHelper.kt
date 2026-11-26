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
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.ui.MainActivity
import ir.aut.foodnotifier.util.JalaliCalendar

object NotificationHelper {

    const val CHANNEL_DAILY_RESERVED = "daily_reserved_food"
    const val CHANNEL_WEDNESDAY_MENU = "wednesday_menu_published"
    const val CHANNEL_COURSE_DEADLINES = "course_deadlines"

    private const val DAILY_NOTIFICATION_ID = 10001
    private const val DEADLINE_NOTIFICATION_ID = 30001
    private const val WEDNESDAY_BASE_NOTIFICATION_ID = 20000
    private const val WEDNESDAY_COMPLETE_NOTIFICATION_ID = 29999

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

        manager.createNotificationChannel(dailyChannel)
        manager.createNotificationChannel(wednesdayChannel)
        manager.createNotificationChannel(deadlineChannel)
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
