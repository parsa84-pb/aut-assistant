package ir.aut.foodnotifier.desktop

import ir.aut.foodnotifier.data.local.ConfigCodec
import ir.aut.foodnotifier.data.local.PreferencesStore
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
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class DesktopPreferencesStore(
    private val appDir: File = defaultAppDataDir()
) : PreferencesStore {

    private val lock = Any()
    private val prefsFile = File(appDir, "prefs.json")
    private val credsFile = File(appDir, "credentials.enc")
    private val keyFile = File(appDir, ".keystore.key")

    private var root: JSONObject = JSONObject()
    private var cachedUsername: String = ""
    private var cachedPassword: String = ""

    init {
        appDir.mkdirs()
        loadAll()
    }

    override var username: String
        get() = synchronized(lock) { cachedUsername }
        set(value) = synchronized(lock) {
            cachedUsername = value.trim()
            saveCredentialsEncrypted()
        }

    override var password: String
        get() = synchronized(lock) { cachedPassword }
        set(value) = synchronized(lock) {
            cachedPassword = value
            saveCredentialsEncrypted()
        }

    override var gender: Gender?
        get() = synchronized(lock) {
            val raw = root.optString(KEY_GENDER, "").ifBlank { return null }
            runCatching { Gender.valueOf(raw) }.getOrNull()
        }
        set(value) = synchronized(lock) {
            if (value == null) root.remove(KEY_GENDER) else root.put(KEY_GENDER, value.name)
            savePrefs()
        }

    override var userFullName: String
        get() = synchronized(lock) { root.optString(KEY_FULL_NAME, "") }
        set(value) = putString(KEY_FULL_NAME, value)

    override var userCredit: String
        get() = synchronized(lock) { root.optString(KEY_CREDIT, "") }
        set(value) = putString(KEY_CREDIT, value)

    override var excludedFacilityKeys: Set<String>
        get() = getStringSet(KEY_EXCLUDED_CAFETERIAS)
        set(value) = putStringSet(KEY_EXCLUDED_CAFETERIAS, value)

    override fun isFacilityExcluded(personGroupId: Int, cafeteriaId: Int): Boolean {
        val keys = excludedFacilityKeys
        return "${personGroupId}_$cafeteriaId" in keys || cafeteriaId.toString() in keys
    }

    override var dailyNotificationEnabled: Boolean
        get() = synchronized(lock) { root.optBoolean(KEY_DAILY_NOTIF_ENABLED, true) }
        set(value) = putBoolean(KEY_DAILY_NOTIF_ENABLED, value)

    override var dailyNotifyWhenEmpty: Boolean
        get() = synchronized(lock) { root.optBoolean(KEY_DAILY_NOTIFY_EMPTY, false) }
        set(value) = putBoolean(KEY_DAILY_NOTIFY_EMPTY, value)

    override var dailyNotificationHour: Int
        get() = synchronized(lock) { root.optInt(KEY_DAILY_HOUR, 8).coerceIn(0, 23) }
        set(value) = putInt(KEY_DAILY_HOUR, value.coerceIn(0, 23))

    override var dailyNotificationMinute: Int
        get() = synchronized(lock) { root.optInt(KEY_DAILY_MINUTE, 0).coerceIn(0, 59) }
        set(value) = putInt(KEY_DAILY_MINUTE, value.coerceIn(0, 59))

    override var wednesdayWatcherEnabled: Boolean
        get() = synchronized(lock) { root.optBoolean(KEY_WED_ENABLED, true) }
        set(value) = putBoolean(KEY_WED_ENABLED, value)

    override var wednesdayCheckIntervalMinutes: Int
        get() = synchronized(lock) { root.optInt(KEY_WED_INTERVAL_MINUTES, 30).coerceIn(15, 120) }
        set(value) = putInt(KEY_WED_INTERVAL_MINUTES, value.coerceIn(15, 120))

    override var autoCheckWindows: List<ir.aut.foodnotifier.data.model.AutoCheckWindow>
        get() = synchronized(lock) {
            ConfigCodec.decodeAutoCheckWindows(root.optString(KEY_AUTO_CHECK_WINDOWS, ""))
        }
        set(value) = putString(KEY_AUTO_CHECK_WINDOWS, ConfigCodec.encodeAutoCheckWindows(value))

    override var themeMode: AppThemeMode
        get() = synchronized(lock) {
            runCatching {
                AppThemeMode.valueOf(root.optString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name))
            }.getOrDefault(AppThemeMode.SYSTEM)
        }
        set(value) = putString(KEY_THEME_MODE, value.name)

    override var themePalette: AppThemePalette
        get() = synchronized(lock) {
            runCatching {
                AppThemePalette.valueOf(root.optString(KEY_THEME_PALETTE, AppThemePalette.EMERALD.name))
            }.getOrDefault(AppThemePalette.EMERALD)
        }
        set(value) = putString(KEY_THEME_PALETTE, value.name)

    override var coursesSyncEnabled: Boolean
        get() = synchronized(lock) { root.optBoolean(KEY_COURSES_ENABLED, true) }
        set(value) = putBoolean(KEY_COURSES_ENABLED, value)

    override var lastCoursesSyncEpochMillis: Long
        get() = synchronized(lock) { root.optLong(KEY_LAST_COURSES_SYNC, 0L) }
        set(value) = putLong(KEY_LAST_COURSES_SYNC, value)

    override var lastCoursesStatusText: String
        get() = synchronized(lock) { root.optString(KEY_LAST_COURSES_STATUS, "") }
        set(value) = putString(KEY_LAST_COURSES_STATUS, value)

    override var lastSyncEpochMillis: Long
        get() = synchronized(lock) { root.optLong(KEY_LAST_SYNC, 0L) }
        set(value) = putLong(KEY_LAST_SYNC, value)

    override var lastWednesdayCheckEpochMillis: Long
        get() = synchronized(lock) { root.optLong(KEY_LAST_WED_CHECK, 0L) }
        set(value) = putLong(KEY_LAST_WED_CHECK, value)

    override var lastWednesdayStatusText: String
        get() = synchronized(lock) { root.optString(KEY_LAST_WED_STATUS, "") }
        set(value) = putString(KEY_LAST_WED_STATUS, value)

    override var lastSeenChangelogVersionCode: Int
        get() = synchronized(lock) { root.optInt(KEY_LAST_SEEN_CHANGELOG_CODE, 0) }
        set(value) = putInt(KEY_LAST_SEEN_CHANGELOG_CODE, value)

    override var lastAutoReserveReportText: String
        get() = synchronized(lock) { root.optString(KEY_LAST_AUTO_RESERVE_REPORT, "") }
        set(value) = putString(KEY_LAST_AUTO_RESERVE_REPORT, value)

    override var manualCancelledSlots: Set<String>
        get() = getStringSet(KEY_MANUAL_CANCELLED_SLOTS)
        set(value) = putStringSet(KEY_MANUAL_CANCELLED_SLOTS, value)

    override fun recordManualCancellation(slotKey: String) {
        synchronized(lock) {
            val current = manualCancelledSlots.toMutableList()
            current.remove(slotKey)
            current.add(slotKey)
            val trimmed = if (current.size > 200) current.takeLast(200) else current
            manualCancelledSlots = trimmed.toSet()
        }
    }

    override fun clearManualCancellation(slotKey: String) {
        synchronized(lock) {
            val current = manualCancelledSlots
            if (slotKey in current) {
                manualCancelledSlots = current - slotKey
            }
        }
    }

    override var foodAutoReserveConfig: FoodAutoReserveConfig
        get() = synchronized(lock) {
            val obj = root.optJSONObject(KEY_FOOD_AUTO_CONFIG) ?: return@synchronized FoodAutoReserveConfig()
            runCatching {
                FoodAutoReserveConfig(
                    mode = runCatching {
                        AutoReserveMode.valueOf(obj.optString("mode", AutoReserveMode.OFF.name))
                    }.getOrDefault(AutoReserveMode.OFF),
                    allowedMeals = obj.optJSONArray("allowedMeals")?.toStringList()?.toSet()
                        ?: setOf("ناهار", "شام"),
                    allowedDayIndices = obj.optJSONArray("allowedDayIndices")?.toIntList()?.toSet()
                        ?: setOf(0, 1, 2, 3, 4),
                    cafeteriaPriorityKeys = obj.optJSONArray("cafeteriaPriorityKeys")?.toStringList()
                        ?: emptyList(),
                    priorityStrategy = runCatching {
                        FoodPriorityStrategy.valueOf(
                            obj.optString("priorityStrategy", FoodPriorityStrategy.FOOD_FIRST.name)
                        )
                    }.getOrDefault(FoodPriorityStrategy.FOOD_FIRST),
                    foodKeywordPriority = obj.optJSONArray("foodKeywordPriority")?.toStringList()
                        ?: emptyList(),
                    blockedFoodKeywords = obj.optJSONArray("blockedFoodKeywords")?.toStringList()
                        ?: emptyList(),
                    fallbackPolicy = runCatching {
                        AutoFallbackPolicy.valueOf(
                            obj.optString("fallbackPolicy", AutoFallbackPolicy.ANY_AVAILABLE.name)
                        )
                    }.getOrDefault(AutoFallbackPolicy.ANY_AVAILABLE),
                    maxPriceToman = obj.optLong("maxPriceToman", 100_000L),
                    minRemainingCreditToman = obj.optLong("minRemainingCreditToman", Long.MIN_VALUE)
                )
            }.getOrDefault(FoodAutoReserveConfig())
        }
        set(value) = synchronized(lock) {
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
            root.put(KEY_FOOD_AUTO_CONFIG, obj)
            savePrefs()
        }

    override var sportAutoReserveConfig: SportAutoReserveConfig
        get() = synchronized(lock) {
            val obj = root.optJSONObject(KEY_SPORT_AUTO_CONFIG) ?: return@synchronized SportAutoReserveConfig()
            runCatching {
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
                    mode = runCatching {
                        AutoReserveMode.valueOf(obj.optString("mode", AutoReserveMode.OFF.name))
                    }.getOrDefault(AutoReserveMode.OFF),
                    minRemainingCreditToman = obj.optLong("minRemainingCreditToman", Long.MIN_VALUE),
                    rules = rules
                )
            }.getOrDefault(SportAutoReserveConfig())
        }
        set(value) = synchronized(lock) {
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
            root.put(KEY_SPORT_AUTO_CONFIG, obj)
            savePrefs()
        }

    override var breakfastAutoReserveConfig: ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
        get() = synchronized(lock) {
            ConfigCodec.decodeBreakfastConfig(root.optString(KEY_BREAKFAST_AUTO_CONFIG, ""))
        }
        set(value) = putString(KEY_BREAKFAST_AUTO_CONFIG, ConfigCodec.encodeBreakfastConfig(value))

    override var pendingOneTapUniqueKeys: List<String>
        get() = synchronized(lock) {
            root.optJSONArray(KEY_PENDING_ONE_TAP_KEYS)?.toStringList() ?: emptyList()
        }
        set(value) = synchronized(lock) {
            root.put(KEY_PENDING_ONE_TAP_KEYS, JSONArray(value))
            savePrefs()
        }

    override fun hasCredentials(): Boolean =
        username.isNotBlank() && password.isNotBlank() && gender != null

    override fun getNotifiedCafeteriasForWeek(weekStartJalali: String): Set<Int> {
        val raw = getStringSet(KEY_WED_NOTIFIED_SET)
        val prefix = "$weekStartJalali|"
        return raw.filter { it.startsWith(prefix) }
            .mapNotNull { it.removePrefix(prefix).toIntOrNull() }
            .toSet()
    }

    override fun markCafeteriaNotifiedForWeek(weekStartJalali: String, cafeteriaId: Int) {
        synchronized(lock) {
            val existing = getStringSet(KEY_WED_NOTIFIED_SET).toMutableSet()
            if (existing.size > 200) {
                existing.removeAll { !it.startsWith("$weekStartJalali|") }
            }
            existing.add("$weekStartJalali|$cafeteriaId")
            putStringSet(KEY_WED_NOTIFIED_SET, existing)
        }
    }

    override fun isWeekCompleted(weekStartJalali: String): Boolean =
        synchronized(lock) { root.optString(KEY_COMPLETED_WEEK, "") == weekStartJalali }

    override fun markWeekCompleted(weekStartJalali: String) {
        putString(KEY_COMPLETED_WEEK, weekStartJalali)
    }

    override fun getNotifiedDeadlinesForDay(dayJalali: String): Set<String> {
        val raw = getStringSet(KEY_DEADLINE_NOTIFIED_SET)
        val prefix = "$dayJalali|"
        return raw.filter { it.startsWith(prefix) }
            .map { it.removePrefix(prefix) }
            .toSet()
    }

    override fun markDeadlinesNotifiedForDay(dayJalali: String, deadlineKeys: Collection<String>) {
        if (deadlineKeys.isEmpty()) return
        synchronized(lock) {
            val existing = getStringSet(KEY_DEADLINE_NOTIFIED_SET)
                .filter { it.startsWith("$dayJalali|") }
                .toMutableSet()
            existing.addAll(deadlineKeys.map { "$dayJalali|$it" })
            putStringSet(KEY_DEADLINE_NOTIFIED_SET, existing)
        }
    }

    override fun clearAllUserData() {
        synchronized(lock) {
            cachedUsername = ""
            cachedPassword = ""
            root = JSONObject()
            prefsFile.delete()
            credsFile.delete()
        }
    }

    private fun loadAll() {
        if (prefsFile.exists()) {
            runCatching {
                root = JSONObject(prefsFile.readText(Charsets.UTF_8))
            }
        }
        if (credsFile.exists() && keyFile.exists()) {
            runCatching {
                val key = readOrCreateKey()
                val data = credsFile.readBytes()
                if (data.size > 12) {
                    val iv = data.copyOfRange(0, 12)
                    val cipherBytes = data.copyOfRange(12, data.size)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                    val plain = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
                    val obj = JSONObject(plain)
                    cachedUsername = obj.optString("u", "")
                    cachedPassword = obj.optString("p", "")
                }
            }
        }
    }

    private fun saveCredentialsEncrypted() {
        runCatching {
            val key = readOrCreateKey()
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val plain = JSONObject().apply {
                put("u", cachedUsername)
                put("p", cachedPassword)
            }.toString().toByteArray(Charsets.UTF_8)
            val encrypted = cipher.doFinal(plain)
            val out = ByteBuffer.allocate(iv.size + encrypted.size).apply {
                put(iv)
                put(encrypted)
            }.array()
            atomicWrite(credsFile, out)
            restrictPermissions(credsFile)
        }
    }

    private fun readOrCreateKey(): SecretKey {
        if (keyFile.exists()) {
            val bytes = keyFile.readBytes()
            if (bytes.size == 32) {
                return SecretKeySpec(bytes, "AES")
            }
        }
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        atomicWrite(keyFile, bytes)
        restrictPermissions(keyFile)
        return SecretKeySpec(bytes, "AES")
    }

    private fun restrictPermissions(file: File) {
        runCatching {
            val path = file.toPath()
            if (path.fileSystem.supportedFileAttributeViews().contains("posix")) {
                Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"))
            }
        }
    }

    private fun savePrefs() {
        atomicWrite(prefsFile, root.toString(2).toByteArray(Charsets.UTF_8))
    }

    private fun atomicWrite(target: File, bytes: ByteArray) {
        val tmp = File(appDir, "${target.name}.tmp")
        tmp.writeBytes(bytes)
        runCatching {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE
            )
        }.onFailure {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        }
    }

    private fun putString(key: String, value: String) = synchronized(lock) {
        root.put(key, value)
        savePrefs()
    }

    private fun putBoolean(key: String, value: Boolean) = synchronized(lock) {
        root.put(key, value)
        savePrefs()
    }

    private fun putInt(key: String, value: Int) = synchronized(lock) {
        root.put(key, value)
        savePrefs()
    }

    private fun putLong(key: String, value: Long) = synchronized(lock) {
        root.put(key, value)
        savePrefs()
    }

    private fun getStringSet(key: String): Set<String> = synchronized(lock) {
        root.optJSONArray(key)?.toStringList()?.toSet() ?: emptySet()
    }

    private fun putStringSet(key: String, value: Set<String>) = synchronized(lock) {
        root.put(key, JSONArray(value.toList()))
        savePrefs()
    }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            val v = optString(i).trim()
            if (v.isNotEmpty()) add(v)
        }
    }

    private fun JSONArray.toIntList(): List<Int> = buildList {
        for (i in 0 until length()) add(optInt(i))
    }

    companion object {
        fun defaultAppDataDir(): File = File(System.getProperty("user.home"), ".aut-assistant")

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
