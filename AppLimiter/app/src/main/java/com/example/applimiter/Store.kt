package com.example.applimiter

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lưu giới hạn (phút/ngày) và thời gian đã dùng hôm nay của từng app.
 * Dùng chung giữa MainActivity và LimiterService (cùng một process).
 */
class Store(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("limiter", Context.MODE_PRIVATE)

    // ---- Giới hạn: package -> số phút mỗi ngày ----

    fun getLimits(): Map<String, Int> {
        val json = JSONObject(prefs.getString(KEY_LIMITS, "{}") ?: "{}")
        val result = HashMap<String, Int>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            result[key] = json.getInt(key)
        }
        return result
    }

    fun getLimit(pkg: String): Int? = getLimits()[pkg]

    /** minutes = null nghĩa là bỏ giới hạn của app này. */
    fun setLimit(pkg: String, minutes: Int?) {
        val json = JSONObject(prefs.getString(KEY_LIMITS, "{}") ?: "{}")
        if (minutes == null) json.remove(pkg) else json.put(pkg, minutes)
        prefs.edit().putString(KEY_LIMITS, json.toString()).apply()
    }

    // ---- Thời gian đã dùng hôm nay ----

    fun usedMs(pkg: String): Long {
        resetIfNewDay()
        return prefs.getLong(USED + pkg, 0L)
    }

    fun addUsedMs(pkg: String, ms: Long) {
        resetIfNewDay()
        prefs.edit().putLong(USED + pkg, prefs.getLong(USED + pkg, 0L) + ms).apply()
    }

    // ---- Đã cảnh báo "sắp hết giờ" hôm nay chưa ----

    fun wasWarned(pkg: String): Boolean {
        resetIfNewDay()
        return prefs.getBoolean(WARNED + pkg, false)
    }

    fun markWarned(pkg: String) {
        prefs.edit().putBoolean(WARNED + pkg, true).apply()
    }

    // ---- Sang ngày mới thì xóa số liệu cũ ----

    private fun resetIfNewDay() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        if (prefs.getString(KEY_DAY, null) == today) return
        val editor = prefs.edit()
        for (key in prefs.all.keys) {
            if (key.startsWith(USED) || key.startsWith(WARNED)) editor.remove(key)
        }
        editor.putString(KEY_DAY, today).apply()
    }

    private companion object {
        const val KEY_LIMITS = "limits"
        const val KEY_DAY = "day"
        const val USED = "used_"
        const val WARNED = "warned_"
    }
}
