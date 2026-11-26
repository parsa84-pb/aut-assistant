package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.ParsedWeekResult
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
    val cafeteriaErrors: Map<Int, String> = emptyMap()
)

data class NextWeekFetchResult(
    val activeCafeterias: List<Cafeteria>,
    val nextWeekResults: List<ParsedWeekResult>,
    val cafeteriaErrors: Map<Int, String> = emptyMap()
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
            executeGet(RESERVES_URL)
        }

        if (AutFoodParser.isCasLoginPage(reservesResp.first, reservesResp.second)) {
            return AuthResult.Failure("ورود به سامانه تغذیه تکمیل نشد. لطفاً دوباره تلاش کنید.")
        }

        val config = AutFoodParser.parseReservesPageConfig(reservesResp.second)
        cachedConfig = config
        return AuthResult.Success(config)
    }

    suspend fun fetchAllWeeks(
        username: String,
        password: String,
        gender: Gender,
        excludedCafeteriaIds: Set<Int>
    ): MultiWeekFetchResult = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            val config = ensureAuthenticatedLocked(username, password)
            val allCafeterias = fetchCafeteriasLocked(config, Cafeteria.DEFAULT_PERSON_GROUP_ID)
            val activeCafeterias = allCafeterias.filter {
                gender.matchesCafeteriaName(it.name) && it.id !in excludedCafeteriaIds
            }
            if (activeCafeterias.isEmpty()) {
                return@withLock MultiWeekFetchResult(
                    config = config,
                    cafeterias = allCafeterias.filter { gender.matchesCafeteriaName(it.name) },
                    currentWeek = emptyList(),
                    nextWeek = emptyList(),
                    cafeteriaErrors = emptyMap()
                )
            }

            // 1. Initialize server-side session with first succeeding cafeteria
            val cafeteriaErrors = linkedMapOf<Int, String>()
            var initIndex = -1
            for ((idx, cafeteria) in activeCafeterias.withIndex()) {
                val initRes = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
                if (initRes.isSuccess) {
                    initIndex = idx
                    break
                } else {
                    cafeteriaErrors[cafeteria.id] =
                        initRes.exceptionOrNull()?.message ?: "خطای نامشخص"
                }
            }

            if (initIndex == -1) {
                return@withLock MultiWeekFetchResult(
                    config = config,
                    cafeterias = allCafeterias.filter { gender.matchesCafeteriaName(it.name) },
                    currentWeek = emptyList(),
                    nextWeek = emptyList(),
                    cafeteriaErrors = cafeteriaErrors
                )
            }

            val initCaf = activeCafeterias[initIndex]

            // 2. Collect current week (offset 0)
            val resetHtml = executeWeekCursorPost(CURRENT_WEEK_URL, initCaf)
            val currentWeekResults = collectCafeteriasAtCurrentCursorLocked(
                config = config,
                activeCafeterias = activeCafeterias,
                firstCafIndex = initIndex,
                firstHtml = resetHtml,
                cafeteriaErrors = cafeteriaErrors
            )

            // 3. Collect previous week (offset -1) non-fatally for calendar history
            val extraWeeksResults = mutableListOf<ParsedWeekResult>()
            val preHtml = runCatching { executeWeekCursorPost(PRE_WEEK_URL, initCaf) }.getOrNull()
            if (preHtml != null) {
                extraWeeksResults.addAll(
                    collectCafeteriasAtCurrentCursorLocked(
                        config = config,
                        activeCafeterias = activeCafeterias,
                        firstCafIndex = initIndex,
                        firstHtml = preHtml,
                        cafeteriaErrors = null
                    )
                )
            }

            // 4. Reset to current week, then advance to next week (offset +1)
            executeWeekCursorPost(CURRENT_WEEK_URL, initCaf)
            val firstNextHtml = executeWeekCursorPost(NEXT_WEEK_URL, initCaf)
            val nextWeekResults = collectCafeteriasAtCurrentCursorLocked(
                config = config,
                activeCafeterias = activeCafeterias,
                firstCafIndex = initIndex,
                firstHtml = firstNextHtml,
                cafeteriaErrors = cafeteriaErrors
            )

            // 5. Also check week +2 non-fatally in case two future weeks are published
            val secondNextHtml = runCatching { executeWeekCursorPost(NEXT_WEEK_URL, initCaf) }.getOrNull()
            if (secondNextHtml != null) {
                extraWeeksResults.addAll(
                    collectCafeteriasAtCurrentCursorLocked(
                        config = config,
                        activeCafeterias = activeCafeterias,
                        firstCafIndex = initIndex,
                        firstHtml = secondNextHtml,
                        cafeteriaErrors = null
                    )
                )
            }

            MultiWeekFetchResult(
                config = config,
                cafeterias = allCafeterias.filter { gender.matchesCafeteriaName(it.name) },
                currentWeek = currentWeekResults,
                nextWeek = nextWeekResults,
                extraWeeks = extraWeeksResults,
                cafeteriaErrors = cafeteriaErrors
            )
        }
    }

    private fun collectCafeteriasAtCurrentCursorLocked(
        config: ReservesPageConfig,
        activeCafeterias: List<Cafeteria>,
        firstCafIndex: Int,
        firstHtml: String,
        cafeteriaErrors: MutableMap<Int, String>?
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
                    cafeteriaErrors?.putIfAbsent(cafeteria.id, err.message ?: "خطا در دریافت")
                }
            )
        }
        return results
    }

    suspend fun fetchNextWeekOnly(
        username: String,
        password: String,
        gender: Gender,
        excludedCafeteriaIds: Set<Int>
    ): NextWeekFetchResult = withContext(Dispatchers.IO) {
        sessionMutex.withLock {
            val config = ensureAuthenticatedLocked(username, password)
            val allCafeterias = fetchCafeteriasLocked(config, Cafeteria.DEFAULT_PERSON_GROUP_ID)
            val activeCafeterias = allCafeterias.filter {
                gender.matchesCafeteriaName(it.name) && it.id !in excludedCafeteriaIds
            }
            if (activeCafeterias.isEmpty()) {
                return@withLock NextWeekFetchResult(emptyList(), emptyList(), emptyMap())
            }

            val cafeteriaErrors = linkedMapOf<Int, String>()
            var initCafeteria: Cafeteria? = null
            for (cafeteria in activeCafeterias) {
                val initRes = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
                if (initRes.isSuccess) {
                    initCafeteria = cafeteria
                    break
                } else {
                    cafeteriaErrors[cafeteria.id] =
                        initRes.exceptionOrNull()?.message ?: "خطای نامشخص"
                }
            }

            if (initCafeteria == null) {
                return@withLock NextWeekFetchResult(activeCafeterias, emptyList(), cafeteriaErrors)
            }

            executeWeekCursorPost(CURRENT_WEEK_URL, initCafeteria)
            val firstNextHtml = executeWeekCursorPost(NEXT_WEEK_URL, initCafeteria)

            val nextWeekResults = mutableListOf<ParsedWeekResult>()
            nextWeekResults.add(AutFoodParser.parseWeekHtml(firstNextHtml, initCafeteria))
            for (cafeteria in activeCafeterias) {
                if (cafeteria.id == initCafeteria.id) continue
                val res = runCatching { fetchReservePageHtmlLocked(config, cafeteria) }
                res.fold(
                    onSuccess = { html ->
                        nextWeekResults.add(AutFoodParser.parseWeekHtml(html, cafeteria))
                    },
                    onFailure = { err ->
                        cafeteriaErrors.putIfAbsent(cafeteria.id, err.message ?: "خطا در دریافت")
                    }
                )
            }

            NextWeekFetchResult(activeCafeterias, nextWeekResults, cafeteriaErrors)
        }
    }

    private fun ensureAuthenticatedLocked(username: String, password: String): ReservesPageConfig {
        val probe = executeGet(RESERVES_URL)
        if (!AutFoodParser.isCasLoginPage(probe.first, probe.second)) {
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
        personGroupId: Int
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
            val parsed = AutFoodParser.parseCafeteriasJson(response, personGroupId)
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
        const val GET_RESTAURANTS_URL = "$BASE_URL/Reserves/GetRestaurantByPersonGroup"
        const val GET_RESERVE_PAGE_URL = "$BASE_URL/Reserves/GetReservePage"
        const val PRE_WEEK_URL = "$BASE_URL/Reserves/GetPreReservePage"
        const val CURRENT_WEEK_URL = "$BASE_URL/Reserves/GetCurrentReservePage"
        const val NEXT_WEEK_URL = "$BASE_URL/Reserves/GetNextReservePage"

        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Mobile Safari/537.36"
    }
}
