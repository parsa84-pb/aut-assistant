package ir.aut.foodnotifier

import ir.aut.foodnotifier.data.model.AutoFallbackPolicy
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodAutoReserveConfig
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.FoodPriorityStrategy
import ir.aut.foodnotifier.data.model.SportAutoReserveConfig
import ir.aut.foodnotifier.data.model.SportAutoReserveRule
import ir.aut.foodnotifier.data.remote.AutoReservePlanner
import ir.aut.foodnotifier.util.JalaliCalendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoReservePlannerTest {

    private fun makeItem(
        date: String,
        dayName: String,
        meal: String,
        cafId: Int,
        cafName: String,
        personGroupId: Int = 27,
        facilityType: FacilityType = FacilityType.FOOD,
        foodId: Int = 10,
        name: String,
        priceRial: Long = 200_000L,
        isReserved: Boolean = false,
        isEnabled: Boolean = true
    ): FoodItem = FoodItem(
        uniqueKey = "${date}_${personGroupId}_${cafId}_${foodId}_$meal",
        jalaliDate = date,
        dayOfWeekFa = dayName,
        gregorianDate = "2026-12-01",
        mealName = meal,
        categoryName = if (facilityType == FacilityType.FOOD) "غذا" else "ورزش",
        cafeteriaId = cafId,
        cafeteriaName = cafName,
        personGroupId = personGroupId,
        facilityType = facilityType,
        foodId = foodId,
        foodProgramId = 999,
        reserveRecordId = if (isReserved) 123L else 0L,
        name = name,
        priceRial = priceRial,
        priceFormatted = "${priceRial / 10}",
        isReserved = isReserved,
        isEnabled = isEnabled,
        reservedCount = if (isReserved) 1 else 0
    )

    @Test
    fun foodPlanning_respectsPriorityBlacklistPriceCapAndManualCancellation() {
        val cafs = listOf(
            Cafeteria(id = 1, name = "سلف برادران", personGroupId = 27, facilityType = FacilityType.FOOD),
            Cafeteria(id = 14, name = "پلی‌فود", personGroupId = 27, facilityType = FacilityType.FOOD),
            Cafeteria(id = 21, name = "رستوران باغ دانش (غذای مکمل)", personGroupId = 46, facilityType = FacilityType.FOOD)
        )

        // Saturday 1405/09/07 (day index 0), Sunday 1405/09/08 (day index 1), Tuesday 1405/09/10 (day index 3)
        val items = listOf(
            // Saturday lunch: مرکزی has قورمه و عدس‌پلو, پلی‌فود has کباب
            makeItem("1405/09/07", "شنبه", "ناهار", 1, "سلف برادران", foodId = 1, name = "قورمه‌سبزی", priceRial = 200_000L),
            makeItem("1405/09/07", "شنبه", "ناهار", 1, "سلف برادران", foodId = 2, name = "عدس‌پلو", priceRial = 150_000L),
            makeItem("1405/09/07", "شنبه", "ناهار", 14, "پلی‌فود", foodId = 3, name = "چلوکباب کوبیده", priceRial = 800_000L),
            // Price above cap (150k Toman) should be ignored
            makeItem("1405/09/07", "شنبه", "ناهار", 21, "رستوران باغ دانش (غذای مکمل)", personGroupId = 46, foodId = 4, name = "چلوکباب ویژه", priceRial = 1_500_000L),

            // Sunday lunch already manually reserved -> must NOT book another
            makeItem("1405/09/08", "یکشنبه", "ناهار", 1, "سلف برادران", foodId = 5, name = "قیمه", isReserved = true),
            makeItem("1405/09/08", "یکشنبه", "ناهار", 14, "پلی‌فود", foodId = 6, name = "چلوکباب", priceRial = 800_000L),

            // Monday lunch manually cancelled previously -> must SKIP
            makeItem("1405/09/09", "دوشنبه", "ناهار", 1, "سلف برادران", foodId = 7, name = "چلوکباب", priceRial = 200_000L),

            // Tuesday lunch only عدس‌پلو (blacklisted) and high price -> SKIP
            makeItem("1405/09/10", "سه‌شنبه", "ناهار", 1, "سلف برادران", foodId = 8, name = "عدس‌پلو", priceRial = 150_000L)
        )

        val foodConfig = FoodAutoReserveConfig(
            mode = AutoReserveMode.FULL_AUTO,
            allowedMeals = setOf("ناهار"),
            allowedDayIndices = setOf(0, 1, 2, 3, 4),
            cafeteriaPriorityKeys = listOf("27_1", "27_14"),
            priorityStrategy = FoodPriorityStrategy.FOOD_FIRST,
            foodKeywordPriority = listOf("کباب", "قورمه"),
            blockedFoodKeywords = listOf("عدس‌پلو"),
            fallbackPolicy = AutoFallbackPolicy.ANY_AVAILABLE,
            maxPriceToman = 100_000L, // 1,000,000 Rial
            minRemainingCreditToman = Long.MIN_VALUE
        )

        val plan = AutoReservePlanner.plan(
            allItems = items,
            cafeterias = cafs,
            todayJalali = "1405/09/07",
            foodConfig = foodConfig,
            sportConfig = SportAutoReserveConfig(),
            currentCreditRial = JalaliCalendar.parseSignedRial("-520,000 ریال"),
            manuallyCancelledSlots = setOf("1405/09/09|FOOD|ناهار")
        )

        assertEquals(1, plan.foodCandidates.size)
        val satPick = plan.foodCandidates.first()
        assertEquals("1405/09/07", satPick.item.jalaliDate)
        assertEquals("چلوکباب کوبیده", satPick.item.name) // FOOD_FIRST picks کباب in 27_14 over قورمه in 27_1
        assertTrue(plan.skippedNotes.any { it.contains("لغو دستی") })
    }

    @Test
    fun sportPlanning_reservesTuesdayGymSpecificSessionWithoutClassConflict() {
        val cafs = listOf(
            Cafeteria(id = 27, name = "بدنسازی پسران", personGroupId = 62, facilityType = FacilityType.GYM)
        )
        // 1405/09/10 is Tuesday (سه‌شنبه -> day index 3)
        // 1405/09/09 is Monday (دوشنبه -> day index 2)
        val items = listOf(
            makeItem("1405/09/09", "دوشنبه", "سانس 15:00 - 17:00", 27, "بدنسازی پسران", 62, FacilityType.GYM, 1, "سانس بدنسازی", 300_000L),
            makeItem("1405/09/10", "سه‌شنبه", "سانس 13:00 - 15:00", 27, "بدنسازی پسران", 62, FacilityType.GYM, 2, "سانس بدنسازی", 300_000L),
            makeItem("1405/09/10", "سه‌شنبه", "سانس 15:00 - 17:00", 27, "بدنسازی پسران", 62, FacilityType.GYM, 3, "سانس بدنسازی", 300_000L, isEnabled = false),
            makeItem("1405/09/10", "سه‌شنبه", "سانس 17:00 - 19:00", 27, "بدنسازی پسران", 62, FacilityType.GYM, 4, "سانس بدنسازی", 300_000L)
        )

        val sportConfig = SportAutoReserveConfig(
            mode = AutoReserveMode.FULL_AUTO,
            minRemainingCreditToman = Long.MIN_VALUE,
            rules = listOf(
                SportAutoReserveRule(
                    id = "r1",
                    facilityCompositeKey = "62_27",
                    facilityName = "بدنسازی پسران",
                    facilityType = FacilityType.GYM,
                    allowedDayIndices = setOf(3), // Tuesdays only
                    sessionPriority = listOf("15:00 - 17:00", "17:00 - 19:00"),
                    allowAnySessionIfUnlisted = false,
                    maxPriceToman = 100_000L,
                    enabled = true
                )
            )
        )

        val plan = AutoReservePlanner.plan(
            allItems = items,
            cafeterias = cafs,
            todayJalali = "1405/09/07",
            foodConfig = FoodAutoReserveConfig(),
            sportConfig = sportConfig,
            currentCreditRial = 1_000_000L,
            manuallyCancelledSlots = emptySet()
        )

        assertEquals(1, plan.sportCandidates.size)
        val picked = plan.sportCandidates.first()
        assertEquals("1405/09/10", picked.item.jalaliDate)
        assertEquals("سانس 17:00 - 19:00", picked.item.mealName) // 15-17 disabled, 13-15 conflicts with class, picks 17-19
    }

    @Test
    fun breakfastPlanning_selectsMultipleOpenDaysWithoutHourRestrictionAndRespectsManualCancel() {
        val cafs = listOf(
            Cafeteria(id = 1, name = "سلف برادران", personGroupId = 27, facilityType = FacilityType.FOOD),
            Cafeteria(id = 35, name = "فروشگاه صبحانه - دیلی مارکت", personGroupId = 28, facilityType = FacilityType.FOOD)
        )
        // 1405/09/07 Saturday(0), 1405/09/08 Sunday(1), 1405/09/09 Monday(2), 1405/09/10 Tuesday(3)
        val items = listOf(
            makeItem("1405/09/07", "شنبه", "صبحانه", 35, "فروشگاه صبحانه - دیلی مارکت", personGroupId = 28, foodId = 101, name = "بسته صبحانه", priceRial = 120_000L),
            makeItem("1405/09/08", "یکشنبه", "صبحانه", 35, "فروشگاه صبحانه - دیلی مارکت", personGroupId = 28, foodId = 102, name = "بسته صبحانه", priceRial = 120_000L),
            makeItem("1405/09/09", "دوشنبه", "صبحانه", 35, "فروشگاه صبحانه - دیلی مارکت", personGroupId = 28, foodId = 103, name = "بسته صبحانه", priceRial = 120_000L),
            makeItem("1405/09/10", "سه‌شنبه", "صبحانه", 35, "فروشگاه صبحانه - دیلی مارکت", personGroupId = 28, foodId = 104, name = "بسته صبحانه", priceRial = 120_000L),
            makeItem("1405/09/09", "دوشنبه", "ناهار", 1, "سلف برادران", personGroupId = 27, foodId = 105, name = "چلوکباب", priceRial = 200_000L)
        )

        val breakfastConfig = BreakfastAutoReserveConfig(
            mode = AutoReserveMode.FULL_AUTO,
            allowedDayIndices = setOf(0, 1, 2, 3),
            maxPriceToman = 50_000L,
            minRemainingCreditToman = Long.MIN_VALUE
        )

        val plan = AutoReservePlanner.plan(
            allItems = items,
            cafeterias = cafs,
            todayJalali = "1405/09/07",
            foodConfig = FoodAutoReserveConfig(mode = AutoReserveMode.OFF),
            sportConfig = SportAutoReserveConfig(),
            breakfastConfig = breakfastConfig,
            currentCreditRial = 1_000_000L,
            manuallyCancelledSlots = setOf("1405/09/08|BREAKFAST")
        )

        // Should pick Saturday(07), Monday(09), Tuesday(10) and skip Sunday(08) because of manual cancellation
        assertEquals(3, plan.breakfastCandidates.size)
        assertEquals(listOf("1405/09/07", "1405/09/09", "1405/09/10"), plan.breakfastCandidates.map { it.item.jalaliDate })
        assertTrue(plan.foodCandidates.isEmpty())
    }

    @Test
    fun summarizeCandidates_computesTotalCostAndDetectsSportFacilities() {
        val emptySummary = AutoReservePlanner.summarizeCandidates(emptyList())
        assertEquals(0, emptySummary.totalCount)
        assertEquals(0L, emptySummary.totalPriceRial)
        assertEquals(false, emptySummary.hasSportFacility)

        val foodOnly = listOf(
            AutoReserveCandidate(
                item = makeItem("1405/09/07", "شنبه", "ناهار", 1, "سلف برادران", foodId = 1, name = "چلوکباب", priceRial = 200_000L),
                reasonFa = "اولویت غذا",
                ruleKind = "FOOD"
            ),
            AutoReserveCandidate(
                item = makeItem("1405/09/08", "یکشنبه", "شام", 1, "سلف برادران", foodId = 2, name = "قورمه", priceRial = 150_000L),
                reasonFa = "اولویت غذا",
                ruleKind = "FOOD"
            )
        )
        val foodSummary = AutoReservePlanner.summarizeCandidates(foodOnly)
        assertEquals(2, foodSummary.totalCount)
        assertEquals(350_000L, foodSummary.totalPriceRial)
        assertEquals(false, foodSummary.hasSportFacility)
        assertTrue(foodSummary.sportFacilityNames.isEmpty())

        val withPool = foodOnly + AutoReserveCandidate(
            item = makeItem("1405/09/09", "دوشنبه", "سانس ۱۶:۰۰", 20, "استخر شهید طوقانی", personGroupId = 60, facilityType = FacilityType.POOL, foodId = 3, name = "استخر", priceRial = 400_000L),
            reasonFa = "سانس اولویت‌دار",
            ruleKind = "SPORT"
        )
        val mixedSummary = AutoReservePlanner.summarizeCandidates(withPool)
        assertEquals(3, mixedSummary.totalCount)
        assertEquals(750_000L, mixedSummary.totalPriceRial)
        assertTrue(mixedSummary.hasSportFacility)
        assertEquals(listOf("استخر شهید طوقانی"), mixedSummary.sportFacilityNames)
    }
}
