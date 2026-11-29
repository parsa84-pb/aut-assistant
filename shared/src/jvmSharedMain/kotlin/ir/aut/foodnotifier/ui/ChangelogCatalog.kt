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
        titleFa = "تغییرات جدید در نسخه ۳.۱.۲ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "آپدیت یک‌کلیک و بی‌دردسر در ویندوز: دانلود مستقیم فایل .msi، بستن ایمن برنامه باز در پس‌زمینه، نصب بی‌صدا در حالت ارتقا (بدون ویزارد نصب مجدد) و اجرای خودکار نسخه جدید.",
            "حذف صفحه انتخاب پوشه تکراری از نصاب ویندوز (dirChooser = false) جهت جلوگیری از نصب اشتباه و تداخل مسیرها هنگام ارتقا.",
            "افزودن امضای کامل APK Signature Scheme v1/v2/v3 در نسخه اندروید برای سازگاری بهتر با اندروید ۱۷ و بسته‌های جدیدتر."
        )
    )
}
