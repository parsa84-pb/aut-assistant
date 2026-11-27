package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.ParsedWeekResult
import ir.aut.foodnotifier.data.model.ReserveMutationResult
import ir.aut.foodnotifier.data.model.ReservesPageConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

sealed class AuthResult {
    data class Success(val config: ReservesPageConfig) : AuthResult()
    data class Failure(val message: String, val isCaptcha: Boolean = false) : AuthResult()
}

data class MultiWeekFetchResult(
    val config: ReservesPageConfig,
    val cafeterias: List<Cafeteria>,
    val currentWeek: List<ParsedWeekResult>,
    val nextWeek: List<ParsedWeekResult>,
    val extraWeeks: List<ParsedWeekResult> = emptyList(),
    val cafeteriaErrors: Map<String, String> = emptyMap()
)

data class NextWeekFetchResult(
    val activeCafeterias: List<Cafeteria>,
    val nextWeekResults: List<ParsedWeekResult>,
    val cafeteriaErrors: Map<String, String> = emptyMap()
)

private class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host
        val list = store.getOrPut(host) { mutableListOf() }
        synchronized(list) {
            val now = System.currentTimeMillis()
            list.removeAll { it.expiresAt < now }
            for (incoming in cookies) {
                list.removeAll { it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path }
                if (incoming.expiresAt >= now) {
                    list.add(incoming)
                }
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val result = mutableListOf<Cookie>()
        for ((_, list) in store) {
            synchronized(list) {
                list.removeAll { it.expiresAt < now }
                for (cookie in list) {
                    if (cookie.matches(url)) {
                        result.add(cookie)
                    }
                }
            }
        }
        return result
    }

    fun clear() {
        store.clear()
    }
}

class AutFoodClient {

    private val cookieJar = InMemoryCookieJar()
    private val sessionMutex = Mutex()

    private val httpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedConfig: ReservesPageConfig? = null

    fun clearSession() {
        cookieJar.clear()
        cachedConfig = null
    }

    suspend fun login(username: String, password: String): AuthResult = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            loginLocked(username, password)
        }
    }

    private fun loginLocked(username: String, password: String): AuthResult {
        cookieJar.clear()
        val initialResp = executeGet(RESERVES_URL)
        if (!AutFoodParser.isCasLoginPage(initialResp.first, initialResp.second)) {
            val config = AutFoodParser.parseReservesPageConfig(initialResp.second)
            cachedConfig = config
            return AuthResult.Success(config)
        }

        val form = AutFoodParser.parseCasLoginForm(initialResp.first, initialResp.second)
            ?: return AuthResult.Failure("ساختار صفحه ورود سامانه یکپارچه قابل تشخیص نبود.")

        if (form.hasCaptcha) {
            return AuthResult.Failure(
                "صفحه ورود دارای کپچا است و امکان ورود خودکار وجود ندارد.",
                isCaptcha = true
            )
        }

        val formBuilder = FormBody.Builder()
            .add("username", username)
            .add("password", password)
            .add("submit", "ورود")
        for ((k, v) in form.hiddenFields) {
            formBuilder.add(k, v)
        }

        val postReq = Request.Builder()
            .url(form.actionUrl)
            .post(formBuilder.build())
            .header("User-Agent", USER_AGENT)
            .header("Referer", initialResp.first)
            .build()

        val (postFinalUrl, postFinalHtml) = httpClient.newCall(postReq).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && resp.code !in 300..399) {
                return AuthResult.Failure("خطا در ارتباط با سامانه احراز هویت (کد ${resp.code})")
            }
            finalUrl to body
        }

        if (AutFoodParser.isCasLoginPage(postFinalUrl, postFinalHtml)) {
            val err = AutFoodParser.parseCasErrorMessage(postFinalHtml)
                ?: "نام کاربری یا رمز عبور اشتباه است."
            return AuthResult.Failure(err)
        }

        val reservesResp = if (postFinalUrl.contains("/Reserves", ignoreCase = true)) {
            postFinalUrl to postFinalHtml
        } else {
            val firstGet = executeGet(RESERVES_URL)
            if (!firstGet.first.contains("/Reserves", ignoreCase = true)) {
                executeGet(RESERVES_URL)
            } else {
                firstGet
            }
        }

        if (AutFoodParser.isCasLoginPage(reservesResp.first, reservesResp.second)) {
            return AuthResult.Failure("ورود به سامانه تغذیه تکمیل نشد. لطفاً دوباره تلاش کنید.")
        }

        var config = AutFoodParser.parseReservesPageConfig(reservesResp.second)
        if (config.personGroups.isEmpty()) {
            val retryRes = executeGet(RESERVES_URL)
            if (!AutFoodParser.isCasLoginPage(retryRes.first, retryRes.second)) {
                config = AutFoodParser.parseReservesPageConfig(retryRes.second)
            }
        }
        cachedConfig = config
        return AuthResult.Success(config)
    }

    suspend fun fetchAllWeeks(
        username: String,
        password: String,
        gender: Gender,
        excludedFacilityKeys: Set<String>
    ): MultiWeekFetchResult = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            val config = ensureAuthenticatedLocked(username, password)
            val groupsToFetch = resolveActiveGroups(config, gender)

            val allDiscoveredCafeterias = mutableListOf<Cafeteria>()
            val currentWeekResults = mutableListOf<ParsedWeekResult>()
            val nextWeekResults = mutableListOf<ParsedWeekResult>()
            val extraWeeksResults = mutableListOf<ParsedWeekResult>()
            val cafeteriaErrors = linkedMapOf<String, String>()

            for ((groupId, groupLabel, facilityType) in groupsToFetch) {
                val rawCafs = runCatching {
                    fetchCafeteriasLocked(config, groupId, facilityType)
                }.getOrElse { emptyList() }

                val isMokammel = groupLabel.contains("مکمل")
                val groupCafs = if (isMokammel) {
                    rawCafs.map { caf ->
                        if (caf.name.contains("مکمل")) caf else caf.copy(name = "${caf.name} (غذای مکمل)")
                    }
                } else {
                    rawCafs
                }

                val genderCafs = if (facilityType == FacilityType.FOOD) {
                    groupCafs.filter { gender.matchesCafeteriaName(it.name) }
                } else {
                    groupCafs
                }
                allDiscoveredCafeterias.addAll(genderCafs)

                val activeGroupCafs = genderCafs.filter {
                    it.compositeKey !in excludedFacilityKeys && it.id.toString() !in excludedFacilityKeys
                }
                if (activeGroupCafs.isEmpty()) continue

                // 1. Initialize server-side session for this PersonGroup with first succeeding facility
                var initIndex = -1
                for ((idx, cafeteria) in activeGroupCafs.withIndex()) {
                    val initRes = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
                    if (initRes.isSuccess) {
                        initIndex = idx
                        break
                    } else {
                        cafeteriaErrors[cafeteria.compositeKey] =
                            initRes.exceptionOrNull()?.message ?: "خطای نامشخص"
                    }
                }
                if (initIndex == -1) continue

                val initCaf = activeGroupCafs[initIndex]

                // 2. Collect current week (offset 0)
                val resetHtml = runCatching { executeWeekCursorPost(CURRENT_WEEK_URL, initCaf) }
                if (resetHtml.isSuccess) {
                    currentWeekResults.addAll(
                        collectCafeteriasAtCurrentCursorLocked(
                            config = config,
                            activeCafeterias = activeGroupCafs,
                            firstCafIndex = initIndex,
                            firstHtml = resetHtml.getOrThrow(),
                            cafeteriaErrors = cafeteriaErrors
                        )
                    )
                } else {
                    cafeteriaErrors[initCaf.compositeKey] = resetHtml.exceptionOrNull()?.message ?: "خطا در دریافت هفته جاری"
                }

                // 3. Collect previous week (offset -1) non-fatally for calendar history
                val preHtml = runCatching { executeWeekCursorPost(PRE_WEEK_URL, initCaf) }.getOrNull()
                if (preHtml != null) {
                    extraWeeksResults.addAll(
                        collectCafeteriasAtCurrentCursorLocked(
                            config = config,
                            activeCafeterias = activeGroupCafs,
                            firstCafIndex = initIndex,
                            firstHtml = preHtml,
                            cafeteriaErrors = null
                        )
                    )
                }

                // 4. Reset to current week, then advance to next week (offset +1)
                runCatching {
                    executeWeekCursorPost(CURRENT_WEEK_URL, initCaf)
                    val firstNextHtml = executeWeekCursorPost(NEXT_WEEK_URL, initCaf)
                    nextWeekResults.addAll(
                        collectCafeteriasAtCurrentCursorLocked(
                            config = config,
                            activeCafeterias = activeGroupCafs,
                            firstCafIndex = initIndex,
                            firstHtml = firstNextHtml,
                            cafeteriaErrors = cafeteriaErrors
                        )
                    )
                }.onFailure { err ->
                    cafeteriaErrors.putIfAbsent(initCaf.compositeKey, err.message ?: "خطا در دریافت هفته بعد")
                }

                // 5. Also check week +2 non-fatally in case two future weeks are published
                val secondNextHtml = runCatching { executeWeekCursorPost(NEXT_WEEK_URL, initCaf) }.getOrNull()
                if (secondNextHtml != null) {
                    extraWeeksResults.addAll(
                        collectCafeteriasAtCurrentCursorLocked(
                            config = config,
                            activeCafeterias = activeGroupCafs,
                            firstCafIndex = initIndex,
                            firstHtml = secondNextHtml,
                            cafeteriaErrors = null
                        )
                    )
                }
            }

            MultiWeekFetchResult(
                config = config,
                cafeterias = allDiscoveredCafeterias.distinctBy { it.compositeKey },
                currentWeek = currentWeekResults,
                nextWeek = nextWeekResults,
                extraWeeks = extraWeeksResults,
                cafeteriaErrors = cafeteriaErrors
            )
        }
    }

    suspend fun submitReservation(
        username: String,
        password: String,
        item: FoodItem,
        targetReserved: Boolean
    ): ReserveMutationResult = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            val config = ensureAuthenticatedLocked(username, password)
            val caf = Cafeteria(
                id = item.cafeteriaId,
                name = item.cafeteriaName,
                personGroupId = item.personGroupId,
                facilityType = item.facilityType
            )

            // Position server session on target (personGroupId, restId) and locate target week HTML
            val initialHtml = fetchReservePageHtmlLocked(config, caf)
            val locatedHtml = locateWeekHtmlContainingDateLocked(caf, item.jalaliDate, initialHtml)
                ?: throw IOException("برنامه روز ${item.jalaliDate} برای «${item.cafeteriaName}» در سامانه یافت نشد.")

            val lookup = AutFoodParser.findReservePayloadForItem(locatedHtml, item, targetReserved)
                ?: throw IOException("آیتم «${item.name}» در صفحه فعلی سامانه پیدا نشد.")

            if (lookup.alreadyInDesiredState) {
                return@withLock ReserveMutationResult(
                    success = true,
                    message = if (targetReserved) "این مورد از قبل رزرو شده است." else "این مورد از قبل رزرو نشده است.",
                    updatedWeek = AutFoodParser.parseWeekHtml(locatedHtml, caf)
                )
            }

            val body = FormBody.Builder()
                .add("DataId[]", lookup.dataString)
                .add("type", "Index")
                .add("personGroupId", caf.personGroupId.toString())
                .add("restId", caf.id.toString())
                .add("firstEWalletId", config.defaultWalletId.ifBlank { "1" })
                .build()

            val responseHtml = executeAjaxPost(RESERVE_SUBMIT_URL, body)
            val (success, serverMsg, updatedCredit) = AutFoodParser.parseReserveActionResponse(responseHtml)
            var parsedWeek = AutFoodParser.parseWeekHtml(responseHtml, caf)
                .takeIf { it.weekDates.contains(item.jalaliDate) }

            // If /Reserves/Index returned a different week cursor (e.g. Week 0), explicitly re-fetch the target week
            if (parsedWeek == null) {
                val freshInitial = runCatching { fetchReservePageHtmlLocked(config, caf) }.getOrNull()
                if (freshInitial != null) {
                    val freshTargetHtml = locateWeekHtmlContainingDateLocked(caf, item.jalaliDate, freshInitial)
                    if (freshTargetHtml != null) {
                        parsedWeek = AutFoodParser.parseWeekHtml(freshTargetHtml, caf)
                            .takeIf { it.weekDates.isNotEmpty() }
                    }
                }
            }

            ReserveMutationResult(
                success = success,
                message = serverMsg,
                updatedCredit = updatedCredit,
                updatedWeek = parsedWeek
            )
        }
    }

    private fun locateWeekHtmlContainingDateLocked(
        caf: Cafeteria,
        targetJalaliDate: String,
        week0Html: String
    ): String? {
        if (AutFoodParser.parseWeekHtml(week0Html, caf).weekDates.contains(targetJalaliDate)) {
            return week0Html
        }
        val curHtml = runCatching { executeWeekCursorPost(CURRENT_WEEK_URL, caf) }.getOrNull()
        if (curHtml != null && AutFoodParser.parseWeekHtml(curHtml, caf).weekDates.contains(targetJalaliDate)) {
            return curHtml
        }
        val preHtml = runCatching { executeWeekCursorPost(PRE_WEEK_URL, caf) }.getOrNull()
        if (preHtml != null && AutFoodParser.parseWeekHtml(preHtml, caf).weekDates.contains(targetJalaliDate)) {
            return preHtml
        }
        runCatching { executeWeekCursorPost(CURRENT_WEEK_URL, caf) }
        val nextHtml = runCatching { executeWeekCursorPost(NEXT_WEEK_URL, caf) }.getOrNull()
        if (nextHtml != null && AutFoodParser.parseWeekHtml(nextHtml, caf).weekDates.contains(targetJalaliDate)) {
            return nextHtml
        }
        val next2Html = runCatching { executeWeekCursorPost(NEXT_WEEK_URL, caf) }.getOrNull()
        if (next2Html != null && AutFoodParser.parseWeekHtml(next2Html, caf).weekDates.contains(targetJalaliDate)) {
            return next2Html
        }
        return null
    }

    private fun resolveActiveGroups(
        config: ReservesPageConfig,
        gender: Gender
    ): List<Triple<Int, String, FacilityType>> = resolveActiveGroupsForConfig(config, gender)

    private fun resolveWednesdayFoodGroupId(
        config: ReservesPageConfig,
        gender: Gender
    ): Int {
        val primary = config.personGroups.entries.firstOrNull { (_, label) ->
            FacilityType.fromGroupOrName(label) == FacilityType.FOOD &&
                !label.contains("مکمل") &&
                gender.matchesCafeteriaName(label)
        }?.key
        return primary ?: Cafeteria.DEFAULT_PERSON_GROUP_ID
    }

    private fun collectCafeteriasAtCurrentCursorLocked(
        config: ReservesPageConfig,
        activeCafeterias: List<Cafeteria>,
        firstCafIndex: Int,
        firstHtml: String,
        cafeteriaErrors: MutableMap<String, String>?
    ): List<ParsedWeekResult> {
        val results = mutableListOf<ParsedWeekResult>()
        results.add(AutFoodParser.parseWeekHtml(firstHtml, activeCafeterias[firstCafIndex]))
        for (idx in activeCafeterias.indices) {
            if (idx == firstCafIndex) continue
            val cafeteria = activeCafeterias[idx]
            val res = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
            res.fold(
                onSuccess = { html ->
                    results.add(AutFoodParser.parseWeekHtml(html, cafeteria))
                },
                onFailure = { err ->
                    cafeteriaErrors?.putIfAbsent(cafeteria.compositeKey, err.message ?: "خطا در دریافت")
                }
            )
        }
        return results
    }

    suspend fun fetchNextWeekOnly(
        username: String,
        password: String,
        gender: Gender,
        excludedFacilityKeys: Set<String>,
        extraGroupIds: Set<Int> = emptySet()
    ): NextWeekFetchResult = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            val config = ensureAuthenticatedLocked(username, password)
            val primaryGroupId = resolveWednesdayFoodGroupId(config, gender)
            val groupIdsToCheck = buildList {
                add(primaryGroupId)
                for (extraId in extraGroupIds) {
                    if (extraId != primaryGroupId && extraId in config.personGroups) {
                        add(extraId)
                    }
                }
            }

            val allActiveCafeterias = mutableListOf<Cafeteria>()
            val allNextWeekResults = mutableListOf<ParsedWeekResult>()
            val cafeteriaErrors = linkedMapOf<String, String>()

            for (groupId in groupIdsToCheck) {
                val groupLabel = config.personGroups[groupId].orEmpty()
                val facilityType = FacilityType.fromGroupOrName(groupLabel)
                if (facilityType != FacilityType.FOOD &&
                    groupLabel.isNotBlank() &&
                    !gender.matchesCafeteriaName(groupLabel)
                ) {
                    continue
                }

                val isSupplementary = facilityType == FacilityType.FOOD && groupLabel.contains("مکمل")
                val rawGroupCafs = runCatching {
                    fetchCafeteriasLocked(config, groupId, facilityType)
                }.getOrElse { emptyList() }

                val normalizedGroupCafs = rawGroupCafs.map { caf ->
                    if (isSupplementary && !caf.name.contains("مکمل")) {
                        caf.copy(name = "${caf.name} (غذای مکمل)")
                    } else {
                        caf
                    }
                }

                val activeCafeterias = normalizedGroupCafs.filter {
                    val genderOk = facilityType != FacilityType.FOOD || gender.matchesCafeteriaName(it.name)
                    genderOk &&
                        it.compositeKey !in excludedFacilityKeys &&
                        it.id.toString() !in excludedFacilityKeys
                }
                if (activeCafeterias.isEmpty()) continue
                allActiveCafeterias.addAll(activeCafeterias)

                var initCafeteria: Cafeteria? = null
                for (cafeteria in activeCafeterias) {
                    val initRes = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
                    if (initRes.isSuccess) {
                        initCafeteria = cafeteria
                        break
                    } else {
                        cafeteriaErrors[cafeteria.compositeKey] =
                            initRes.exceptionOrNull()?.message ?: "خطای نامشخص"
                    }
                }

                if (initCafeteria == null) continue

                executeWeekCursorPost(CURRENT_WEEK_URL, initCafeteria)
                val firstNextHtml = runCatching {
                    executeWeekCursorPost(NEXT_WEEK_URL, initCafeteria)
                }.getOrElse { err ->
                    cafeteriaErrors.putIfAbsent(
                        initCafeteria.compositeKey,
                        err.message ?: "خطا در دریافت هفته بعد"
                    )
                    null
                } ?: continue

                allNextWeekResults.add(AutFoodParser.parseWeekHtml(firstNextHtml, initCafeteria))
                for (cafeteria in activeCafeterias) {
                    if (cafeteria.compositeKey == initCafeteria.compositeKey) continue
                    val res = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
                    res.fold(
                        onSuccess = { html ->
                            allNextWeekResults.add(AutFoodParser.parseWeekHtml(html, cafeteria))
                        },
                        onFailure = { err ->
                            cafeteriaErrors.putIfAbsent(
                                cafeteria.compositeKey,
                                err.message ?: "خطا در دریافت"
                            )
                        }
                    )
                }
            }

            NextWeekFetchResult(
                activeCafeterias = allActiveCafeterias.distinctBy { it.compositeKey },
                nextWeekResults = allNextWeekResults,
                cafeteriaErrors = cafeteriaErrors
            )
        }
    }

    private fun ensureAuthenticatedLocked(username: String, password: String): ReservesPageConfig {
        var probe = executeGet(RESERVES_URL)
        if (!AutFoodParser.isCasLoginPage(probe.first, probe.second)) {
            if (!probe.first.contains("/Reserves", ignoreCase = true)) {
                probe = executeGet(RESERVES_URL)
            }
            val cfg = AutFoodParser.parseReservesPageConfig(probe.second)
            cachedConfig = cfg
            return cfg
        }
        return when (val res = loginLocked(username, password)) {
            is AuthResult.Success -> res.config
            is AuthResult.Failure -> throw IOException(res.message)
        }
    }

    private fun fetchCafeteriasLocked(
        config: ReservesPageConfig,
        personGroupId: Int,
        facilityType: FacilityType = FacilityType.FOOD
    ): List<Cafeteria> {
        val candidates = listOf(config.personGroupParamName, "personGroupId", "PersonGroupId")
            .distinct()
        for (paramName in candidates) {
            val body = FormBody.Builder()
                .add(paramName, personGroupId.toString())
                .build()
            val response = runCatching {
                executeAjaxPost(GET_RESTAURANTS_URL, body)
            }.getOrNull() ?: continue
            val parsed = AutFoodParser.parseCafeteriasJson(response, personGroupId, facilityType)
            if (parsed.isNotEmpty()) return parsed
        }
        throw IOException("دریافت لیست سلف‌ها از سامانه ناموفق بود.")
    }

    private fun fetchReservePageHtmlLocked(
        config: ReservesPageConfig,
        cafeteria: Cafeteria
    ): String {
        val paramCombinations = buildList {
            add(
                mapOf(
                    "restId" to cafeteria.id.toString(),
                    "personGroupId" to cafeteria.personGroupId.toString(),
                    "isKiosk" to "false"
                )
            )
            if (config.extractedReserveKeys.size == 2) {
                add(
                    mapOf(
                        config.extractedReserveKeys[0] to cafeteria.personGroupId.toString(),
                        config.extractedReserveKeys[1] to cafeteria.id.toString()
                    )
                )
                add(
                    mapOf(
                        config.extractedReserveKeys[0] to cafeteria.id.toString(),
                        config.extractedReserveKeys[1] to cafeteria.personGroupId.toString()
                    )
                )
            }
            if (config.reservePageIncludesPersonGroup) {
                add(
                    mapOf(
                        config.personGroupParamName to cafeteria.personGroupId.toString(),
                        config.restaurantParamName to cafeteria.id.toString()
                    )
                )
            } else {
                add(mapOf(config.restaurantParamName to cafeteria.id.toString()))
            }
            add(
                mapOf(
                    "personGroupId" to cafeteria.personGroupId.toString(),
                    "selectedRestaurantId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "selectedPersonGroupId" to cafeteria.personGroupId.toString(),
                    "restaurantId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "personGroupId" to cafeteria.personGroupId.toString(),
                    "restaurantId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "PersonGroup" to cafeteria.personGroupId.toString(),
                    "Restaurant" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "groupId" to cafeteria.personGroupId.toString(),
                    "restaurantId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "personGroupId" to cafeteria.personGroupId.toString(),
                    "restId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "selectedGroupId" to cafeteria.personGroupId.toString(),
                    "selectedRestaurantId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "personGroupId" to cafeteria.personGroupId.toString(),
                    "selfId" to cafeteria.id.toString()
                )
            )
            add(
                mapOf(
                    "personGroupId" to cafeteria.personGroupId.toString(),
                    "restaurantId" to cafeteria.id.toString(),
                    "week" to "0"
                )
            )
            add(mapOf("selectedRestaurantId" to cafeteria.id.toString()))
            add(mapOf("restaurantId" to cafeteria.id.toString()))
        }.distinct()

        var lastError: Throwable? = null
        var lastBodyPreview = ""
        for (params in paramCombinations) {
            val form = FormBody.Builder()
            for ((k, v) in params) {
                form.add(k, v)
            }
            val result = runCatching {
                executeAjaxPost(GET_RESERVE_PAGE_URL, form.build())
            }
            val html = result.getOrNull()
            if (html != null && html.isNotBlank() && !html.contains("Server Error in '/'")) {
                return html
            }
            if (html != null) {
                lastBodyPreview = html.take(120)
            }
            lastError = result.exceptionOrNull()
        }
        val reason = lastError?.message ?: lastBodyPreview.ifBlank { "پاسخ خالی از سرور" }
        throw IOException("($reason)", lastError)
    }

    private fun executeGet(url: String): Pair<String, String> {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", USER_AGENT)
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && resp.code !in 300..399) {
                throw IOException("HTTP ${resp.code} while requesting $url")
            }
            finalUrl to body
        }
    }

    private fun executeWeekCursorPost(url: String, cafeteria: Cafeteria): String {
        val body = FormBody.Builder()
            .add("restId", cafeteria.id.toString())
            .add("personGroupId", cafeteria.personGroupId.toString())
            .add("isKiosk", "false")
            .build()
        return executeAjaxPost(url, body)
    }

    private fun executeAjaxPost(url: String, formBody: FormBody): String {
        val req = if (formBody.size == 0) {
            Request.Builder()
                .url(url)
                .post("".toRequestBody("application/x-www-form-urlencoded; charset=UTF-8".toMediaType()))
        } else {
            Request.Builder()
                .url(url)
                .post(formBody)
        }
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html, application/json, */*; q=0.01")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", BASE_URL)
            .header("Referer", RESERVES_URL)
            .build()

        return httpClient.newCall(req).execute().use { resp ->
            val finalUrl = resp.request.url.toString()
            val body = resp.body?.string().orEmpty()
            if (AutFoodParser.isCasLoginPage(finalUrl, body)) {
                throw IOException("Session expired during AJAX call")
            }
            if (!resp.isSuccessful) {
                val errPreview = org.jsoup.Jsoup.parse(body).text()
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                    .take(160)
                val suffix = if (errPreview.isNotBlank()) " ($errPreview)" else ""
                throw IOException("HTTP ${resp.code} on $url$suffix")
            }
            body
        }
    }

    companion object {
        const val BASE_URL = "https://food.aut.ac.ir"
        const val RESERVES_URL = "$BASE_URL/Reserves"
        const val RESERVE_SUBMIT_URL = "$BASE_URL/Reserves/Index"
        const val GET_RESTAURANTS_URL = "$BASE_URL/Reserves/GetRestaurantByPersonGroup"
        const val GET_RESERVE_PAGE_URL = "$BASE_URL/Reserves/GetReservePage"
        const val PRE_WEEK_URL = "$BASE_URL/Reserves/GetPreReservePage"
        const val CURRENT_WEEK_URL = "$BASE_URL/Reserves/GetCurrentReservePage"
        const val NEXT_WEEK_URL = "$BASE_URL/Reserves/GetNextReservePage"

        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"

        fun resolveActiveGroupsForConfig(
            config: ReservesPageConfig,
            gender: Gender
        ): List<Triple<Int, String, FacilityType>> {
            if (config.personGroups.isEmpty()) {
                return listOf(Triple(Cafeteria.DEFAULT_PERSON_GROUP_ID, "دانشجویان روزانه", FacilityType.FOOD))
            }
            val result = mutableListOf<Triple<Int, String, FacilityType>>()
            for ((groupId, label) in config.personGroups) {
                val type = FacilityType.fromGroupOrName(label)
                if (gender.matchesCafeteriaName(label)) {
                    result.add(Triple(groupId, label, type))
                }
            }
            return if (result.isNotEmpty()) {
                result.distinctBy { it.first }
            } else {
                listOf(Triple(Cafeteria.DEFAULT_PERSON_GROUP_ID, "دانشجویان روزانه", FacilityType.FOOD))
            }
        }
    }
}
