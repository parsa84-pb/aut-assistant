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
        titleFa = "تغییرات جدید در نسخه ۳.۲.۱ (${buildInfo.platformTarget.labelFa})",
        itemsFa = listOf(
            "افزودن دکمه «افزایش اعتبار» در بالای صفحه سلف که مستقیماً صفحه رسمی food.aut.ac.ir را در مرورگر باز می‌کند.",
            "اصلاح خوانایی و کنتراست رنگ دسته‌بندی‌های تقویم (غذا، استخر، باشگاه، کورسز و رویداد شخصی) و برچسب‌های PDF در حالت تیره و روشن، تغییر نام تم «سبز امیرکبیر» به «سبز»، و افزودن حالت «مشکی AMOLED» و پالت «سیاه و سفید».",
            "رفع تشخیص اشتباه فایل‌های جزوه و اسلاید درس (مانند lecture1_part1) به عنوان ددلاین تکلیف و حل مشکل نمایش نام واقعی درس برای تکالیف تقویم کورسز.",
            "اعمال آنی مخفی‌سازی سلف‌های غیرفعال در صفحه اصلی و نمایش یادآور مهلت لغو ۱ ساعته هنگام رزرو استخر و باشگاه."
        )
    )
}
