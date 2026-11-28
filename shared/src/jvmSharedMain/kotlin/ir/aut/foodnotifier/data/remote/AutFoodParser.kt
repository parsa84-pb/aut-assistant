package ir.aut.foodnotifier.data.remote

import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.ParsedWeekResult
import ir.aut.foodnotifier.data.model.ReservesPageConfig
import ir.aut.foodnotifier.data.model.UserProfile
import ir.aut.foodnotifier.util.JalaliCalendar
import org.json.JSONArray
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

data class CasLoginForm(
    val actionUrl: String,
    val hiddenFields: Map<String, String>,
    val hasCaptcha: Boolean
)

data class ReservePayloadLookup(
    val dataString: String,
    val alreadyInDesiredState: Boolean
)

object AutFoodParser {

    private val RESERVATION_ID_REGEX = Regex(
        """rr(\d+)fp(\d+)dd(\d{4}_\d{2}_\d{2})ppp[\d-]+dt[\d_]+ppp[\d-]+me(\d+)dm\d+fo(\d+).*?rest(\d+)"""
    )

    private val PERSIAN_DATE_REGEX = Regex("""14\d{2}/\d{1,2}/\d{1,2}""")
    private val CREDIT_REGEX = Regex("""اعتبار(?:\s*رزرو)?\s*:\s*(-?[\d,٬۰-۹]+\s*-?\s*ریال)""")
    private val SUBSIDIZED_TIP_REGEX = Regex("""قیمت\s*واحد\s*\(\s*یارانه\s*ای\s*\)\s*:.*?([\d,٬]+)\s*""")
    private val FREE_TIP_REGEX = Regex("""قیمت\s*واحد\s*\(\s*آزاد\s*\)\s*:.*?([\d,٬]+)\s*""")

    fun isCasLoginPage(url: String, html: String): Boolean {
        if (url.contains("accounts.aut.ac.ir/cas/login", ignoreCase = true)) return true
        val doc = Jsoup.parse(html)
        return doc.selectFirst("form#fm1 input[name=execution]") != null
    }

    fun parseCasLoginForm(pageUrl: String, html: String): CasLoginForm? {
        val doc = Jsoup.parse(html, pageUrl)
        val form = doc.selectFirst("form#fm1")
            ?: doc.select("form").firstOrNull { it.selectFirst("input[name=username]") != null }
            ?: return null

        val actionAttr = form.attr("action").ifBlank { "login" }
        val resolvedAction = form.absUrl("action").ifBlank {
            if (actionAttr.startsWith("http")) actionAttr else pageUrl
        }

        val hidden = linkedMapOf<String, String>()
        for (input in form.select("input[type=hidden]")) {
            val name = input.attr("name")
            if (name.isNotBlank()) {
                hidden[name] = input.attr("value")
            }
        }
        if (!hidden.containsKey("_eventId")) {
            hidden["_eventId"] = "submit"
        }

        val hasCaptcha = doc.selectFirst(
            "img[src*=captcha i], .g-recaptcha, iframe[src*=recaptcha i], input[name*=captcha i]"
        ) != null

        return CasLoginForm(
            actionUrl = resolvedAction,
            hiddenFields = hidden,
            hasCaptcha = hasCaptcha
        )
    }

    fun parseCasErrorMessage(html: String): String? {
        val doc = Jsoup.parse(html)
        val errorEl = doc.selectFirst("#msg.errors, .errors, .alert-danger, .alert-error")
        val text = errorEl?.text()?.trim()
        return if (!text.isNullOrBlank()) text else null
    }

    fun parseUserProfile(html: String): UserProfile {
        val doc = Jsoup.parse(html)
        val headerText = doc.selectFirst("header, .navSty, .navbar")?.text() ?: doc.text()
        val creditMatch = CREDIT_REGEX.find(headerText)?.groupValues?.getOrNull(1)?.trim() ?: ""
        val dateMatch = PERSIAN_DATE_REGEX.find(headerText)?.value?.let {
            JalaliCalendar.toAsciiDigits(it)
        } ?: ""

        val nameCandidate = doc.select(".navSty span, header span, .user-name, .userName")
            .map { it.text().trim() }
            .firstOrNull { text ->
                text.isNotBlank() &&
                    !text.contains("اعتبار") &&
                    !text.contains("ریال") &&
                    !PERSIAN_DATE_REGEX.containsMatchIn(text) &&
                    text.length in 3..50
            } ?: ""

        return UserProfile(
            fullName = nameCandidate,
            creditText = creditMatch,
            serverPersianDate = dateMatch
        )
    }

    fun parseReservesPageConfig(html: String): ReservesPageConfig {
        val doc = Jsoup.parse(html)
        val profile = parseUserProfile(html)

        val personGroups = linkedMapOf<Int, String>()
        for (opt in doc.select("select#PersonGroup option")) {
            val id = opt.attr("value").trim().toIntOrNull() ?: continue
            val label = opt.text().trim()
            if (label.isNotBlank()) {
                personGroups[id] = label
            }
        }

        val scriptContent = doc.select("script").joinToString("\n") { it.data() }
        val personGroupParam = extractAjaxDataKeys(scriptContent, "GetRestaurantByPersonGroup")
            .firstOrNull() ?: "personGroupId"

        val reserveKeys = extractAjaxDataKeys(scriptContent, "GetReservePage")
        val restaurantParam = reserveKeys.firstOrNull {
            it.contains("rest", ignoreCase = true)
        } ?: "selectedRestaurantId"
        val reservePgParam = reserveKeys.firstOrNull {
            it.contains("group", ignoreCase = true) || it.contains("person", ignoreCase = true)
        }

        val reserveSnippet = extractEndpointSnippet(scriptContent, "GetReservePage")
            .ifBlank { extractEndpointSnippet(html, "GetReservePage") }

        val defaultWalletId = doc.selectFirst("select#EWalletId option[selected], select#EWalletId option")
            ?.attr("value")
            ?.trim()
            ?.ifBlank { null }
            ?: "1"

        return ReservesPageConfig(
            userProfile = profile,
            personGroups = personGroups,
            personGroupParamName = reservePgParam ?: personGroupParam,
            restaurantParamName = restaurantParam,
            reservePageIncludesPersonGroup = reserveKeys.isEmpty() || reservePgParam != null,
            extractedReserveKeys = reserveKeys,
            debugReserveSnippet = reserveSnippet,
            defaultWalletId = defaultWalletId
        )
    }

    private fun extractEndpointSnippet(source: String, endpointName: String): String {
        val idx = source.indexOf(endpointName, ignoreCase = true)
        if (idx == -1) return ""
        val start = maxOf(0, idx - 220)
        val end = minOf(source.length, idx + 320)
        return source.substring(start, end)
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun extractAjaxDataKeys(scriptContent: String, endpointName: String): List<String> {
        var searchFrom = 0
        while (true) {
            val idx = scriptContent.indexOf(endpointName, startIndex = searchFrom, ignoreCase = true)
            if (idx == -1) return emptyList()
            searchFrom = idx + endpointName.length

            val blockStart = findEnclosingAjaxStart(scriptContent, idx)
            val blockEnd = minOf(scriptContent.length, idx + 800)
            val window = scriptContent.substring(blockStart, blockEnd)

            // 1. jQuery $.ajax({ ..., data: { k1: v1, k2: v2 }, ... })
            val dataObjMatch = Regex("""data\s*:\s*\{([^}]*)\}""", RegexOption.DOT_MATCHES_ALL)
                .find(window)
            if (dataObjMatch != null) {
                val keys = extractObjectKeys(dataObjMatch.groupValues[1])
                if (keys.isNotEmpty()) return keys
            }

            // 2. jQuery $.post(url, { k1: v1 }) or $(el).load(url, { k1: v1 })
            val shortPostMatch = Regex(
                """\.(?:post|load|get)\s*\([^;]*?$endpointName[^,]*,\s*\{([^}]*)\}""",
                RegexOption.DOT_MATCHES_ALL
            ).find(window)
            if (shortPostMatch != null) {
                val keys = extractObjectKeys(shortPostMatch.groupValues[1])
                if (keys.isNotEmpty()) return keys
            }

            // 3. String concatenated form body: data: "personGroupId=" + ... + "&restaurantId=" + ...
            val dataStrMatch = Regex("""data\s*:\s*["']([^"']+)["']""")
                .findAll(window)
                .map { it.groupValues[1] }
                .joinToString("&")
            if (dataStrMatch.contains("=")) {
                val keys = Regex("""(?:^|&)([A-Za-z_][A-Za-z0-9_]*)=""")
                    .findAll(window.substringAfter("data"))
                    .map { it.groupValues[1] }
                    .distinct()
                    .toList()
                if (keys.isNotEmpty()) return keys
            }
        }
    }

    private fun findEnclosingAjaxStart(scriptContent: String, endpointIdx: Int): Int {
        val lookbackStart = maxOf(0, endpointIdx - 500)
        val prefix = scriptContent.substring(lookbackStart, endpointIdx)
        val ajaxMatch = Regex("""\$\s*\.\s*(?:ajax|post|get)\s*\(|\.\s*load\s*\(""")
            .findAll(prefix)
            .lastOrNull()
        return if (ajaxMatch != null) lookbackStart + ajaxMatch.range.first else maxOf(0, endpointIdx - 250)
    }

    private fun extractObjectKeys(objectBody: String): List<String> =
        Regex("""["']?([A-Za-z_][A-Za-z0-9_]*)["']?\s*:""")
            .findAll(objectBody)
            .map { it.groupValues[1] }
            .distinct()
            .toList()

    fun parseCafeteriasJson(
        jsonText: String,
        personGroupId: Int,
        facilityType: FacilityType = FacilityType.FOOD
    ): List<Cafeteria> {
        val trimmed = jsonText.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("[")) return emptyList()
        val array = JSONArray(trimmed)
        val result = ArrayList<Cafeteria>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = when {
                obj.has("id") -> obj.optInt("id", -1)
                obj.has("ID") -> obj.optInt("ID", -1)
                else -> -1
            }
            val name = obj.optString("value").ifBlank { obj.optString("Name") }.trim()
            if (id > 0 && name.isNotBlank()) {
                result.add(
                    Cafeteria(
                        id = id,
                        name = name,
                        personGroupId = personGroupId,
                        facilityType = facilityType
                    )
                )
            }
        }
        return result.sortedBy { it.name }
    }

    fun parseWeekHtml(html: String, cafeteria: Cafeteria): ParsedWeekResult {
        val doc = Jsoup.parse(html)
        val container = doc.selectFirst(".PhoneView") ?: doc.body()
        val weekDates = mutableListOf<String>()
        val foods = mutableListOf<FoodItem>()

        var currentDate: String? = null
        var currentDayFa = ""

        val children = container.children()
        for (child in children) {
            if (child.hasClass("dayContainer")) {
                currentDayFa = child.selectFirst(".day")?.text()?.trim() ?: ""
                val rawDate = child.selectFirst(".date")?.text()?.trim() ?: ""
                val asciiDate = JalaliCalendar.toAsciiDigits(rawDate)
                currentDate = asciiDate.ifBlank { null }
                if (currentDate != null && !weekDates.contains(currentDate)) {
                    weekDates.add(currentDate)
                }
                continue
            }

            val jalaliDate = currentDate ?: continue
            val mealSections = extractMealSections(child)
            for ((mealName, weekMealEl) in mealSections) {
                parseWeekMealElement(
                    weekMealEl = weekMealEl,
                    jalaliDate = jalaliDate,
                    dayOfWeekFa = currentDayFa,
                    mealName = mealName,
                    cafeteria = cafeteria,
                    outFoods = foods
                )
            }
        }

        return ParsedWeekResult(
            cafeteria = cafeteria,
            weekDates = weekDates,
            foods = foods
        )
    }

    private fun extractMealSections(rowElement: Element): List<Pair<String, Element>> {
        val sections = mutableListOf<Pair<String, Element>>()
        val weekMeals = rowElement.select(".WeekMeal")
        if (weekMeals.isEmpty()) return sections

        val mealHeaders = rowElement.select(".reserveFoodMeal")
        for ((index, weekMealEl) in weekMeals.withIndex()) {
            val mealName = mealHeaders.getOrNull(index)
                ?.selectFirst(".TimeMeal")
                ?.text()
                ?.trim()
                ?.ifBlank { null }
                ?: rowElement.selectFirst(".TimeMeal")?.text()?.trim().orEmpty().ifBlank { "ناهار" }
            sections.add(mealName to weekMealEl)
        }
        return sections
    }

    private fun parseWeekMealElement(
        weekMealEl: Element,
        jalaliDate: String,
        dayOfWeekFa: String,
        mealName: String,
        cafeteria: Cafeteria,
        outFoods: MutableList<FoodItem>
    ) {
        var currentCategory = "غذا"
        for (child in weekMealEl.children()) {
            if (child.tagName().equals("label", ignoreCase = true) &&
                child.hasClass("reserveFoodType")
            ) {
                val catText = child.text().trim()
                if (catText.isNotBlank()) currentCategory = catText
                continue
            }

            val foodCards = if (child.hasClass("foodMainCnt")) {
                listOf(child)
            } else {
                child.select(".foodMainCnt")
            }

            for (card in foodCards) {
                parseFoodCard(
                    card = card,
                    jalaliDate = jalaliDate,
                    dayOfWeekFa = dayOfWeekFa,
                    mealName = mealName,
                    categoryName = currentCategory,
                    cafeteria = cafeteria
                )?.let { outFoods.add(it) }
            }
        }
    }

    private fun parseFoodCard(
        card: Element,
        jalaliDate: String,
        dayOfWeekFa: String,
        mealName: String,
        categoryName: String,
        cafeteria: Cafeteria
    ): FoodItem? {
        val checkbox = card.selectFirst("input.reserveFoodCheckBox") ?: return null
        val label = card.selectFirst("label.reserveFoodCheckBox") ?: return null

        val rawId = checkbox.attr("id")
        val idMatch = RESERVATION_ID_REGEX.find(rawId)
        val reserveRecordId = idMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val foodProgramId = idMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
        val gregorianDate = idMatch?.groupValues?.getOrNull(3)?.replace('_', '-')
            ?: JalaliCalendar.parseSlash(jalaliDate)
                ?.let { JalaliCalendar.toGregorian(it).toString() }
            ?: ""
        val foodId = idMatch?.groupValues?.getOrNull(5)?.toIntOrNull() ?: 0

        val priceTextRaw = label.selectFirst("span.reserveFoodType")?.text()?.trim().orEmpty()
        val priceRial = parseDigitsToLong(priceTextRaw)

        val labelClone = label.clone()
        labelClone.select("span.reserveFoodType").remove()
        val foodName = labelClone.text().trim()
        if (foodName.isBlank()) return null

        val tooltipHtml = label.attr("onmouseover")
        val subsidizedPrice = SUBSIDIZED_TIP_REGEX.find(tooltipHtml)?.groupValues?.getOrNull(1)
            ?.let(::parseDigitsToLong)
        val freePrice = FREE_TIP_REGEX.find(tooltipHtml)?.groupValues?.getOrNull(1)
            ?.let(::parseDigitsToLong)

        val isReserved = checkbox.hasAttr("checked") ||
            checkbox.attr("data-prechecked").equals("True", ignoreCase = true) ||
            reserveRecordId > 0L ||
            (checkbox.attr("data-precount").trim().toIntOrNull() ?: 0) > 0

        val isEnabled = !checkbox.hasAttr("disabled")
        val reservedCount = checkbox.attr("data-precount").toIntOrNull() ?: if (isReserved) 1 else 0

        val uniqueKey = "${jalaliDate}_${cafeteria.personGroupId}_${cafeteria.id}_${foodProgramId}_${foodId}_$mealName"

        return FoodItem(
            uniqueKey = uniqueKey,
            jalaliDate = jalaliDate,
            dayOfWeekFa = dayOfWeekFa,
            gregorianDate = gregorianDate,
            mealName = mealName,
            categoryName = categoryName,
            cafeteriaId = cafeteria.id,
            cafeteriaName = cafeteria.name,
            personGroupId = cafeteria.personGroupId,
            facilityType = cafeteria.facilityType,
            foodId = foodId,
            foodProgramId = foodProgramId,
            reserveRecordId = reserveRecordId,
            name = foodName,
            priceRial = priceRial,
            priceFormatted = JalaliCalendar.formatTomanFromRial(priceRial),
            subsidizedPriceRial = subsidizedPrice,
            freePriceRial = freePrice,
            isReserved = isReserved,
            isEnabled = isEnabled,
            reservedCount = reservedCount
        )
    }

    fun findReservePayloadForItem(
        html: String,
        target: FoodItem,
        targetReserved: Boolean
    ): ReservePayloadLookup? {
        val doc = Jsoup.parse(html)
        val container = doc.selectFirst(".PhoneView") ?: doc.body()
        var currentDate: String? = null

        for (child in container.children()) {
            if (child.hasClass("dayContainer")) {
                val rawDate = child.selectFirst(".date")?.text()?.trim() ?: ""
                currentDate = JalaliCalendar.toAsciiDigits(rawDate).ifBlank { null }
                continue
            }
            val jalaliDate = currentDate ?: continue
            if (jalaliDate != target.jalaliDate) continue

            for ((mealName, weekMealEl) in extractMealSections(child)) {
                for (card in weekMealEl.select(".foodMainCnt")) {
                    val checkbox = card.selectFirst("input.reserveFoodCheckBox") ?: continue
                    val label = card.selectFirst("label.reserveFoodCheckBox") ?: continue
                    val rawId = checkbox.attr("id")
                    val idMatch = RESERVATION_ID_REGEX.find(rawId)
                    val reserveRecordId = idMatch?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                    val foodProgramId = idMatch?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
                    val foodId = idMatch?.groupValues?.getOrNull(5)?.toIntOrNull() ?: 0

                    val labelClone = label.clone()
                    labelClone.select("span.reserveFoodType").remove()
                    val itemName = labelClone.text().trim()

                    val matchesIds = target.foodProgramId > 0 && target.foodId > 0 &&
                        foodProgramId == target.foodProgramId &&
                        foodId == target.foodId &&
                        mealName == target.mealName
                    val matchesName = itemName == target.name && mealName == target.mealName
                    if (!matchesIds && !matchesName) continue

                    if (checkbox.hasAttr("disabled")) {
                        throw IllegalStateException("مهلت رزرو یا لغو این مورد بسته شده است.")
                    }

                    val isCurrentlyReserved = checkbox.hasAttr("checked") ||
                        checkbox.attr("data-prechecked").equals("True", ignoreCase = true) ||
                        reserveRecordId > 0L

                    if (isCurrentlyReserved == targetReserved) {
                        return ReservePayloadLookup(
                            dataString = "",
                            alreadyInDesiredState = true
                        )
                    }

                    val idPrefix = rawId.substringBefore("---")
                    if (idPrefix.isBlank()) continue
                    val precount = checkbox.attr("data-precount").trim().ifBlank {
                        if (isCurrentlyReserved) "1" else "0"
                    }
                    val selectedCount = doc.getElementById("${rawId}selectDiv")
                        ?.selectFirst("option[selected]")
                        ?.text()
                        ?.trim()
                        ?.ifBlank { null }
                        ?: "1"

                    val flagChar = if (targetReserved) "t" else "f"
                    val dataString = "${idPrefix}${flagChar}fco${selectedCount}pco${precount}options||diet:0"
                    return ReservePayloadLookup(
                        dataString = dataString,
                        alreadyInDesiredState = false
                    )
                }
            }
        }
        return null
    }

    fun parseReserveActionResponse(html: String): Triple<Boolean, String, String> {
        val doc = Jsoup.parse(html)
        val scriptsText = doc.select("script").joinToString("\n") { it.data() }
        val rawBody = if (scriptsText.isNotBlank()) scriptsText else html

        // Primary format used by food.aut.ac.ir:
        // var message = new Array(); message.push("..."); message.push("true");
        val pushed = Regex("""message\s*\.\s*push\s*\(\s*(['"])(.*?)\1\s*\)""", RegexOption.DOT_MATCHES_ALL)
            .findAll(rawBody)
            .map { it.groupValues[2].trim() }
            .toList()

        val bracketMsg0 = Regex("""message\s*\[\s*0\s*]\s*=\s*(['"])(.*?)\1""")
            .find(rawBody)?.groupValues?.getOrNull(2)?.trim().orEmpty()
        val bracketMsg1 = Regex("""message\s*\[\s*1\s*]\s*=\s*(['"])(.*?)\1""")
            .find(rawBody)?.groupValues?.getOrNull(2)?.trim().orEmpty()

        val msg0 = pushed.getOrNull(0)?.takeIf { it.isNotBlank() } ?: bracketMsg0
        val msg1 = pushed.getOrNull(1)?.takeIf { it.isNotBlank() } ?: bracketMsg1

        val success = msg1.equals("true", ignoreCase = true)
        val creditRaw = doc.selectFirst("#reserveCredit, #headerCredit")?.text()?.trim().orEmpty()
        val creditText = when {
            creditRaw.isBlank() -> ""
            creditRaw.contains("ریال") -> creditRaw
            else -> "$creditRaw ریال"
        }
        val finalMsg = msg0.ifBlank {
            if (success) "درخواست با موفقیت ثبت شد." else "عملیات در سامانه ثبت نشد."
        }
        return Triple(success, finalMsg, creditText)
    }

    private fun parseDigitsToLong(text: String): Long {
        val ascii = JalaliCalendar.toAsciiDigits(text)
        val digitsOnly = ascii.filter { it.isDigit() }
        return digitsOnly.toLongOrNull() ?: 0L
    }
}
