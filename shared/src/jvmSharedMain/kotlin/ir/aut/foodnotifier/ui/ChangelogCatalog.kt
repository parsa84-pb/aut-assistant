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
        titleFa = "تغییرات جدید در نسخه ۳.۱.۱ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "اجرای تک‌نمونه‌ای (Single-Instance) در دسکتاپ: جلوگیری از باز شدن آیکون‌های تکراری در System Tray و بالا آوردن خودکار پنجرهٔ فعال هنگام اجرای مجدد.",
            "طراحی منوی گرافیکی مدرن و راست‌چین برای کلیک‌راست System Tray همراه با فونت وزیرمتن، آیکون‌های استاندارد، نمایش وضعیت کاربر و رفع مربع/به‌هم‌ریختگی متن گزینه‌ها.",
            "یکپارچه‌سازی آیکون اختصاصی برنامه در پنجره و System Tray و بهبود عملکرد دکمه‌های باز کردن، بروزرسانی و پایش سریع."
        )
    )
}
