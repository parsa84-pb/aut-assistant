package ir.aut.foodnotifier.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import ir.aut.foodnotifier.data.model.AppThemeMode
import ir.aut.foodnotifier.data.model.AppThemePalette
import ir.aut.foodnotifier.data.model.AutoFallbackPolicy
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.FoodAutoReserveConfig
import ir.aut.foodnotifier.data.model.FoodPriorityStrategy
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.model.SportAutoReserveConfig
import ir.aut.foodnotifier.data.model.SportAutoReserveRule
import org.json.JSONArray
import org.json.JSONObject

class SecurePrefs(context: Context) : PreferencesStore {

    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            "aut_food_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override var username: String
        get() = prefs.getString(KEY_USERNAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USERNAME, value.trim()).apply()

    override var password: String
        get() = prefs.getString(KEY_PASSWORD, "") ?: ""
        set(value) = prefs.edit().putString(KEY_PASSWORD, value).apply()

    override var gender: Gender?
        get() {
            val raw = prefs.getString(KEY_GENDER, null) ?: return null
            return runCatching { Gender.valueOf(raw) }.getOrNull()
        }
        set(value) {
            if (value == null) prefs.edit().remove(KEY_GENDER).apply()
            else prefs.edit().putString(KEY_GENDER, value.name).apply()
        }

    override var userFullName: String
        get() = prefs.getString(KEY_FULL_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FULL_NAME, value).apply()

    override var userCredit: String
        get() = prefs.getString(KEY_CREDIT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CREDIT, value).apply()

    override var excludedFacilityKeys: Set<String>
        get() = prefs.getStringSet(KEY_EXCLUDED_CAFETERIAS, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit()
                .putStringSet(KEY_EXCLUDED_CAFETERIAS, value)
                .apply()
        }

    override fun isFacilityExcluded(personGroupId: Int, cafeteriaId: Int): Boolean {
        val keys = excludedFacilityKeys
        return "${personGroupId}_$cafeteriaId" in keys || cafeteriaId.toString() in keys
    }

    override var dailyNotificationEnabled: Boolean
        get() = prefs.getBoolean(KEY_DAILY_NOTIF_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_DAILY_NOTIF_ENABLED, value).apply()

    override var dailyNotifyWhenEmpty: Boolean
        get() = prefs.getBoolean(KEY_DAILY_NOTIFY_EMPTY, false)
        set(value) = prefs.edit().putBoolean(KEY_DAILY_NOTIFY_EMPTY, value).apply()

    override var dailyNotificationHour: Int
        get() = prefs.getInt(KEY_DAILY_HOUR, 8)
        set(value) = prefs.edit().putInt(KEY_DAILY_HOUR, value.coerceIn(0, 23)).apply()

    override var dailyNotificationMinute: Int
        get() = prefs.getInt(KEY_DAILY_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_DAILY_MINUTE, value.coerceIn(0, 59)).apply()

    override var wednesdayWatcherEnabled: Boolean
        get() = prefs.getBoolean(KEY_WED_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_WED_ENABLED, value).apply()

    override var themeMode: AppThemeMode
        get() {
            val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
            return runCatching { AppThemeMode.valueOf(raw ?: AppThemeMode.SYSTEM.name) }
                .getOrDefault(AppThemeMode.SYSTEM)
        }
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    override var themePalette: AppThemePalette
        get() {
            val raw = prefs.getString(KEY_THEME_PALETTE, AppThemePalette.EMERALD.name)
            return runCatching { AppThemePalette.valueOf(raw ?: AppThemePalette.EMERALD.name) }
                .getOrDefault(AppThemePalette.EMERALD)
        }
        set(value) = prefs.edit().putString(KEY_THEME_PALETTE, value.name).apply()

    override var coursesSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_COURSES_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_COURSES_ENABLED, value).apply()

    override var lastCoursesSyncEpochMillis: Long
        get() = prefs.getLong(KEY_LAST_COURSES_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_COURSES_SYNC, value).apply()

    override var lastCoursesStatusText: String
        get() = prefs.getString(KEY_LAST_COURSES_STATUS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_COURSES_STATUS, value).apply()

    override var lastSyncEpochMillis: Long
        get() = prefs.getLong(KEY_LAST_SYNC, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC, value).apply()

    override var lastWednesdayCheckEpochMillis: Long
        get() = prefs.getLong(KEY_LAST_WED_CHECK, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_WED_CHECK, value).apply()

    override var lastWednesdayStatusText: String
        get() = prefs.getString(KEY_LAST_WED_STATUS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_WED_STATUS, value).apply()

    override fun hasCredentials(): Boolean =
        username.isNotBlank() && password.isNotBlank() && gender != null

    override fun getNotifiedCafeteriasForWeek(weekStartJalali: String): Set<Int> {
        val raw = prefs.getStringSet(KEY_WED_NOTIFIED_SET, emptySet()) ?: emptySet()
        val prefix = "$weekStartJalali|"
        return raw.filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .toSet()
    }

    override fun markCafeteriaNotifiedForWeek(weekStartJalali: String, cafeteriaId: Int) {
        val existing = prefs.getStringSet(KEY_WED_NOTIFIED_SET, emptySet())?.toMutableSet()
            ?: mutableSetOf()
        if (existing.size > 200) {
            existing.removeAll { !it.startsWith("$weekStartJalali|") }
        }
        existing.add("$weekStartJalali|$cafeteriaId")
        prefs.edit().putStringSet(KEY_WED_NOTIFIED_SET, existing).apply()
    }

    override fun isWeekCompleted(weekStartJalali: String): Boolean =
        prefs.getString(KEY_COMPLETED_WEEK, "") == weekStartJalali

    override fun markWeekCompleted(weekStartJalali: String) {
        prefs.edit().putString(KEY_COMPLETED_WEEK, weekStartJalali).apply()
    }

    override fun getNotifiedDeadlinesForDay(dayJalali: String): Set<String> {
        val raw = prefs.getStringSet(KEY_DEADLINE_NOTIFIED_SET, emptySet()) ?: emptySet()
        val prefix = "$dayJalali|"
        return raw.filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix) }
            .toSet()
    }

    override fun markDeadlinesNotifiedForDay(dayJalali: String, deadlineKeys: Collection<String>) {
        if (deadlineKeys.isEmpty()) return
        val existing = prefs.getStringSet(KEY_DEADLINE_NOTIFIED_SET, emptySet())
            ?.filter { it.startsWith("$dayJalali|") }
            ?.toMutableSet() ?: mutableSetOf()
        for (key in deadlineKeys) {
            existing.add("$dayJalali|$key")
        }
        prefs.edit().putStringSet(KEY_DEADLINE_NOTIFIED_SET, existing).apply()
    }

    override var wednesdayCheckIntervalMinutes: Int
        get() = prefs.getInt(KEY_WED_INTERVAL_MINUTES, 30).coerceIn(15, 120)
        set(value) = prefs.edit().putInt(KEY_WED_INTERVAL_MINUTES, value.coerceIn(15, 120)).apply()

    override var autoCheckWindows: List<ir.aut.foodnotifier.data.model.AutoCheckWindow>
        get() = ConfigCodec.decodeAutoCheckWindows(prefs.getString(KEY_AUTO_CHECK_WINDOWS, null))
        set(value) {
            prefs.edit().putString(KEY_AUTO_CHECK_WINDOWS, ConfigCodec.encodeAutoCheckWindows(value)).apply()
        }

    override var lastSeenChangelogVersionCode: Int
        get() = prefs.getInt(KEY_LAST_SEEN_CHANGELOG_CODE, 0)
        set(value) = prefs.edit().putInt(KEY_LAST_SEEN_CHANGELOG_CODE, value).apply()

    override var lastAutoReserveReportText: String
        get() = prefs.getString(KEY_LAST_AUTO_RESERVE_REPORT, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_AUTO_RESERVE_REPORT, value).apply()

    override var manualCancelledSlots: Set<String>
        get() = prefs.getStringSet(KEY_MANUAL_CANCELLED_SLOTS, emptySet())?.toSet() ?: emptySet()
        set(value) {
            prefs.edit().putStringSet(KEY_MANUAL_CANCELLED_SLOTS, value).apply()
        }

    override fun recordManualCancellation(slotKey: String) {
        val current = manualCancelledSlots.toMutableList()
        current.remove(slotKey)
        current.add(slotKey)
        val trimmed = if (current.size > 200) current.takeLast(200) else current
        manualCancelledSlots = trimmed.toSet()
    }

    override fun clearManualCancellation(slotKey: String) {
        val current = manualCancelledSlots
        if (slotKey !in current) return
        manualCancelledSlots = current - slotKey
    }

    override var foodAutoReserveConfig: FoodAutoReserveConfig
        get() {
            val raw = prefs.getString(KEY_FOOD_AUTO_CONFIG, null) ?: return FoodAutoReserveConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val mode = runCatching {
                    AutoReserveMode.valueOf(obj.optString("mode", AutoReserveMode.OFF.name))
                }.getOrDefault(AutoReserveMode.OFF)
                val strategy = runCatching {
                    FoodPriorityStrategy.valueOf(
                        obj.optString("priorityStrategy", FoodPriorityStrategy.FOOD_FIRST.name)
                    )
                }.getOrDefault(FoodPriorityStrategy.FOOD_FIRST)
                val fallback = runCatching {
                    AutoFallbackPolicy.valueOf(
                        obj.optString("fallbackPolicy", AutoFallbackPolicy.ANY_AVAILABLE.name)
                    )
                }.getOrDefault(AutoFallbackPolicy.ANY_AVAILABLE)
                FoodAutoReserveConfig(
                    mode = mode,
                    allowedMeals = obj.optJSONArray("allowedMeals")?.toStringList()?.toSet()
                        ?: setOf("ناهار", "شام"),
                    allowedDayIndices = obj.optJSONArray("allowedDayIndices")?.toIntList()?.toSet()
                        ?: setOf(0, 1, 2, 3, 4),
                    cafeteriaPriorityKeys = obj.optJSONArray("cafeteriaPriorityKeys")?.toStringList()
                        ?: emptyList(),
                    priorityStrategy = strategy,
                    foodKeywordPriority = obj.optJSONArray("foodKeywordPriority")?.toStringList()
                        ?: emptyList(),
                    blockedFoodKeywords = obj.optJSONArray("blockedFoodKeywords")?.toStringList()
                        ?: emptyList(),
                    fallbackPolicy = fallback,
                    maxPriceToman = obj.optLong("maxPriceToman", 100_000L),
                    minRemainingCreditToman = obj.optLong("minRemainingCreditToman", Long.MIN_VALUE)
                )
            }.getOrDefault(FoodAutoReserveConfig())
        }
        set(value) {
            val obj = JSONObject().apply {
                put("mode", value.mode.name)
                put("allowedMeals", JSONArray(value.allowedMeals.toList()))
                put("allowedDayIndices", JSONArray(value.allowedDayIndices.toList()))
                put("cafeteriaPriorityKeys", JSONArray(value.cafeteriaPriorityKeys))
                put("priorityStrategy", value.priorityStrategy.name)
                put("foodKeywordPriority", JSONArray(value.foodKeywordPriority))
                put("blockedFoodKeywords", JSONArray(value.blockedFoodKeywords))
                put("fallbackPolicy", value.fallbackPolicy.name)
                put("maxPriceToman", value.maxPriceToman)
                put("minRemainingCreditToman", value.minRemainingCreditToman)
            }
            prefs.edit().putString(KEY_FOOD_AUTO_CONFIG, obj.toString()).apply()
        }

    override var sportAutoReserveConfig: SportAutoReserveConfig
        get() {
            val raw = prefs.getString(KEY_SPORT_AUTO_CONFIG, null) ?: return SportAutoReserveConfig()
            return runCatching {
                val obj = JSONObject(raw)
                val mode = runCatching {
                    AutoReserveMode.valueOf(obj.optString("mode", AutoReserveMode.OFF.name))
                }.getOrDefault(AutoReserveMode.OFF)
                val rulesArr = obj.optJSONArray("rules") ?: JSONArray()
                val rules = buildList {
                    for (i in 0 until rulesArr.length()) {
                        val r = rulesArr.optJSONObject(i) ?: continue
                        val type = runCatching {
                            FacilityType.valueOf(r.optString("facilityType", FacilityType.GYM.name))
                        }.getOrDefault(FacilityType.GYM)
                        add(
                            SportAutoReserveRule(
                                id = r.optString("id"),
                                facilityCompositeKey = r.optString("facilityCompositeKey"),
                                facilityName = r.optString("facilityName"),
                                facilityType = type,
                                allowedDayIndices = r.optJSONArray("allowedDayIndices")?.toIntList()?.toSet()
                                    ?: setOf(3),
                                sessionPriority = r.optJSONArray("sessionPriority")?.toStringList()
                                    ?: emptyList(),
                                allowAnySessionIfUnlisted = r.optBoolean("allowAnySessionIfUnlisted", false),
                                maxPriceToman = r.optLong("maxPriceToman", 500_000L),
                                enabled = r.optBoolean("enabled", true)
                            )
                        )
                    }
                }
                SportAutoReserveConfig(
                    mode = mode,
                    minRemainingCreditToman = obj.optLong("minRemainingCreditToman", Long.MIN_VALUE),
                    rules = rules
                )
            }.getOrDefault(SportAutoReserveConfig())
        }
        set(value) {
            val rulesArr = JSONArray().apply {
                value.rules.forEach { rule ->
                    put(
                        JSONObject().apply {
                            put("id", rule.id)
                            put("facilityCompositeKey", rule.facilityCompositeKey)
                            put("facilityName", rule.facilityName)
                            put("facilityType", rule.facilityType.name)
                            put("allowedDayIndices", JSONArray(rule.allowedDayIndices.toList()))
                            put("sessionPriority", JSONArray(rule.sessionPriority))
                            put("allowAnySessionIfUnlisted", rule.allowAnySessionIfUnlisted)
                            put("maxPriceToman", rule.maxPriceToman)
                            put("enabled", rule.enabled)
                        }
                    )
                }
            }
            val obj = JSONObject().apply {
                put("mode", value.mode.name)
                put("minRemainingCreditToman", value.minRemainingCreditToman)
                put("rules", rulesArr)
            }
            prefs.edit().putString(KEY_SPORT_AUTO_CONFIG, obj.toString()).apply()
        }

    override var breakfastAutoReserveConfig: ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
        get() = ConfigCodec.decodeBreakfastConfig(prefs.getString(KEY_BREAKFAST_AUTO_CONFIG, null))
        set(value) {
            prefs.edit().putString(KEY_BREAKFAST_AUTO_CONFIG, ConfigCodec.encodeBreakfastConfig(value)).apply()
        }

    override var pendingOneTapUniqueKeys: List<String>
        get() {
            val raw = prefs.getString(KEY_PENDING_ONE_TAP_KEYS, null) ?: return emptyList()
            return runCatching { JSONArray(raw).toStringList() }.getOrDefault(emptyList())
        }
        set(value) {
            prefs.edit().putString(KEY_PENDING_ONE_TAP_KEYS, JSONArray(value).toString()).apply()
        }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            val v = optString(i).trim()
            if (v.isNotEmpty()) add(v)
        }
    }

    private fun JSONArray.toIntList(): List<Int> = buildList {
        for (i in 0 until length()) {
            add(optInt(i))
        }
    }

    override fun clearAllUserData() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val KEY_GENDER = "gender"
        private const val KEY_FULL_NAME = "full_name"
        private const val KEY_CREDIT = "credit"
        private const val KEY_EXCLUDED_CAFETERIAS = "excluded_cafeterias"
        private const val KEY_DAILY_NOTIF_ENABLED = "daily_notif_enabled"
        private const val KEY_DAILY_NOTIFY_EMPTY = "daily_notify_empty"
        private const val KEY_DAILY_HOUR = "daily_hour"
        private const val KEY_DAILY_MINUTE = "daily_minute"
        private const val KEY_WED_ENABLED = "wed_enabled"
        private const val KEY_WED_INTERVAL_MINUTES = "wed_interval_minutes"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_THEME_PALETTE = "theme_palette"
        private const val KEY_COURSES_ENABLED = "courses_sync_enabled"
        private const val KEY_LAST_COURSES_SYNC = "last_courses_sync"
        private const val KEY_LAST_COURSES_STATUS = "last_courses_status"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_LAST_WED_CHECK = "last_wed_check"
        private const val KEY_LAST_WED_STATUS = "last_wed_status"
        private const val KEY_WED_NOTIFIED_SET = "wed_notified_set"
        private const val KEY_DEADLINE_NOTIFIED_SET = "deadline_notified_set"
        private const val KEY_COMPLETED_WEEK = "completed_week"
        private const val KEY_LAST_SEEN_CHANGELOG_CODE = "last_seen_changelog_code"
        private const val KEY_LAST_AUTO_RESERVE_REPORT = "last_auto_reserve_report"
        private const val KEY_MANUAL_CANCELLED_SLOTS = "manual_cancelled_slots"
        private const val KEY_FOOD_AUTO_CONFIG = "food_auto_reserve_config"
        private const val KEY_SPORT_AUTO_CONFIG = "sport_auto_reserve_config"
        private const val KEY_BREAKFAST_AUTO_CONFIG = "breakfast_auto_reserve_config"
        private const val KEY_AUTO_CHECK_WINDOWS = "auto_check_windows"
        private const val KEY_PENDING_ONE_TAP_KEYS = "pending_one_tap_keys"
    }
}
