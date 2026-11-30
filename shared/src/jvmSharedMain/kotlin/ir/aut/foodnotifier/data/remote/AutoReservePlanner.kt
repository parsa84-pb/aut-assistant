package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.model.AutoFallbackPolicy
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.AutoReservePlanResult
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodAutoReserveConfig
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.FoodPriorityStrategy
import ir.aut.foodnotifier.data.model.SportAutoReserveConfig
import ir.aut.foodnotifier.util.JalaliCalendar

data class BulkReserveSummary(
    val totalCount: Int,
    val totalPriceRial: Long,
    val hasSportFacility: Boolean,
    val sportFacilityNames: List<String>
)

object AutoReservePlanner {

    fun summarizeCandidates(candidates: List<AutoReserveCandidate>): BulkReserveSummary {
        val totalPriceRial = candidates.sumOf { it.item.priceRial.coerceAtLeast(0L) }
        val sportNames = candidates
            .filter { it.item.facilityType != FacilityType.FOOD }
            .map { it.item.cafeteriaName.ifBlank { it.item.facilityType.labelFa } }
            .distinct()
        return BulkReserveSummary(
            totalCount = candidates.size,
            totalPriceRial = totalPriceRial,
            hasSportFacility = sportNames.isNotEmpty(),
            sportFacilityNames = sportNames
        )
    }

    fun isBreakfastCafeteriaName(name: String): Boolean {
        val n = name.trim()
        return n.contains("صبحانه") || n.contains("دیلی مارکت")
    }

    fun isBreakfastItem(item: FoodItem): Boolean =
        item.facilityType == FacilityType.FOOD &&
            (isBreakfastCafeteriaName(item.cafeteriaName) || normalizeMealBucket(item.mealName) == "صبحانه")

    fun slotKeyForItem(item: FoodItem): String {
        return when {
            item.facilityType != FacilityType.FOOD ->
                "${item.jalaliDate}|SPORT|${item.personGroupId}_${item.cafeteriaId}"
            isBreakfastItem(item) ->
                "${item.jalaliDate}|BREAKFAST"
            else ->
                "${item.jalaliDate}|FOOD|${normalizeMealBucket(item.mealName)}"
        }
    }

    fun normalizeMealBucket(mealName: String): String {
        val m = mealName.trim()
        return when {
            m.contains("ناهار") -> "ناهار"
            m.contains("شام") -> "شام"
            m.contains("صبحانه") -> "صبحانه"
            else -> m
        }
    }

    fun normalizedSessionLabel(item: FoodItem): String =
        listOf(item.mealName.trim(), item.name.trim())
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" - ")

    fun plan(
        allItems: List<FoodItem>,
        cafeterias: List<Cafeteria>,
        todayJalali: String,
        foodConfig: FoodAutoReserveConfig,
        sportConfig: SportAutoReserveConfig,
        currentCreditRial: Long?,
        manuallyCancelledSlots: Set<String>,
        ignoreModeOffForPreview: Boolean = false,
        breakfastConfig: BreakfastAutoReserveConfig = BreakfastAutoReserveConfig()
    ): AutoReservePlanResult {
        val futureItems = allItems
            .filter { it.jalaliDate >= todayJalali }
            .sortedWith(compareBy<FoodItem> { it.jalaliDate }.thenBy { it.mealName }.thenBy { it.name })

        val foodCandidates = mutableListOf<AutoReserveCandidate>()
        val sportCandidates = mutableListOf<AutoReserveCandidate>()
        val breakfastCandidates = mutableListOf<AutoReserveCandidate>()
        val skippedNotes = mutableListOf<String>()

        var remainingCredit = currentCreditRial
        if (ignoreModeOffForPreview || foodConfig.mode != AutoReserveMode.OFF) {
            val effectivePriority = resolveEffectiveFoodPriority(foodConfig, cafeterias)
            if (effectivePriority.isEmpty()) {
                skippedNotes.add("هیچ سلف غذایی فعالی برای قوانین غذا انتخاب نشده است.")
            } else {
                remainingCredit = planFood(
                    futureItems = futureItems,
                    priorityKeys = effectivePriority,
                    foodConfig = foodConfig,
                    initialCreditRial = remainingCredit,
                    manuallyCancelledSlots = manuallyCancelledSlots,
                    outCandidates = foodCandidates,
                    outSkipped = skippedNotes
                )
            }
        }

        if (ignoreModeOffForPreview || breakfastConfig.mode != AutoReserveMode.OFF) {
            val breakfastKeys = resolveEffectiveBreakfastPriority(breakfastConfig, cafeterias)
            if (breakfastKeys.isNotEmpty()) {
                remainingCredit = planBreakfast(
                    futureItems = futureItems,
                    priorityKeys = breakfastKeys,
                    breakfastConfig = breakfastConfig,
                    initialCreditRial = remainingCredit,
                    manuallyCancelledSlots = manuallyCancelledSlots,
                    outCandidates = breakfastCandidates,
                    outSkipped = skippedNotes
                )
            }
        }

        if (ignoreModeOffForPreview || sportConfig.mode != AutoReserveMode.OFF) {
            planSports(
                futureItems = futureItems,
                sportConfig = sportConfig,
                initialCreditRial = remainingCredit,
                manuallyCancelledSlots = manuallyCancelledSlots,
                outCandidates = sportCandidates,
                outSkipped = skippedNotes
            )
        }

        return AutoReservePlanResult(
            foodCandidates = foodCandidates,
            sportCandidates = sportCandidates,
            breakfastCandidates = breakfastCandidates,
            skippedNotes = skippedNotes.distinct()
        )
    }

    fun resolveEffectiveBreakfastPriority(
        config: BreakfastAutoReserveConfig,
        cafeterias: List<Cafeteria>
    ): List<String> {
        val allBreakfastKeys = cafeterias
            .filter { it.facilityType == FacilityType.FOOD && isBreakfastCafeteriaName(it.name) }
            .map { it.compositeKey }
        if (config.cafeteriaPriorityKeys.isEmpty()) return allBreakfastKeys
        val valid = allBreakfastKeys.toSet()
        return if (valid.isEmpty()) {
            config.cafeteriaPriorityKeys
        } else {
            config.cafeteriaPriorityKeys.filter { it in valid }.ifEmpty { allBreakfastKeys }
        }
    }

    fun resolveEffectiveFoodPriority(
        config: FoodAutoReserveConfig,
        cafeterias: List<Cafeteria>
    ): List<String> {
        val dailyFoodKeys = cafeterias
            .filter {
                it.facilityType == FacilityType.FOOD &&
                    !it.name.contains("مکمل") &&
                    !isBreakfastCafeteriaName(it.name)
            }
            .map { it.compositeKey }
        if (config.cafeteriaPriorityKeys.isEmpty()) return dailyFoodKeys
        val knownFoodKeys = cafeterias
            .filter { it.facilityType == FacilityType.FOOD }
            .map { it.compositeKey }
            .toSet()
        return if (knownFoodKeys.isEmpty()) {
            config.cafeteriaPriorityKeys
        } else {
            config.cafeteriaPriorityKeys.filter { it in knownFoodKeys }
        }
    }

    private fun planFood(
        futureItems: List<FoodItem>,
        priorityKeys: List<String>,
        foodConfig: FoodAutoReserveConfig,
        initialCreditRial: Long?,
        manuallyCancelledSlots: Set<String>,
        outCandidates: MutableList<AutoReserveCandidate>,
        outSkipped: MutableList<String>
    ): Long? {
        var workingCredit = initialCreditRial
        val priorityRankMap = priorityKeys.withIndex().associate { it.value to it.index }
        val maxPriceRial = if (foodConfig.maxPriceToman > 0L) foodConfig.maxPriceToman * 10L else Long.MAX_VALUE
        val minCreditRial = if (foodConfig.minRemainingCreditToman != Long.MIN_VALUE) {
            foodConfig.minRemainingCreditToman * 10L
        } else {
            null
        }

        val foodOnly = futureItems.filter {
            it.facilityType == FacilityType.FOOD &&
                !isBreakfastItem(it) &&
                normalizeMealBucket(it.mealName) in foodConfig.allowedMeals
        }
        val bySlot = foodOnly.groupBy { it.jalaliDate to normalizeMealBucket(it.mealName) }
            .toSortedMap(compareBy<Pair<String, String>> { it.first }.thenBy { it.second })

        for ((slot, slotItems) in bySlot) {
            val (jalaliDate, mealBucket) = slot
            val dayIdx = JalaliCalendar.dayOfWeekIndexFromJalali(jalaliDate)
            if (dayIdx != null && dayIdx !in foodConfig.allowedDayIndices) continue

            if (slotItems.any { it.isReserved }) continue

            val slotKey = "${jalaliDate}|FOOD|$mealBucket"
            if (slotKey in manuallyCancelledSlots) {
                outSkipped.add("${JalaliCalendar.toPersianDigits(jalaliDate)} ($mealBucket): به‌خاطر لغو دستی قبلی رد شد.")
                continue
            }

            val eligible = slotItems.filter { item ->
                val cafKey = "${item.personGroupId}_${item.cafeteriaId}"
                val nameLower = item.name.lowercase()
                item.isEnabled &&
                    cafKey in priorityRankMap &&
                    item.priceRial in 0L..maxPriceRial &&
                    foodConfig.blockedFoodKeywords.none { kw ->
                        kw.isNotBlank() && nameLower.contains(kw.trim().lowercase())
                    }
            }
            if (eligible.isEmpty()) continue

            val best = pickBestFoodCandidate(eligible, priorityRankMap, foodConfig)
            if (best == null) {
                outSkipped.add("${JalaliCalendar.toPersianDigits(jalaliDate)} ($mealBucket): غذای مطابق اولویت نبود.")
                continue
            }

            val (chosen, reason) = best
            if (minCreditRial != null && workingCredit != null && (workingCredit - chosen.priceRial) < minCreditRial) {
                outSkipped.add(
                    "${JalaliCalendar.toPersianDigits(jalaliDate)} ($mealBucket): به‌دلیل قفل حداقل اعتبار رزرو نشد."
                )
                continue
            }

            if (workingCredit != null) {
                workingCredit -= chosen.priceRial
            }
            outCandidates.add(
                AutoReserveCandidate(
                    item = chosen,
                    reasonFa = reason,
                    ruleKind = "FOOD"
                )
            )
        }
        return workingCredit
    }

    private fun pickBestFoodCandidate(
        eligible: List<FoodItem>,
        priorityRankMap: Map<String, Int>,
        config: FoodAutoReserveConfig
    ): Pair<FoodItem, String>? {
        val keywords = config.foodKeywordPriority.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        fun keywordRank(item: FoodItem): Int {
            val n = item.name.lowercase()
            val idx = keywords.indexOfFirst { kw -> n.contains(kw) }
            return if (idx >= 0) idx else Int.MAX_VALUE
        }

        fun cafRank(item: FoodItem): Int =
            priorityRankMap["${item.personGroupId}_${item.cafeteriaId}"] ?: Int.MAX_VALUE

        val keywordMatched = eligible.filter { keywordRank(it) < Int.MAX_VALUE }
        if (keywordMatched.isNotEmpty()) {
            val comparator = when (config.priorityStrategy) {
                FoodPriorityStrategy.FOOD_FIRST -> compareBy<FoodItem>({ keywordRank(it) }, { cafRank(it) }, { it.priceRial })
                FoodPriorityStrategy.CAFETERIA_FIRST -> compareBy<FoodItem>({ cafRank(it) }, { keywordRank(it) }, { it.priceRial })
            }
            val winner = keywordMatched.minWithOrNull(comparator)!!
            val matchedKw = config.foodKeywordPriority.getOrNull(keywordRank(winner)) ?: winner.name
            return winner to "اولویت غذا: «$matchedKw» در ${winner.cafeteriaName}"
        }

        return when (config.fallbackPolicy) {
            AutoFallbackPolicy.SKIP -> null
            AutoFallbackPolicy.CHEAPEST -> {
                val winner = eligible.minWithOrNull(compareBy<FoodItem>({ it.priceRial }, { cafRank(it) }))!!
                winner to "ارزان‌ترین غذای مجاز در ${winner.cafeteriaName}"
            }
            AutoFallbackPolicy.ANY_AVAILABLE -> {
                val winner = eligible.minWithOrNull(compareBy<FoodItem>({ cafRank(it) }, { it.priceRial }))!!
                winner to "اولین غذای موجود در سلف اولویت‌دار (${winner.cafeteriaName})"
            }
        }
    }

    private fun planSports(
        futureItems: List<FoodItem>,
        sportConfig: SportAutoReserveConfig,
        initialCreditRial: Long?,
        manuallyCancelledSlots: Set<String>,
        outCandidates: MutableList<AutoReserveCandidate>,
        outSkipped: MutableList<String>
    ) {
        var workingCredit = initialCreditRial
        val minCreditRial = if (sportConfig.minRemainingCreditToman != Long.MIN_VALUE) {
            sportConfig.minRemainingCreditToman * 10L
        } else {
            null
        }
        val scheduledSlots = mutableSetOf<String>()

        for (rule in sportConfig.rules) {
            if (!rule.enabled) continue
            val maxPriceRial = if (rule.maxPriceToman > 0L) rule.maxPriceToman * 10L else Long.MAX_VALUE

            val facilityItems = futureItems.filter {
                it.facilityType != FacilityType.FOOD &&
                    "${it.personGroupId}_${it.cafeteriaId}" == rule.facilityCompositeKey
            }
            val byDate = facilityItems.groupBy { it.jalaliDate }.toSortedMap()

            for ((jalaliDate, dayItems) in byDate) {
                val dayIdx = JalaliCalendar.dayOfWeekIndexFromJalali(jalaliDate)
                if (dayIdx != null && dayIdx !in rule.allowedDayIndices) continue

                if (dayItems.any { it.isReserved }) continue

                val slotKey = "${jalaliDate}|SPORT|${rule.facilityCompositeKey}"
                if (slotKey in scheduledSlots) continue
                if (slotKey in manuallyCancelledSlots) {
                    outSkipped.add("${JalaliCalendar.toPersianDigits(jalaliDate)} (${rule.facilityName}): به‌خاطر لغو دستی قبلی رد شد.")
                    continue
                }

                val enabledItems = dayItems.filter { it.isEnabled && it.priceRial in 0L..maxPriceRial }
                if (enabledItems.isEmpty()) continue

                val sessionQueries = rule.sessionPriority.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
                var chosen: FoodItem? = null
                var reason = ""

                if (sessionQueries.isNotEmpty()) {
                    for (q in sessionQueries) {
                        val match = enabledItems.firstOrNull { item ->
                            val label = normalizedSessionLabel(item).lowercase()
                            label.contains(q) || item.mealName.lowercase().contains(q)
                        }
                        if (match != null) {
                            chosen = match
                            reason = "سانس اولویت‌دار «${normalizedSessionLabel(match)}»"
                            break
                        }
                    }
                }

                if (chosen == null && (rule.allowAnySessionIfUnlisted || sessionQueries.isEmpty())) {
                    val anyMatch = enabledItems.first()
                    chosen = anyMatch
                    reason = "اولین سانس آزاد (${normalizedSessionLabel(anyMatch)})"
                }

                if (chosen == null) {
                    outSkipped.add("${JalaliCalendar.toPersianDigits(jalaliDate)} (${rule.facilityName}): سانس دلخواه باز نبود.")
                    continue
                }

                if (minCreditRial != null && workingCredit != null && (workingCredit - chosen.priceRial) < minCreditRial) {
                    outSkipped.add("${JalaliCalendar.toPersianDigits(jalaliDate)} (${rule.facilityName}): به‌دلیل قفل حداقل اعتبار رزرو نشد.")
                    continue
                }

                if (workingCredit != null) {
                    workingCredit -= chosen.priceRial
                }
                scheduledSlots.add(slotKey)
                outCandidates.add(
                    AutoReserveCandidate(
                        item = chosen,
                        reasonFa = reason,
                        ruleKind = "SPORT",
                        ruleId = rule.id
                    )
                )
            }
        }
    }

    /**
     * Breakfast / Daily Market items are day-based (many open days, no hour/session selection).
     */
    private fun planBreakfast(
        futureItems: List<FoodItem>,
        priorityKeys: List<String>,
        breakfastConfig: BreakfastAutoReserveConfig,
        initialCreditRial: Long?,
        manuallyCancelledSlots: Set<String>,
        outCandidates: MutableList<AutoReserveCandidate>,
        outSkipped: MutableList<String>
    ): Long? {
        var workingCredit = initialCreditRial
        val rankMap = priorityKeys.withIndex().associate { it.value to it.index }
        val maxPriceRial = if (breakfastConfig.maxPriceToman > 0L) breakfastConfig.maxPriceToman * 10L else Long.MAX_VALUE
        val minCreditRial = if (breakfastConfig.minRemainingCreditToman != Long.MIN_VALUE) {
            breakfastConfig.minRemainingCreditToman * 10L
        } else {
            null
        }
        val keywords = breakfastConfig.itemKeywordPriority.map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        val breakfastItems = futureItems.filter { isBreakfastItem(it) }
        val byDate = breakfastItems.groupBy { it.jalaliDate }.toSortedMap()

        for ((jalaliDate, dayItems) in byDate) {
            val dayIdx = JalaliCalendar.dayOfWeekIndexFromJalali(jalaliDate)
            if (dayIdx != null && dayIdx !in breakfastConfig.allowedDayIndices) continue

            if (dayItems.any { it.isReserved }) continue

            val slotKey = "${jalaliDate}|BREAKFAST"
            if (slotKey in manuallyCancelledSlots) {
                outSkipped.add("${JalaliCalendar.toPersianDigits(jalaliDate)} (صبحانه): به‌خاطر لغو دستی قبلی رد شد.")
                continue
            }

            val eligible = dayItems.filter { item ->
                val cafKey = "${item.personGroupId}_${item.cafeteriaId}"
                val nameLower = "${item.name} ${item.mealName}".lowercase()
                item.isEnabled &&
                    cafKey in rankMap &&
                    item.priceRial in 0L..maxPriceRial &&
                    breakfastConfig.blockedKeywords.none { kw ->
                        kw.isNotBlank() && nameLower.contains(kw.trim().lowercase())
                    }
            }
            if (eligible.isEmpty()) continue

            fun kwRank(item: FoodItem): Int {
                val n = "${item.name} ${item.mealName}".lowercase()
                val idx = keywords.indexOfFirst { kw -> n.contains(kw) }
                return if (idx >= 0) idx else Int.MAX_VALUE
            }

            fun cafRank(item: FoodItem): Int =
                rankMap["${item.personGroupId}_${item.cafeteriaId}"] ?: Int.MAX_VALUE

            val winner = eligible.minWithOrNull(
                compareBy<FoodItem>({ kwRank(it) }, { cafRank(it) }, { it.priceRial })
            ) ?: continue

            if (minCreditRial != null && workingCredit != null && (workingCredit - winner.priceRial) < minCreditRial) {
                outSkipped.add(
                    "${JalaliCalendar.toPersianDigits(jalaliDate)} (صبحانه): به‌دلیل قفل حداقل اعتبار رزرو نشد."
                )
                continue
            }

            if (workingCredit != null) {
                workingCredit -= winner.priceRial
            }
            outCandidates.add(
                AutoReserveCandidate(
                    item = winner,
                    reasonFa = "صبحانه در ${winner.cafeteriaName} (${winner.name})",
                    ruleKind = "BREAKFAST"
                )
            )
        }
        return workingCredit
    }
}
