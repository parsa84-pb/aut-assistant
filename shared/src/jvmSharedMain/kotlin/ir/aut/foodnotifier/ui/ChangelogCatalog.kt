package ir.aut.foodnotifier.ui

import ir.aut.foodnotifier.data.local.AppBuildInfo

data class ChangelogReleaseEntry(
    val versionCode: Int,
    val versionName: String,
    val titleFa: String,
    val itemsFa: List<String>
)

object ChangelogCatalog {
    fun latest(buildInfo: AppBuildInfo): ChangelogReleaseEntry = ChangelogReleaseEntry(
        versionCode = buildInfo.versionCode,
        versionName = buildInfo.versionName,
        titleFa = "تغییرات جدید در نسخه ۲.۵.۰ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "معماری یکپارچه Multiplatform (:shared) و انتشار هم‌زمان نسخه رسمی دسکتاپ برای ویندوز، لینوکس و مک در کنار اندروید.",
            "پشتیبانی بومی دسکتاپ از System Tray، نوتیفیکیشن سیستم‌عامل، فونت فارسی وزیرمتن و ذخیره‌سازی رمزنگاری‌شده AES-GCM روی کامپیوتر.",
            "بخش مستقل «رزرو خودکار غذا» و «رزرو خودکار باشگاه / استخر» (یک‌لمس هوشمند یا تمام‌خودکار با قفل ایمنی) + پیش‌نمایش Dry Run و احترام به لغو دستی.",
            "جایگاه آماده «صبحانه خوابگاهی» مخصوص اکانت‌های خوابگاهی + راهنمای کامل درون‌برنامه‌ای و نمایش خودکار تغییرات بعد از آپدیت."
        )
    )
}
