package ir.aut.foodnotifier.data.model

enum class AppThemeMode(val labelFa: String) {
    SYSTEM("بر اساس سیستم"),
    LIGHT("روشن"),
    DARK("تیره"),
    AMOLED("مشکی AMOLED")
}

enum class AppThemePalette(val labelFa: String, val previewColorHex: Long) {
    EMERALD("سبز", 0xFF0F6B57),
    BLUE("آبی کلاسیک", 0xFF1565C0),
    INDIGO("نیلی دانشگاهی", 0xFF3949AB),
    CYAN("فیروزه‌ای اقیانوس", 0xFF00838F),
    PURPLE("بنفش رویال", 0xFF6809A2),
    MAGENTA("رز ارغوانی", 0xFFAD1457),
    CRIMSON("زرشکی", 0xFFB71C1C),
    CORAL("مرجانی گرم", 0xFFD84315),
    AMBER("نارنجی طلایی", 0xFFC75B00),
    OLIVE("زیتونی جنگلی", 0xFF558B2F),
    GOLD("طلایی کهربایی", 0xFF9E7700),
    SLATE("نوک‌مدادی مدرن", 0xFF455A64),
    MONOCHROME("سیاه و سفید", 0xFF141414)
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

enum class FacilityType(val labelFa: String) {
    FOOD("سلف‌های غذا"),
    POOL("استخر"),
    GYM("باشگاه بدنسازی");

    companion object {
        fun fromGroupOrName(text: String): FacilityType {
            val normalized = text.trim()
            return when {
                normalized.contains("استخر") -> POOL
                normalized.contains("بدنسازی") || normalized.contains("باشگاه") -> GYM
                else -> FOOD
            }
        }
    }
}

data class Cafeteria(
    val id: Int,
    val name: String,
    val personGroupId: Int = DEFAULT_PERSON_GROUP_ID,
    val facilityType: FacilityType = FacilityType.FOOD
) {
    val compositeKey: String
        get() = "${personGroupId}_$id"

    companion object {
        const val DEFAULT_PERSON_GROUP_ID = 27
    }
}

data class CafeteriaSummary(
    val compositeKey: String,
    val id: Int,
    val name: String,
    val personGroupId: Int,
    val facilityType: String,
    val hasNextWeekMenu: Boolean,
    val nextWeekStartJalali: String,
    val lastError: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class FoodItem(
    val uniqueKey: String,
    val jalaliDate: String,      // e.g. "1405/09/07"
    val dayOfWeekFa: String,     // e.g. "شنبه"
    val gregorianDate: String,   // e.g. "2026-11-28"
    val mealName: String,        // e.g. "ناهار" or "سانس 15:00 - 13:00"
    val categoryName: String,    // e.g. "غذا" or "تربیت بدنی"
    val cafeteriaId: Int,
    val cafeteriaName: String,
    val personGroupId: Int = Cafeteria.DEFAULT_PERSON_GROUP_ID,
    val facilityType: FacilityType = FacilityType.FOOD,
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
    val debugReserveSnippet: String = "",
    val defaultWalletId: String = "1"
)

data class ReserveMutationResult(
    val success: Boolean,
    val message: String,
    val updatedCredit: String = "",
    val updatedWeek: ParsedWeekResult? = null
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

enum class AutoReserveMode(val labelFa: String) {
    OFF("خاموش"),
    ONE_TAP("یک‌لمس هوشمند"),
    FULL_AUTO("تمام‌خودکار با قفل ایمنی")
}

enum class FoodPriorityStrategy(val labelFa: String) {
    CAFETERIA_FIRST("اول سلف، بعد غذا"),
    FOOD_FIRST("اول غذای محبوب، بعد سلف")
}

enum class AutoFallbackPolicy(val labelFa: String) {
    ANY_AVAILABLE("اولین غذای موجود"),
    CHEAPEST("ارزان‌ترین غذای موجود"),
    SKIP("رزرو نکن")
}

data class FoodAutoReserveConfig(
    val mode: AutoReserveMode = AutoReserveMode.OFF,
    val allowedMeals: Set<String> = setOf("ناهار", "شام"),
    val allowedDayIndices: Set<Int> = setOf(0, 1, 2, 3, 4), // 0=شنبه .. 4=چهارشنبه
    val cafeteriaPriorityKeys: List<String> = emptyList(),
    val priorityStrategy: FoodPriorityStrategy = FoodPriorityStrategy.FOOD_FIRST,
    val foodKeywordPriority: List<String> = emptyList(),
    val blockedFoodKeywords: List<String> = emptyList(),
    val fallbackPolicy: AutoFallbackPolicy = AutoFallbackPolicy.ANY_AVAILABLE,
    val maxPriceToman: Long = 100_000L,
    val minRemainingCreditToman: Long = 0L
)

data class SportAutoReserveRule(
    val id: String,
    val facilityCompositeKey: String,
    val facilityName: String,
    val facilityType: FacilityType,
    val allowedDayIndices: Set<Int> = setOf(3), // default سه‌شنبه
    val sessionPriority: List<String> = emptyList(),
    val allowAnySessionIfUnlisted: Boolean = false,
    val maxPriceToman: Long = 500_000L,
    val enabled: Boolean = true
)

data class SportAutoReserveConfig(
    val mode: AutoReserveMode = AutoReserveMode.OFF,
    val minRemainingCreditToman: Long = 0L,
    val rules: List<SportAutoReserveRule> = emptyList()
)

data class BreakfastAutoReserveConfig(
    val mode: AutoReserveMode = AutoReserveMode.OFF,
    val allowedDayIndices: Set<Int> = setOf(0, 1, 2, 3, 4), // 0=شنبه .. 6=جمعه
    val cafeteriaPriorityKeys: List<String> = emptyList(),
    val itemKeywordPriority: List<String> = emptyList(),
    val blockedKeywords: List<String> = emptyList(),
    val maxPriceToman: Long = 100_000L,
    val minRemainingCreditToman: Long = 0L
)

data class AutoCheckWindow(
    val id: String,
    val dayIndex: Int,        // 0=شنبه .. 6=جمعه
    val startHour: Int,       // 0..23
    val startMinute: Int = 0, // 0..59
    val endHour: Int,         // 0..23
    val endMinute: Int = 0,   // 0..59
    val enabled: Boolean = true
) {
    companion object {
        const val MIN_CHECK_INTERVAL_MINUTES = 15

        fun defaultWindows(): List<AutoCheckWindow> = listOf(
            AutoCheckWindow(
                id = "default_wed",
                dayIndex = 4, // چهارشنبه
                startHour = 10,
                startMinute = 0,
                endHour = 20,
                endMinute = 0,
                enabled = true
            )
        )
    }
}

data class AutoReserveCandidate(
    val item: FoodItem,
    val reasonFa: String,
    val ruleKind: String, // "FOOD", "BREAKFAST", or "SPORT"
    val ruleId: String = ""
)

data class AutoReservePlanResult(
    val foodCandidates: List<AutoReserveCandidate> = emptyList(),
    val sportCandidates: List<AutoReserveCandidate> = emptyList(),
    val breakfastCandidates: List<AutoReserveCandidate> = emptyList(),
    val skippedNotes: List<String> = emptyList()
) {
    val allCandidates: List<AutoReserveCandidate>
        get() = foodCandidates + breakfastCandidates + sportCandidates
}

data class AutoReserveExecutionReport(
    val executedAtMillis: Long = System.currentTimeMillis(),
    val reservedItems: List<AutoReserveCandidate> = emptyList(),
    val oneTapItems: List<AutoReserveCandidate> = emptyList(),
    val skippedOrFailed: List<String> = emptyList(),
    val remainingCreditText: String = ""
)
