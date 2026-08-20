package com.example.hsrtracker

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 负责读写状态文件。
 * 状态文件默认存放在 App 私有外部存储的 Downloads/HSRTracker/state.json，
 * 用户可以通过手机自带的文件管理器把它移动到云端同步文件夹，再改这里的路径。
 */
object StateManager {

    private const val FILE_NAME = "state.json"

    private fun stateFile(context: Context): File {
        // 默认放在外部存储 Downloads/HSRTracker，方便用户手动同步
        val dir = File(context.getExternalFilesDir(null), "HSRTracker")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, FILE_NAME)
    }

    fun loadState(context: Context): TrackerState {
        val file = stateFile(context)
        if (!file.exists()) return TrackerState(mutableMapOf())

        return try {
            val json = JSONObject(file.readText())
            val days = mutableMapOf<String, DayState>()
            for (key in json.keys()) {
                val dayObj = json.getJSONObject(key)
                days[key] = DayState(
                    pc = dayObj.optBoolean("pc", false),
                    mobile = dayObj.optBoolean("mobile", false),
                    lastSeen = dayObj.optString("last_seen", null)
                )
            }
            TrackerState(days)
        } catch (e: Exception) {
            TrackerState(mutableMapOf())
        }
    }

    fun saveState(context: Context, state: TrackerState) {
        val json = JSONObject()
        for ((date, day) in state.days) {
            val dayObj = JSONObject()
            dayObj.put("pc", day.pc)
            dayObj.put("mobile", day.mobile)
            dayObj.put("last_seen", day.lastSeen ?: JSONObject.NULL)
            json.put(date, dayObj)
        }
        stateFile(context).writeText(json.toString(2))
    }

    fun recordMobileOpen(context: Context) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val state = loadState(context)
        val day = state.days.getOrPut(today) { DayState() }
        day.mobile = true
        day.lastSeen = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        saveState(context, state)
    }

    fun resetToday(context: Context) {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val state = loadState(context)
        state.days[today] = DayState()
        saveState(context, state)
    }
}

data class TrackerState(
    val days: MutableMap<String, DayState>
)

data class DayState(
    var pc: Boolean = false,
    var mobile: Boolean = false,
    var lastSeen: String? = null
)
