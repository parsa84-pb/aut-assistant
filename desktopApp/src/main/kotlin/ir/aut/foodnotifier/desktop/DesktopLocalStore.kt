package ir.aut.foodnotifier.desktop

import ir.aut.foodnotifier.data.local.CoursesStorage
import ir.aut.foodnotifier.data.local.FoodStorage
import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.CafeteriaSummary
import ir.aut.foodnotifier.data.model.CourseDeadline
import ir.aut.foodnotifier.data.model.DeadlineSource
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodItem
import ir.aut.foodnotifier.data.model.ManualEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

class DesktopLocalStore(
    private val appDir: File = DesktopPreferencesStore.defaultAppDataDir()
) : FoodStorage, CoursesStorage {

    private val lock = Any()
    private val cacheFile = File(appDir, "cache.json")

    private val cafeteriasFlow = MutableStateFlow<List<CafeteriaSummary>>(emptyList())
    private val foodsFlow = MutableStateFlow<List<FoodItem>>(emptyList())
    private val deadlinesFlow = MutableStateFlow<List<CourseDeadline>>(emptyList())
    private val manualEventsFlow = MutableStateFlow<List<ManualEvent>>(emptyList())
    private val parsedResourceKeys = mutableSetOf<String>()
    private var nextManualId = 1L

    init {
        appDir.mkdirs()
        loadFromDisk()
    }

    override fun observeCafeterias(): Flow<List<CafeteriaSummary>> = cafeteriasFlow
    override suspend fun getCafeterias(): List<CafeteriaSummary> = synchronized(lock) { cafeteriasFlow.value }

    override suspend fun upsertCafeterias(items: List<CafeteriaSummary>) {
        synchronized(lock) {
            val map = cafeteriasFlow.value.associateBy { it.compositeKey }.toMutableMap()
            items.forEach { map[it.compositeKey] = it }
            cafeteriasFlow.value = map.values.sortedWith(
                compareBy<CafeteriaSummary>({ it.facilityType }, { it.personGroupId }, { it.name })
            )
            saveToDisk()
        }
    }

    override suspend fun replaceCafeterias(items: List<CafeteriaSummary>) {
        synchronized(lock) {
            cafeteriasFlow.value = items.sortedWith(
                compareBy<CafeteriaSummary>({ it.facilityType }, { it.personGroupId }, { it.name })
            )
            saveToDisk()
        }
    }

    override fun observeAllFoods(): Flow<List<FoodItem>> = foodsFlow
    override suspend fun getAllFoods(): List<FoodItem> = synchronized(lock) { foodsFlow.value }

    override suspend fun getFoodsByUniqueKeys(keys: List<String>): List<FoodItem> =
        synchronized(lock) {
            val keySet = keys.toSet()
            foodsFlow.value.filter { it.uniqueKey in keySet }
        }

    override suspend fun getReservedFoodsForDate(jalaliDate: String): List<FoodItem> =
        synchronized(lock) {
            foodsFlow.value.filter { it.jalaliDate == jalaliDate && it.isReserved }
                .sortedWith(compareBy<FoodItem>({ it.mealName }, { it.cafeteriaName }))
        }

    override suspend fun replaceDatesFoods(dates: List<String>, items: List<FoodItem>) {
        synchronized(lock) {
            val dateSet = dates.toSet()
            val map = foodsFlow.value
                .filterNot { it.jalaliDate in dateSet }
                .associateBy { it.uniqueKey }
                .toMutableMap()
            items.forEach { map[it.uniqueKey] = it }
            foodsFlow.value = map.values.sortedWith(
                compareBy<FoodItem>({ it.jalaliDate }, { it.cafeteriaName }, { it.mealName }, { it.name })
            )
            saveToDisk()
        }
    }

    override suspend fun replaceCafeteriaDatesFoods(
        cafeteriaId: Int,
        personGroupId: Int,
        dates: List<String>,
        items: List<FoodItem>
    ) {
        synchronized(lock) {
            val dateSet = dates.toSet()
            val map = foodsFlow.value
                .filterNot {
                    it.cafeteriaId == cafeteriaId &&
                        it.personGroupId == personGroupId &&
                        it.jalaliDate in dateSet
                }
                .associateBy { it.uniqueKey }
                .toMutableMap()
            items.forEach { map[it.uniqueKey] = it }
            foodsFlow.value = map.values.sortedWith(
                compareBy<FoodItem>({ it.jalaliDate }, { it.cafeteriaName }, { it.mealName }, { it.name })
            )
            saveToDisk()
        }
    }

    override suspend fun clearAllFoods() {
        synchronized(lock) {
            foodsFlow.value = emptyList()
            cafeteriasFlow.value = emptyList()
            saveToDisk()
        }
    }

    override fun observeAllDeadlines(): Flow<List<CourseDeadline>> = deadlinesFlow

    override suspend fun getDeadlinesForDate(jalaliDate: String): List<CourseDeadline> =
        synchronized(lock) { deadlinesFlow.value.filter { it.jalaliDate == jalaliDate } }

    override suspend fun getDeadlinesByPrefix(prefix: String): List<CourseDeadline> =
        synchronized(lock) { deadlinesFlow.value.filter { it.uniqueKey.startsWith(prefix) } }

    override suspend fun replaceAllDeadlines(items: List<CourseDeadline>) {
        synchronized(lock) {
            deadlinesFlow.value = items.sortedWith(
                compareBy<CourseDeadline>({ it.jalaliDate }, { it.timeText }, { it.courseName })
            )
            saveToDisk()
        }
    }

    override suspend fun hasParsedResource(resourceKey: String): Boolean =
        synchronized(lock) { resourceKey in parsedResourceKeys }

    override suspend fun markResourceParsed(resourceKey: String, courseId: Int, title: String) {
        synchronized(lock) {
            parsedResourceKeys.add(resourceKey)
            saveToDisk()
        }
    }

    override fun observeAllManualEvents(): Flow<List<ManualEvent>> = manualEventsFlow

    override suspend fun getManualEventsForDate(jalaliDate: String): List<ManualEvent> =
        synchronized(lock) { manualEventsFlow.value.filter { it.jalaliDate == jalaliDate } }

    override suspend fun insertManualEvent(
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ): Long = synchronized(lock) {
        val id = nextManualId++
        val created = ManualEvent(
            id = id,
            title = title,
            jalaliDate = jalaliDate,
            timeText = timeText,
            description = description
        )
        manualEventsFlow.value = (manualEventsFlow.value + created).sortedWith(
            compareBy<ManualEvent>({ it.jalaliDate }, { it.timeText }, { -it.id })
        )
        saveToDisk()
        id
    }

    override suspend fun updateManualEvent(
        id: Long,
        title: String,
        jalaliDate: String,
        timeText: String,
        description: String
    ) {
        synchronized(lock) {
            manualEventsFlow.value = manualEventsFlow.value.map { ev ->
                if (ev.id == id) {
                    ev.copy(
                        title = title,
                        jalaliDate = jalaliDate,
                        timeText = timeText,
                        description = description
                    )
                } else {
                    ev
                }
            }.sortedWith(
                compareBy<ManualEvent>({ it.jalaliDate }, { it.timeText }, { -it.id })
            )
            saveToDisk()
        }
    }

    override suspend fun deleteManualEvent(id: Long) {
        synchronized(lock) {
            manualEventsFlow.value = manualEventsFlow.value.filterNot { it.id == id }
            saveToDisk()
        }
    }

    override suspend fun clearAllCoursesData() {
        synchronized(lock) {
            deadlinesFlow.value = emptyList()
            parsedResourceKeys.clear()
            manualEventsFlow.value = emptyList()
            saveToDisk()
        }
    }

    private fun saveToDisk() {
        runCatching {
            val root = JSONObject().apply {
                put("nextManualId", nextManualId)
                put("cafeterias", JSONArray().apply {
                    cafeteriasFlow.value.forEach { c ->
                        put(JSONObject().apply {
                            put("compositeKey", c.compositeKey)
                            put("id", c.id)
                            put("name", c.name)
                            put("personGroupId", c.personGroupId)
                            put("facilityType", c.facilityType)
                            put("hasNextWeekMenu", c.hasNextWeekMenu)
                            put("nextWeekStartJalali", c.nextWeekStartJalali)
                            put("lastError", c.lastError ?: "")
                            put("updatedAtMillis", c.updatedAtMillis)
                        })
                    }
                })
                put("foods", JSONArray().apply {
                    foodsFlow.value.forEach { f ->
                        put(JSONObject().apply {
                            put("uniqueKey", f.uniqueKey)
                            put("jalaliDate", f.jalaliDate)
                            put("dayOfWeekFa", f.dayOfWeekFa)
                            put("gregorianDate", f.gregorianDate)
                            put("mealName", f.mealName)
                            put("categoryName", f.categoryName)
                            put("cafeteriaId", f.cafeteriaId)
                            put("cafeteriaName", f.cafeteriaName)
                            put("personGroupId", f.personGroupId)
                            put("facilityType", f.facilityType.name)
                            put("foodId", f.foodId)
                            put("foodProgramId", f.foodProgramId)
                            put("reserveRecordId", f.reserveRecordId)
                            put("name", f.name)
                            put("priceRial", f.priceRial)
                            put("priceFormatted", f.priceFormatted)
                            f.subsidizedPriceRial?.let { put("subsidizedPriceRial", it) }
                            f.freePriceRial?.let { put("freePriceRial", it) }
                            put("isReserved", f.isReserved)
                            put("isEnabled", f.isEnabled)
                            put("reservedCount", f.reservedCount)
                        })
                    }
                })
                put("deadlines", JSONArray().apply {
                    deadlinesFlow.value.forEach { d ->
                        put(JSONObject().apply {
                            put("uniqueKey", d.uniqueKey)
                            put("courseId", d.courseId)
                            put("courseName", d.courseName)
                            put("title", d.title)
                            put("jalaliDate", d.jalaliDate)
                            put("timeText", d.timeText)
                            put("snippet", d.snippet)
                            put("source", d.source.name)
                            d.isSubmitted?.let { put("isSubmitted", it) }
                            put("url", d.url)
                        })
                    }
                })
                put("parsedResources", JSONArray(parsedResourceKeys.toList()))
                put("manualEvents", JSONArray().apply {
                    manualEventsFlow.value.forEach { ev ->
                        put(JSONObject().apply {
                            put("id", ev.id)
                            put("title", ev.title)
                            put("jalaliDate", ev.jalaliDate)
                            put("timeText", ev.timeText)
                            put("description", ev.description)
                        })
                    }
                })
            }
            val tmp = File(appDir, "cache.json.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            runCatching {
                Files.move(
                    tmp.toPath(),
                    cacheFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            }.onFailure {
                Files.move(tmp.toPath(), cacheFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        }
    }

    private fun loadFromDisk() {
        if (!cacheFile.exists()) return
        runCatching {
            val root = JSONObject(cacheFile.readText(Charsets.UTF_8))
            nextManualId = root.optLong("nextManualId", 1L).coerceAtLeast(1L)

            root.optJSONArray("cafeterias")?.let { arr ->
                cafeteriasFlow.value = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            CafeteriaSummary(
                                compositeKey = o.optString("compositeKey"),
                                id = o.optInt("id"),
                                name = o.optString("name"),
                                personGroupId = o.optInt("personGroupId", Cafeteria.DEFAULT_PERSON_GROUP_ID),
                                facilityType = o.optString("facilityType", FacilityType.FOOD.name),
                                hasNextWeekMenu = o.optBoolean("hasNextWeekMenu", false),
                                nextWeekStartJalali = o.optString("nextWeekStartJalali", ""),
                                lastError = o.optString("lastError", "").ifBlank { null },
                                updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                            )
                        )
                    }
                }
            }

            root.optJSONArray("foods")?.let { arr ->
                foodsFlow.value = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            FoodItem(
                                uniqueKey = o.optString("uniqueKey"),
                                jalaliDate = o.optString("jalaliDate"),
                                dayOfWeekFa = o.optString("dayOfWeekFa"),
                                gregorianDate = o.optString("gregorianDate"),
                                mealName = o.optString("mealName"),
                                categoryName = o.optString("categoryName"),
                                cafeteriaId = o.optInt("cafeteriaId"),
                                cafeteriaName = o.optString("cafeteriaName"),
                                personGroupId = o.optInt("personGroupId", Cafeteria.DEFAULT_PERSON_GROUP_ID),
                                facilityType = runCatching {
                                    FacilityType.valueOf(o.optString("facilityType", FacilityType.FOOD.name))
                                }.getOrDefault(FacilityType.FOOD),
                                foodId = o.optInt("foodId"),
                                foodProgramId = o.optInt("foodProgramId"),
                                reserveRecordId = o.optLong("reserveRecordId"),
                                name = o.optString("name"),
                                priceRial = o.optLong("priceRial"),
                                priceFormatted = o.optString("priceFormatted"),
                                subsidizedPriceRial = if (o.has("subsidizedPriceRial")) o.optLong("subsidizedPriceRial") else null,
                                freePriceRial = if (o.has("freePriceRial")) o.optLong("freePriceRial") else null,
                                isReserved = o.optBoolean("isReserved", false),
                                isEnabled = o.optBoolean("isEnabled", false),
                                reservedCount = o.optInt("reservedCount", 0)
                            )
                        )
                    }
                }
            }

            root.optJSONArray("deadlines")?.let { arr ->
                deadlinesFlow.value = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            CourseDeadline(
                                uniqueKey = o.optString("uniqueKey"),
                                courseId = o.optInt("courseId"),
                                courseName = o.optString("courseName"),
                                title = o.optString("title"),
                                jalaliDate = o.optString("jalaliDate"),
                                timeText = o.optString("timeText"),
                                snippet = o.optString("snippet"),
                                source = runCatching {
                                    DeadlineSource.valueOf(o.optString("source", DeadlineSource.CALENDAR.name))
                                }.getOrDefault(DeadlineSource.CALENDAR),
                                isSubmitted = if (o.has("isSubmitted")) o.optBoolean("isSubmitted") else null,
                                url = o.optString("url", "")
                            )
                        )
                    }
                }
            }

            root.optJSONArray("parsedResources")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val k = arr.optString(i)
                    if (k.isNotBlank()) parsedResourceKeys.add(k)
                }
            }

            root.optJSONArray("manualEvents")?.let { arr ->
                manualEventsFlow.value = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            ManualEvent(
                                id = o.optLong("id"),
                                title = o.optString("title"),
                                jalaliDate = o.optString("jalaliDate"),
                                timeText = o.optString("timeText"),
                                description = o.optString("description")
                            )
                        )
                    }
                }
            }
        }
    }
}
