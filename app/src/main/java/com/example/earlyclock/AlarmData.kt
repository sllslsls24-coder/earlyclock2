package com.example.earlyclock

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val days: Set<Int> = setOf(1,2,3,4,5,6,7)
)

object AlarmStore {
    private const val PREF = "early_clock_settings"
    private const val KEY_ALARMS = "alarms"
    private const val KEY_RANDOM_DAY = "random_day"
    private const val KEY_RANDOM_OFFSET = "random_offset"

    fun getAlarms(context: Context): List<AlarmItem> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY_ALARMS, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val daysArr = o.optJSONArray("days") ?: JSONArray()
                val days = (0 until daysArr.length()).map { daysArr.getInt(it) }.toSet()
                AlarmItem(o.getInt("id"), o.getInt("hour"), o.getInt("minute"), o.optBoolean("enabled", true), days)
            }
        } catch (_: Exception) { emptyList() }
    }

    fun saveAlarms(context: Context, alarms: List<AlarmItem>) {
        val arr = JSONArray()
        alarms.forEach { a ->
            val days = JSONArray()
            a.days.sorted().forEach { days.put(it) }
            arr.put(JSONObject().put("id", a.id).put("hour", a.hour).put("minute", a.minute)
                .put("enabled", a.enabled).put("days", days))
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY_ALARMS, arr.toString()).apply()
    }

    fun randomOffset(context: Context): Int {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(java.util.Date())
        if (prefs.getString(KEY_RANDOM_DAY, "") != today) {
            val value = (30..59).random()
            prefs.edit().putString(KEY_RANDOM_DAY, today).putInt(KEY_RANDOM_OFFSET, value).apply()
            return value
        }
        return prefs.getInt(KEY_RANDOM_OFFSET, 23)
    }

    fun nextTrigger(a: AlarmItem, fromMillis: Long = System.currentTimeMillis()): Long? {
        if (!a.enabled || a.days.isEmpty()) return null
        val c = Calendar.getInstance().apply { timeInMillis = fromMillis }
        for (dayOffset in 0..7) {
            val candidate = (c.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.HOUR_OF_DAY, a.hour)
                set(Calendar.MINUTE, a.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidate.get(Calendar.DAY_OF_WEEK) in a.days && candidate.timeInMillis > fromMillis) {
                return candidate.timeInMillis
            }
        }
        return null
    }
}
