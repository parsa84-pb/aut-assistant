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
        titleFa = "تغییرات جدید در نسخه ۳.۱.۰ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "بهینه‌سازی کامل رابط کاربری دسکتاپ و صفحات عریض: نمایش دو ستونه تقویم (تقویم ماهانه در کنار جزئیات روز)، اندازه استاندارد دایره‌های تاریخ و منوی کناری NavigationRail.",
            "افزودن فایل نصاب ویندوز (.msi) با میانبر دسکتاپ و منوی استارت به‌همراه آیکون بومی اختصاصی.",
            "اصلاح عنوان و انکودینگ نوتیفیکیشن ویندوز (رفع مشکل نمایش کاراکترهای ناخوانا در تایتل نوتیفیکیشن دسکتاپ) و پشتیبانی از اعتبار منفی در هدر حساب."
        )
    )
}
