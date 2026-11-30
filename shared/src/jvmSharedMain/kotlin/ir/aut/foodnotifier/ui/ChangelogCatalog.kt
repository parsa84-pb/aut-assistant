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
        titleFa = "تغییرات جدید در نسخه ۳.۲.۲ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "جداسازی کامل دکمه «بررسی فوری منوی هفته بعد» از دکمه «اجرای رزرو خودکار بر اساس قوانین» در تب خودکار تا بررسی منو بدون ثبت رزرو ناخواسته انجام شود.",
            "جایگزینی ۴ گزینهٔ ثابت ساعت نوتیف روزانه با انتخابگر ساعتی کامل (نمایشگر عقربه‌ای ساعت + ورودی عددی) برای تعیین هر ساعت و دقیقهٔ دلخواه.",
            "افزودن قابلیت ویرایش رویدادهای شخصی در تقویم (عنوان، تاریخ، ساعت و توضیحات) کنار دکمه حذف."
        )
    )
}
