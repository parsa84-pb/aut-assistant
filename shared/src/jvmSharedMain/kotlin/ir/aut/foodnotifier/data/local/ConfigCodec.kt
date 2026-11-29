package ir.aut.foodnotifier.data.local

import ir.aut.foodnotifier.data.model.AutoCheckWindow
import ir.aut.foodnotifier.data.model.AutoReserveMode
import ir.aut.foodnotifier.data.model.BreakfastAutoReserveConfig
import org.json.JSONArray
import org.json.JSONObject

object ConfigCodec {

    fun encodeBreakfastConfig(config: BreakfastAutoReserveConfig): String {
        val obj = JSONObject().apply {
            put("mode", config.mode.name)
            put("allowedDayIndices", JSONArray(config.allowedDayIndices.toList()))
            put("cafeteriaPriorityKeys", JSONArray(config.cafeteriaPriorityKeys))
            put("itemKeywordPriority", JSONArray(config.itemKeywordPriority))
            put("blockedKeywords", JSONArray(config.blockedKeywords))
            put("maxPriceToman", config.maxPriceToman)
            put("minRemainingCreditToman", config.minRemainingCreditToman)
        }
        return obj.toString()
    }

    fun decodeBreakfastConfig(raw: String?): BreakfastAutoReserveConfig {
        if (raw.isNullOrBlank()) return BreakfastAutoReserveConfig()
        return runCatching {
            val obj = JSONObject(raw)
            val mode = runCatching {
                AutoReserveMode.valueOf(obj.optString("mode", AutoReserveMode.OFF.name))
            }.getOrDefault(AutoReserveMode.OFF)
            BreakfastAutoReserveConfig(
                mode = mode,
                allowedDayIndices = obj.optJSONArray("allowedDayIndices")?.toIntList()?.toSet()
                    ?: setOf(0, 1, 2, 3, 4),
                cafeteriaPriorityKeys = obj.optJSONArray("cafeteriaPriorityKeys")?.toStringList()
                    ?: emptyList(),
                itemKeywordPriority = obj.optJSONArray("itemKeywordPriority")?.toStringList()
                    ?: emptyList(),
                blockedKeywords = obj.optJSONArray("blockedKeywords")?.toStringList()
                    ?: emptyList(),
                maxPriceToman = obj.optLong("maxPriceToman", 100_000L),
                minRemainingCreditToman = obj.optLong("minRemainingCreditToman", 0L)
            )
        }.getOrDefault(BreakfastAutoReserveConfig())
    }

    fun encodeAutoCheckWindows(windows: List<AutoCheckWindow>): String {
        val arr = JSONArray().apply {
            windows.forEach { w ->
                put(
                    JSONObject().apply {
                        put("id", w.id)
                        put("dayIndex", w.dayIndex)
                        put("startHour", w.startHour)
                        put("startMinute", w.startMinute)
                        put("endHour", w.endHour)
                        put("endMinute", w.endMinute)
                        put("enabled", w.enabled)
                    }
                )
            }
        }
        return arr.toString()
    }

    fun decodeAutoCheckWindows(raw: String?): List<AutoCheckWindow> {
        if (raw.isNullOrBlank()) return AutoCheckWindow.defaultWindows()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AutoCheckWindow(
                            id = o.optString("id").ifBlank { "win_$i" },
                            dayIndex = o.optInt("dayIndex", 4).coerceIn(0, 6),
                            startHour = o.optInt("startHour", 10).coerceIn(0, 23),
                            startMinute = o.optInt("startMinute", 0).coerceIn(0, 59),
                            endHour = o.optInt("endHour", 18).coerceIn(0, 23),
                            endMinute = o.optInt("endMinute", 0).coerceIn(0, 59),
                            enabled = o.optBoolean("enabled", true)
                        )
                    )
                }
            }
            parsed.ifEmpty { AutoCheckWindow.defaultWindows() }
        }.getOrDefault(AutoCheckWindow.defaultWindows())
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
}
