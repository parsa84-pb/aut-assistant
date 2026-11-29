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
        titleFa = "تغییرات جدید در نسخه ۳.۲.۰ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "فعال‌سازی کامل «رزرو خودکار صبحانه (ویژه خوابگاهی‌ها / دیلی مارکت)» با انتخاب روزهای هفته (بدون نیاز به ساعت/سانس) برای همهٔ روزهای باز در هفته.",
            "بازطراحی زمان‌بندی پایش خودکار: امکان تعریف بازه‌های دلخواه روز و ساعت (مثلاً سه‌شنبه‌ها ۱۰ تا ۱۲ و چهارشنبه‌ها ۱۱ تا ۱۷) با قفل ایمنی حداقل ۱۵ دقیقه فاصله.",
            "افزایش تنوع ظاهر برنامه به ۱۲ پالت رنگ اختصاصی (نیلی، فیروزه‌ای، بنفش رویال، مرجانی، زیتونی، طلایی و...) با چیدمان یک‌جای پالت‌ها در تنظیمات."
        )
    )
}
