package ir.aut.foodnotifier.data.model

enum class AppThemeMode(val labelFa: String) {
    SYSTEM("بر اساس سیستم"),
    LIGHT("روشن"),
    DARK("تیره")
}

enum class AppThemePalette(val labelFa: String, val previewColorHex: Long) {
    EMERALD("سبز امیرکبیر", 0xFF0F6B57),
    BLUE("آبی کلاسیک", 0xFF1565C0),
    PURPLE("بنفش مدرن", 0xFF6A1B9A),
    AMBER("نارنجی گرم", 0xFFC75B00),
    CRIMSON("زرشکی", 0xFFB71C1C)
}

enum class Gender(val labelFa: String) {
    MALE("پسر (سلف‌های برادران)"),
    FEMALE("دختر (سلف‌های خواهران)");

    fun matchesCafeteriaName(name: String): Boolean {
        val normalized = name.trim()
        return when (this) {
            MALE -> !normalized.contains("خواهران") && !normalized.contains("دختران")
            FEMALE -> !normalized.contains("برادران") && !normalized.contains("پسران")
        }
    }
}

data class Cafeteria(
    val id: Int,
    val name: String,
    val personGroupId: Int = DEFAULT_PERSON_GROUP_ID
) {
    companion object {
        const val DEFAULT_PERSON_GROUP_ID = 27
    }
}

data class FoodItem(
    val uniqueKey: String,
    val jalaliDate: String,      // e.g. "1405/09/07"
    val dayOfWeekFa: String,     // e.g. "شنبه"
    val gregorianDate: String,   // e.g. "2026-11-28"
    val mealName: String,        // e.g. "ناهار"
    val categoryName: String,    // e.g. "غذا"
    val cafeteriaId: Int,
    val cafeteriaName: String,
    val foodId: Int,
    val foodProgramId: Int,
    val reserveRecordId: Long,
    val name: String,
    val priceRial: Long,
    val priceFormatted: String,
    val subsidizedPriceRial: Long? = null,
    val freePriceRial: Long? = null,
    val isReserved: Boolean,
    val isEnabled: Boolean,
    val reservedCount: Int
)

data class ParsedWeekResult(
    val cafeteria: Cafeteria,
    val weekDates: List<String>,          // Jalali dates present in .PhoneView (usually 7 days)
    val foods: List<FoodItem>
) {
    val weekStartJalali: String?
        get() = weekDates.firstOrNull()

    val hasPublishedMenu: Boolean
        get() = foods.isNotEmpty()
}

data class UserProfile(
    val fullName: String = "",
    val creditText: String = "",
    val serverPersianDate: String = ""
)

data class ReservesPageConfig(
    val userProfile: UserProfile,
    val personGroups: Map<Int, String>,
    val personGroupParamName: String = "personGroupId",
    val restaurantParamName: String = "selectedRestaurantId",
    val reservePageIncludesPersonGroup: Boolean = true,
    val extractedReserveKeys: List<String> = emptyList(),
    val debugReserveSnippet: String = ""
)

data class WednesdayCheckOutcome(
    val weekStartJalali: String?,
    val totalCafeterias: Int,
    val publishedCafeterias: List<Cafeteria>,
    val newlyNotifiedCafeterias: List<Cafeteria>,
    val pendingCafeterias: List<Cafeteria>,
    val failedCafeterias: Map<Cafeteria, String> = emptyMap()
) {
    val allPublished: Boolean
        get() = totalCafeterias > 0 && pendingCafeterias.isEmpty() && failedCafeterias.isEmpty()
}

enum class DeadlineSource(val labelFa: String) {
    CALENDAR("تقویم کورسز"),
    FILE_PDF("فایل PDF درس"),
    ANNOUNCEMENT("اطلاعیه / صفحه درس")
}

data class CourseInfo(
    val id: Int,
    val name: String,
    val url: String
)

data class CourseDeadline(
    val uniqueKey: String,
    val courseId: Int,
    val courseName: String,
    val title: String,
    val jalaliDate: String,      // e.g. "1405/09/07"
    val timeText: String,        // e.g. "23:59" or "انتهای کلاس درس"
    val snippet: String,
    val source: DeadlineSource,
    val isSubmitted: Boolean? = null,
    val url: String = ""
)

data class ManualEvent(
    val id: Long = 0L,
    val title: String,
    val jalaliDate: String, // e.g. "1405/09/07"
    val timeText: String = "",
    val description: String = ""
)
