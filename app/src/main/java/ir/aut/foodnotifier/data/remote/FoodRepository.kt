package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.local.AppDatabase
import ir.aut.foodnotifier.data.local.CafeteriaEntity
import ir.aut.foodnotifier.data.local.FoodItemEntity
import ir.aut.foodnotifier.data.local.SecurePrefs
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.ParsedWeekResult
import ir.aut.foodnotifier.data.model.ReserveMutationResult
import ir.aut.foodnotifier.data.model.WednesdayCheckOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class LoginSyncOutcome(
    val authResult: AuthResult,
    val syncWarning: String? = null
)

class FoodRepository(
    private val database: AppDatabase,
    private val prefs: SecurePrefs,
    private val client: AutFoodClient
) {
    private val dao = database.foodDao()

    fun observeAllFoods(): Flow<List<FoodItem>> =
        dao.observeAllFoods().map { list -> list.map { it.toDomain() } }

    fun observeCafeterias(): Flow<List<CafeteriaEntity>> =
        dao.observeCafeterias()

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

        val fetchRes = client.fetchNextWeekOnly(
            username = username,
            password = password,
            gender = gender,
            excludedFacilityKeys = prefs.excludedFacilityKeys
        )
        val activeCafeterias = fetchRes.activeCafeterias
        val nextWeekResults = fetchRes.nextWeekResults
        val cafeteriaErrors = fetchRes.cafeteriaErrors

        val weekStartJalali = nextWeekResults.firstNotNullOfOrNull { it.weekStartJalali }

        val existingEntities = dao.getCafeterias()
            .filter { it.facilityType == FacilityType.FOOD.name && !it.name.contains("مکمل") }
            .associateBy { it.compositeKey }
        val updatedCafeterias = existingEntities.values.map { entity ->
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
        if (updatedCafeterias.isNotEmpty()) {
            dao.upsertCafeterias(updatedCafeterias)
        } else {
            dao.upsertCafeterias(
                activeCafeterias.map { caf ->
                    val matched = nextWeekResults.find { it.cafeteria.compositeKey == caf.compositeKey }
                    CafeteriaEntity(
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
            )
        }

        val nextDates = nextWeekResults.flatMap { it.weekDates }.distinct()
        val nextFoods = nextWeekResults.flatMap { it.foods }.map(FoodItemEntity::fromDomain)
        dao.replaceDatesFoodsByType(FacilityType.FOOD.name, nextDates, nextFoods)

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
        for (caf in activeCafeterias) {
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

        if (weekStartJalali != null && activeCafeterias.isNotEmpty() && pending.isEmpty() && failedMap.isEmpty()) {
            prefs.markWeekCompleted(weekStartJalali)
        }

        prefs.lastWednesdayCheckEpochMillis = System.currentTimeMillis()
        prefs.lastWednesdayStatusText = buildWednesdayStatusSummary(
            weekStartJalali = weekStartJalali,
            publishedCount = published.size,
            totalCount = activeCafeterias.size
        )

        return WednesdayCheckOutcome(
            weekStartJalali = weekStartJalali,
            totalCafeterias = activeCafeterias.size,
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
        val week = res.updatedWeek
        if (week != null && week.weekDates.isNotEmpty()) {
            dao.replaceCafeteriaDatesFoods(
                cafeteriaId = item.cafeteriaId,
                personGroupId = item.personGroupId,
                dates = week.weekDates,
                items = week.foods.map(FoodItemEntity::fromDomain)
            )
        } else if (res.success) {
            runCatching { syncAllWeeks() }
        }
        return res
    }

    suspend fun getReservedFoodsForDate(jalaliDate: String): List<FoodItem> =
        dao.getReservedFoodsForDate(jalaliDate).map { it.toDomain() }

    suspend fun logout() {
        client.clearSession()
        prefs.clearAllUserData()
        dao.clearAllFoods()
        dao.clearCafeterias()
    }

    private suspend fun persistWeekResults(
        allGenderCafeterias: List<Cafeteria>,
        currentWeek: List<ParsedWeekResult>,
        nextWeek: List<ParsedWeekResult>,
        extraWeeks: List<ParsedWeekResult>,
        cafeteriaErrors: Map<String, String>
    ) {
        val nextByKey = nextWeek.associateBy { it.cafeteria.compositeKey }
        val cafeteriaEntities = allGenderCafeterias.map { c ->
            val nextRes = nextByKey[c.compositeKey]
            CafeteriaEntity(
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
        dao.clearCafeterias()
        dao.upsertCafeterias(cafeteriaEntities)

        val combined = currentWeek + nextWeek + extraWeeks
        val allDates = combined.flatMap { it.weekDates }.distinct()
        val allFoods = combined
            .flatMap { it.foods }
            .map(FoodItemEntity::fromDomain)
        dao.replaceDatesFoods(allDates, allFoods)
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
