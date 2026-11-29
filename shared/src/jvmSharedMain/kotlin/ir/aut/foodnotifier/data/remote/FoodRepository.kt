package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.local.FoodStorage
import ir.aut.foodnotifier.data.local.PreferencesStore
import ir.aut.foodnotifier.data.model.AutoReserveCandidate
import ir.aut.foodnotifier.data.model.AutoReserveExecutionReport
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.AutoReservePlanResult
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CafeteriaSummary
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.ParsedWeekResult
import ir.aut.foodnotifier.data.model.ReserveMutationResult
import ir.aut.foodnotifier.data.model.WednesdayCheckOutcome
import ir.aut.foodnotifier.util.JalaliCalendar
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class LoginSyncOutcome(
    val authResult: AuthResult,
    val syncWarning: String? = null
)

class FoodRepository(
    private val storage: FoodStorage,
    private val prefs: PreferencesStore,
    private val client: AutFoodClient
) {
    fun observeAllFoods(): Flow<List<FoodItem>> = storage.observeAllFoods()

    fun observeCafeterias(): Flow<List<CafeteriaSummary>> = storage.observeCafeterias()

    suspend fun loginAndSync(
        username: String,
        password: String,
        gender: Gender
    ): LoginSyncOutcome {
        val authResult = client.login(username, password)
        if (authResult is AuthResult.Success) {
            prefs.username = username.trim()
            prefs.password = password
            prefs.gender = gender
            prefs.userFullName = authResult.config.userProfile.fullName
            prefs.userCredit = authResult.config.userProfile.creditText
            val syncOutcome = runCatching { syncAllWeeks() }
            val warning = syncOutcome.fold(
                onSuccess = { fetched ->
                    buildCafeteriaWarning(
                        cafeterias = fetched.cafeterias,
                        errors = fetched.cafeteriaErrors,
                        debugSnippet = fetched.config.debugReserveSnippet
                    )
                },
                onFailure = { err -> err.message ?: "برخی سلف‌ها دریافت نشدند." }
            )
            return LoginSyncOutcome(authResult = authResult, syncWarning = warning)
        }
        return LoginSyncOutcome(authResult = authResult)
    }

    suspend fun syncAllWeeks(): MultiWeekFetchResult {
        val username = prefs.username
        val password = prefs.password
        val gender = prefs.gender ?: Gender.MALE
        check(username.isNotBlank() && password.isNotBlank()) {
            "اطلاعات ورود ثبت نشده است."
        }

        val fetched = client.fetchAllWeeks(
            username = username,
            password = password,
            gender = gender,
            excludedFacilityKeys = prefs.excludedFacilityKeys
        )

        if (fetched.config.userProfile.fullName.isNotBlank()) {
            prefs.userFullName = fetched.config.userProfile.fullName
        }
        if (fetched.config.userProfile.creditText.isNotBlank()) {
            prefs.userCredit = fetched.config.userProfile.creditText
        }

        persistWeekResults(
            allGenderCafeterias = fetched.cafeterias,
            currentWeek = fetched.currentWeek,
            nextWeek = fetched.nextWeek,
            extraWeeks = fetched.extraWeeks,
            cafeteriaErrors = fetched.cafeteriaErrors
        )
        prefs.lastSyncEpochMillis = System.currentTimeMillis()
        return fetched
    }

    suspend fun checkNextWeekMenusForWednesday(): WednesdayCheckOutcome {
        val username = prefs.username
        val password = prefs.password
        val gender = prefs.gender ?: Gender.MALE
        check(username.isNotBlank() && password.isNotBlank()) {
            "اطلاعات ورود ثبت نشده است."
        }

        val extraGroupIds = buildSet {
            val foodCfg = prefs.foodAutoReserveConfig
            if (foodCfg.mode != AutoReserveMode.OFF) {
                for (key in foodCfg.cafeteriaPriorityKeys) {
                    key.substringBefore('_', "").toIntOrNull()?.let { add(it) }
                }
            }
            val sportCfg = prefs.sportAutoReserveConfig
            if (sportCfg.mode != AutoReserveMode.OFF) {
                for (rule in sportCfg.rules) {
                    if (rule.enabled) {
                        rule.facilityCompositeKey.substringBefore('_', "").toIntOrNull()?.let { add(it) }
                    }
                }
            }
            val breakfastCfg = prefs.breakfastAutoReserveConfig
            if (breakfastCfg.mode != AutoReserveMode.OFF) {
                add(28)
                for (key in breakfastCfg.cafeteriaPriorityKeys) {
                    key.substringBefore('_', "").toIntOrNull()?.let { add(it) }
                }
            }
        }

        val fetchRes = client.fetchNextWeekOnly(
            username = username,
            password = password,
            gender = gender,
            excludedFacilityKeys = prefs.excludedFacilityKeys,
            extraGroupIds = extraGroupIds
        )
        val activeCafeterias = fetchRes.activeCafeterias
        val nextWeekResults = fetchRes.nextWeekResults
        val cafeteriaErrors = fetchRes.cafeteriaErrors

        val weekStartJalali = nextWeekResults.firstNotNullOfOrNull { it.weekStartJalali }

        val existingEntities = storage.getCafeterias().associateBy { it.compositeKey }
        val activeKeys = activeCafeterias.map { it.compositeKey }.toSet()
        val updatedCafeterias = existingEntities.values
            .filter { it.compositeKey in activeKeys }
            .map { entity ->
                val matched = nextWeekResults.find { it.cafeteria.compositeKey == entity.compositeKey }
                val err = cafeteriaErrors[entity.compositeKey]
                if (matched != null) {
                    entity.copy(
                        hasNextWeekMenu = matched.hasPublishedMenu,
                        nextWeekStartJalali = matched.weekStartJalali ?: entity.nextWeekStartJalali,
                        lastError = null,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else if (err != null) {
                    entity.copy(
                        lastError = err,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                } else {
                    entity
                }
            }
        val missingCafeterias = activeCafeterias
            .filter { it.compositeKey !in existingEntities }
            .map { caf ->
                val matched = nextWeekResults.find { it.cafeteria.compositeKey == caf.compositeKey }
                CafeteriaSummary(
                    compositeKey = caf.compositeKey,
                    id = caf.id,
                    name = caf.name,
                    personGroupId = caf.personGroupId,
                    facilityType = caf.facilityType.name,
                    hasNextWeekMenu = matched?.hasPublishedMenu ?: false,
                    nextWeekStartJalali = matched?.weekStartJalali.orEmpty(),
                    lastError = cafeteriaErrors[caf.compositeKey]
                )
            }
        val toUpsert = updatedCafeterias + missingCafeterias
        if (toUpsert.isNotEmpty()) {
            storage.upsertCafeterias(toUpsert)
        }

        for (res in nextWeekResults) {
            if (res.weekDates.isNotEmpty()) {
                storage.replaceCafeteriaDatesFoods(
                    cafeteriaId = res.cafeteria.id,
                    personGroupId = res.cafeteria.personGroupId,
                    dates = res.weekDates,
                    items = res.foods
                )
            }
        }

        val dailyFoodCafs = activeCafeterias.filter {
            it.facilityType == FacilityType.FOOD && !it.name.contains("مکمل")
        }

        val published = mutableListOf<Cafeteria>()
        val pending = mutableListOf<Cafeteria>()
        val newlyNotified = mutableListOf<Cafeteria>()
        val failedMap = linkedMapOf<Cafeteria, String>()

        val alreadyNotifiedIds = if (weekStartJalali != null) {
            prefs.getNotifiedCafeteriasForWeek(weekStartJalali)
        } else {
            emptySet()
        }

        val resultsByKey = nextWeekResults.associateBy { it.cafeteria.compositeKey }
        for (caf in dailyFoodCafs) {
            val res = resultsByKey[caf.compositeKey]
            val err = cafeteriaErrors[caf.compositeKey]
            if (res == null) {
                if (err != null) failedMap[caf] = err else pending.add(caf)
                continue
            }
            if (res.hasPublishedMenu) {
                published.add(caf)
                if (weekStartJalali != null && caf.id !in alreadyNotifiedIds) {
                    newlyNotified.add(caf)
                    prefs.markCafeteriaNotifiedForWeek(weekStartJalali, caf.id)
                }
            } else {
                pending.add(caf)
            }
        }

        if (weekStartJalali != null && dailyFoodCafs.isNotEmpty() && pending.isEmpty() && failedMap.isEmpty()) {
            prefs.markWeekCompleted(weekStartJalali)
        }

        prefs.lastWednesdayCheckEpochMillis = System.currentTimeMillis()
        prefs.lastWednesdayStatusText = buildWednesdayStatusSummary(
            weekStartJalali = weekStartJalali,
            publishedCount = published.size,
            totalCount = dailyFoodCafs.size
        )

        return WednesdayCheckOutcome(
            weekStartJalali = weekStartJalali,
            totalCafeterias = dailyFoodCafs.size,
            publishedCafeterias = published,
            newlyNotifiedCafeterias = newlyNotified,
            pendingCafeterias = pending,
            failedCafeterias = failedMap
        )
    }

    suspend fun submitReservation(
        item: FoodItem,
        targetReserved: Boolean
    ): ReserveMutationResult {
        val username = prefs.username
        val password = prefs.password
        check(username.isNotBlank() && password.isNotBlank()) {
            "اطلاعات ورود ثبت نشده است."
        }
        val res = client.submitReservation(username, password, item, targetReserved)
        if (res.updatedCredit.isNotBlank()) {
            prefs.userCredit = res.updatedCredit
        }
        if (res.success) {
            val slotKey = AutoReservePlanner.slotKeyForItem(item)
            if (targetReserved) {
                prefs.clearManualCancellation(slotKey)
            } else {
                prefs.recordManualCancellation(slotKey)
            }
        }
        val week = res.updatedWeek
        if (week != null && week.weekDates.isNotEmpty()) {
            storage.replaceCafeteriaDatesFoods(
                cafeteriaId = item.cafeteriaId,
                personGroupId = item.personGroupId,
                dates = week.weekDates,
                items = week.foods
            )
        } else if (res.success) {
            runCatching { syncAllWeeks() }
        }
        return res
    }

    suspend fun buildAutoReservePlan(
        ignoreModeOffForPreview: Boolean = false
    ): AutoReservePlanResult {
        val allFoods = storage.getAllFoods()
        val cafeterias = storage.getCafeterias().map {
            Cafeteria(
                id = it.id,
                name = it.name,
                personGroupId = it.personGroupId,
                facilityType = runCatching { FacilityType.valueOf(it.facilityType) }
                    .getOrDefault(FacilityType.FOOD)
            )
        }
        val todayStr = JalaliCalendar.toJalali(LocalDate.now()).formatSlashAscii()
        val creditRial = JalaliCalendar.parseSignedRial(prefs.userCredit)
        return AutoReservePlanner.plan(
            allItems = allFoods,
            cafeterias = cafeterias,
            todayJalali = todayStr,
            foodConfig = prefs.foodAutoReserveConfig,
            sportConfig = prefs.sportAutoReserveConfig,
            currentCreditRial = creditRial,
            manuallyCancelledSlots = prefs.manualCancelledSlots,
            ignoreModeOffForPreview = ignoreModeOffForPreview,
            breakfastConfig = prefs.breakfastAutoReserveConfig
        )
    }

    suspend fun executeAutoReserveCandidates(
        candidates: List<AutoReserveCandidate>
    ): AutoReserveExecutionReport {
        if (candidates.isEmpty()) {
            return AutoReserveExecutionReport(remainingCreditText = prefs.userCredit)
        }
        val username = prefs.username
        val password = prefs.password
        check(username.isNotBlank() && password.isNotBlank()) {
            "اطلاعات ورود ثبت نشده است."
        }

        val succeeded = mutableListOf<AutoReserveCandidate>()
        val errors = mutableListOf<String>()
        for (candidate in candidates) {
            val res = runCatching {
                client.submitReservation(username, password, candidate.item, targetReserved = true)
            }.getOrElse { err ->
                ReserveMutationResult(false, err.message ?: "خطای شبکه")
            }

            if (res.updatedCredit.isNotBlank()) {
                prefs.userCredit = res.updatedCredit
            }
            val week = res.updatedWeek
            if (week != null && week.weekDates.isNotEmpty()) {
                storage.replaceCafeteriaDatesFoods(
                    cafeteriaId = candidate.item.cafeteriaId,
                    personGroupId = candidate.item.personGroupId,
                    dates = week.weekDates,
                    items = week.foods
                )
            }
            if (res.success) {
                prefs.clearManualCancellation(AutoReservePlanner.slotKeyForItem(candidate.item))
                succeeded.add(candidate)
            } else {
                val dateFa = JalaliCalendar.toPersianDigits(candidate.item.jalaliDate)
                errors.add("$dateFa - ${candidate.item.name}: ${res.message}")
            }
        }

        val report = AutoReserveExecutionReport(
            reservedItems = succeeded,
            skippedOrFailed = errors,
            remainingCreditText = prefs.userCredit
        )
        prefs.lastAutoReserveReportText = formatReportSummary(report)
        return report
    }

    suspend fun evaluateAndExecuteAutoReserve(
        includeOneTapInCheck: Boolean = true
    ): Pair<AutoReserveExecutionReport?, List<AutoReserveCandidate>> {
        val foodMode = prefs.foodAutoReserveConfig.mode
        val sportMode = prefs.sportAutoReserveConfig.mode
        val breakfastMode = prefs.breakfastAutoReserveConfig.mode
        if (foodMode == AutoReserveMode.OFF && sportMode == AutoReserveMode.OFF && breakfastMode == AutoReserveMode.OFF) {
            return null to emptyList()
        }

        val plan = buildAutoReservePlan(ignoreModeOffForPreview = false)
        val fullAutoBatch = buildList {
            if (foodMode == AutoReserveMode.FULL_AUTO) addAll(plan.foodCandidates)
            if (breakfastMode == AutoReserveMode.FULL_AUTO) addAll(plan.breakfastCandidates)
            if (sportMode == AutoReserveMode.FULL_AUTO) addAll(plan.sportCandidates)
        }
        val oneTapBatch = buildList {
            if (includeOneTapInCheck && foodMode == AutoReserveMode.ONE_TAP) addAll(plan.foodCandidates)
            if (includeOneTapInCheck && breakfastMode == AutoReserveMode.ONE_TAP) addAll(plan.breakfastCandidates)
            if (includeOneTapInCheck && sportMode == AutoReserveMode.ONE_TAP) addAll(plan.sportCandidates)
        }

        val report = if (fullAutoBatch.isNotEmpty()) {
            executeAutoReserveCandidates(fullAutoBatch)
        } else {
            null
        }
        prefs.pendingOneTapUniqueKeys = oneTapBatch.map { it.item.uniqueKey }
        return report to oneTapBatch
    }

    suspend fun executePendingOneTap(): AutoReserveExecutionReport {
        val keys = prefs.pendingOneTapUniqueKeys
        if (keys.isEmpty()) {
            return AutoReserveExecutionReport(remainingCreditText = prefs.userCredit)
        }
        val items = storage.getFoodsByUniqueKeys(keys)
            .filter { !it.isReserved && it.isEnabled }
        val candidates = items.map { item ->
            AutoReserveCandidate(
                item = item,
                reasonFa = "رزرو یک‌لمس هوشمند",
                ruleKind = when {
                    item.facilityType != FacilityType.FOOD -> "SPORT"
                    AutoReservePlanner.isBreakfastItem(item) -> "BREAKFAST"
                    else -> "FOOD"
                }
            )
        }
        val report = executeAutoReserveCandidates(candidates)
        prefs.pendingOneTapUniqueKeys = emptyList()
        return report
    }

    private fun formatReportSummary(report: AutoReserveExecutionReport): String {
        val countFa = JalaliCalendar.toPersianDigits(report.reservedItems.size.toString())
        val failPart = if (report.skippedOrFailed.isNotEmpty()) {
            " | ${JalaliCalendar.toPersianDigits(report.skippedOrFailed.size.toString())} مورد ناموفق"
        } else {
            ""
        }
        val creditPart = if (report.remainingCreditText.isNotBlank()) {
            " | اعتبار: ${report.remainingCreditText}"
        } else {
            ""
        }
        return "$countFa مورد رزرو شد$failPart$creditPart"
    }

    suspend fun getReservedFoodsForDate(jalaliDate: String): List<FoodItem> =
        storage.getReservedFoodsForDate(jalaliDate)

    suspend fun logout() {
        client.clearSession()
        prefs.clearAllUserData()
        storage.clearAllFoods()
    }

    private suspend fun persistWeekResults(
        allGenderCafeterias: List<Cafeteria>,
        currentWeek: List<ParsedWeekResult>,
        nextWeek: List<ParsedWeekResult>,
        extraWeeks: List<ParsedWeekResult>,
        cafeteriaErrors: Map<String, String>
    ) {
        val nextByKey = nextWeek.associateBy { it.cafeteria.compositeKey }
        val cafeteriaSummaries = allGenderCafeterias.map { c ->
            val nextRes = nextByKey[c.compositeKey]
            CafeteriaSummary(
                compositeKey = c.compositeKey,
                id = c.id,
                name = c.name,
                personGroupId = c.personGroupId,
                facilityType = c.facilityType.name,
                hasNextWeekMenu = nextRes?.hasPublishedMenu ?: false,
                nextWeekStartJalali = nextRes?.weekStartJalali.orEmpty(),
                lastError = cafeteriaErrors[c.compositeKey],
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        storage.replaceCafeterias(cafeteriaSummaries)

        val combined = currentWeek + nextWeek + extraWeeks
        val allDates = combined.flatMap { it.weekDates }.distinct()
        val allFoods = combined.flatMap { it.foods }
        storage.replaceDatesFoods(allDates, allFoods)
    }

    fun buildCafeteriaWarning(
        cafeterias: List<Cafeteria>,
        errors: Map<String, String>,
        debugSnippet: String = ""
    ): String? {
        if (errors.isEmpty()) return null
        val namesByKey = cafeterias.associate { it.compositeKey to it.name }
        val lines = errors.entries.joinToString("\n") { (key, msg) ->
            "• خطا در ${namesByKey[key] ?: "سلف $key"}: $msg"
        }
        return if (debugSnippet.isNotBlank()) {
            "$lines\n\n[JS]: $debugSnippet"
        } else {
            lines
        }
    }

    private fun buildWednesdayStatusSummary(
        weekStartJalali: String?,
        publishedCount: Int,
        totalCount: Int
    ): String {
        val weekLabel = weekStartJalali?.let { JalaliCalendarSafe.formatWeek(it) } ?: "هفته بعد"
        return "$weekLabel: $publishedCount از $totalCount سلف منتشر شده"
    }

    private object JalaliCalendarSafe {
        fun formatWeek(asciiDate: String): String =
            "هفته ${ir.aut.foodnotifier.util.JalaliCalendar.toPersianDigits(asciiDate)}"
    }
}
