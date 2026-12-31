package dev.sayanthrock.batteryrock

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * All user choices. Hook switches live in their own preference file so the
 * LSPosed hooks (running in other processes) can read them through
 * XSharedPreferences. Every hook defaults to OFF.
 */
class Prefs(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(FILE_MAIN, Context.MODE_PRIVATE)
    private val hookPrefs: SharedPreferences =
        appContext.getSharedPreferences(FILE_HOOKS, Context.MODE_PRIVATE)

    var themeMode: ThemeMode
        get() = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM)
        set(value) = prefs.edit().putString(KEY_THEME, value.name).apply()

    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC, true)
        set(value) = prefs.edit().putBoolean(KEY_DYNAMIC, value).apply()

    var monitoring: Boolean
        get() = prefs.getBoolean(KEY_MONITORING, false)
        set(value) = prefs.edit().putBoolean(KEY_MONITORING, value).apply()

    var chargeAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_CHARGE_ALERT, false)
        set(value) = prefs.edit().putBoolean(KEY_CHARGE_ALERT, value).apply()

    var chargeAlertPercent: Int
        get() = prefs.getInt(KEY_CHARGE_ALERT_PERCENT, 80)
        set(value) = prefs.edit().putInt(KEY_CHARGE_ALERT_PERCENT, value).apply()

    var tempAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_TEMP_ALERT, false)
        set(value) = prefs.edit().putBoolean(KEY_TEMP_ALERT, value).apply()

    var tempAlertC: Int
        get() = prefs.getInt(KEY_TEMP_ALERT_C, 42)
        set(value) = prefs.edit().putInt(KEY_TEMP_ALERT_C, value).apply()

    var lastChargeAlertLevel: Int
        get() = prefs.getInt(KEY_LAST_CHARGE_ALERT, -1)
        set(value) = prefs.edit().putInt(KEY_LAST_CHARGE_ALERT, value).apply()

    var lastTempAlertLevel: Int
        get() = prefs.getInt(KEY_LAST_TEMP_ALERT, -1)
        set(value) = prefs.edit().putInt(KEY_LAST_TEMP_ALERT, value).apply()

    // ---- Widget customisation ----
    var widgetStyle: String
        get() = prefs.getString(KEY_WIDGET_STYLE, "Dark") ?: "Dark"
        set(value) = prefs.edit().putString(KEY_WIDGET_STYLE, value).commit().let {}
    var widgetShowStatus: Boolean
        get() = prefs.getBoolean(KEY_WIDGET_STATUS, true)
        set(value) = prefs.edit().putBoolean(KEY_WIDGET_STATUS, value).commit().let {}
    var widgetShowTemp: Boolean
        get() = prefs.getBoolean(KEY_WIDGET_TEMP, true)
        set(value) = prefs.edit().putBoolean(KEY_WIDGET_TEMP, value).commit().let {}
    var widgetShowVoltage: Boolean
        get() = prefs.getBoolean(KEY_WIDGET_VOLTAGE, false)
        set(value) = prefs.edit().putBoolean(KEY_WIDGET_VOLTAGE, value).commit().let {}
    var widgetShowPower: Boolean
        get() = prefs.getBoolean(KEY_WIDGET_POWER, false)
        set(value) = prefs.edit().putBoolean(KEY_WIDGET_POWER, value).commit().let {}
    var widgetTapAction: String
        get() = prefs.getString(KEY_WIDGET_TAP, "Open app") ?: "Open app"
        set(value) = prefs.edit().putString(KEY_WIDGET_TAP, value).commit().let {}
    var widgetColor: String
        get() = prefs.getString("widget_color", "Green") ?: "Green"
        set(value) { prefs.edit().putString("widget_color", value).commit() }
    var widgetOpacity: Int
        get() = prefs.getInt("widget_opacity", 100)
        set(value) { prefs.edit().putInt("widget_opacity", value).commit() }
    var widgetCorner: Int
        get() = prefs.getInt("widget_corner", 24)
        set(value) { prefs.edit().putInt("widget_corner", value).commit() }
    var widgetTextSize: String
        get() = prefs.getString("widget_text_size", "Medium") ?: "Medium"
        set(value) { prefs.edit().putString("widget_text_size", value).commit() }
    var widgetLayout: String
        get() = prefs.getString("widget_layout", "Detailed") ?: "Detailed"
        set(value) { prefs.edit().putString("widget_layout", value).commit() }
    var widgetVisual: String
        get() = prefs.getString("widget_visual", "Ring") ?: "Ring"
        set(value) { prefs.edit().putString("widget_visual", value).commit() }
    var widgetOrder: String
        get() = prefs.getString("widget_order", "Status first") ?: "Status first"
        set(value) { prefs.edit().putString("widget_order", value).commit() }
    var widgetShowHealth: Boolean
        get() = prefs.getBoolean("widget_show_health", false)
        set(value) { prefs.edit().putBoolean("widget_show_health", value).commit() }
    var widgetShowCurrent: Boolean
        get() = prefs.getBoolean("widget_show_current", false)
        set(value) { prefs.edit().putBoolean("widget_show_current", value).commit() }
    var batteryIconStyle: String
        get() = prefs.getString("battery_icon_style", "Ring") ?: "Ring"
        set(value) { prefs.edit().putString("battery_icon_style", value).commit() }
    var widgetShowEta: Boolean
        get() = prefs.getBoolean("widget_show_eta", true)
        set(value) { prefs.edit().putBoolean("widget_show_eta", value).commit() }
    var widgetShowFast: Boolean
        get() = prefs.getBoolean("widget_show_fast", true)
        set(value) { prefs.edit().putBoolean("widget_show_fast", value).commit() }
    var widgetGradient: Boolean
        get() = prefs.getBoolean("widget_gradient", true)
        set(value) { prefs.edit().putBoolean("widget_gradient", value).commit() }
    var widgetBgImage: Boolean
        get() = prefs.getBoolean("widget_bg_image", false)
        set(value) { prefs.edit().putBoolean("widget_bg_image", value).commit() }
    var widgetBgZoom: Int
        get() = prefs.getInt("widget_bg_zoom", 100)
        set(value) { prefs.edit().putInt("widget_bg_zoom", value).commit() }
    var widgetBgX: Int
        get() = prefs.getInt("widget_bg_x", 0)
        set(value) { prefs.edit().putInt("widget_bg_x", value).commit() }
    var widgetBgY: Int
        get() = prefs.getInt("widget_bg_y", 0)
        set(value) { prefs.edit().putInt("widget_bg_y", value).commit() }
    var widgetShowCapacity: Boolean
        get() = prefs.getBoolean("widget_show_capacity", false)
        set(value) { prefs.edit().putBoolean("widget_show_capacity", value).commit() }

    // ---- LSPosed hook switches (all default OFF) ----

    var hookTelemetryJobs: Boolean
        get() = hookPrefs.getBoolean(KEY_HOOK_JOBS, false)
        set(value) = setHook(KEY_HOOK_JOBS, value)

    var hookTelemetryAlarms: Boolean
        get() = hookPrefs.getBoolean(KEY_HOOK_ALARMS, false)
        set(value) = setHook(KEY_HOOK_ALARMS, value)

    var hookWakelockCap: Boolean
        get() = hookPrefs.getBoolean(KEY_HOOK_WAKELOCK, false)
        set(value) = setHook(KEY_HOOK_WAKELOCK, value)

    private fun setHook(key: String, value: Boolean) {
        hookPrefs.edit().putBoolean(key, value).commit()
        makeHookPrefsReadable()
    }

    /**
     * LSPosed reads module preferences from the app's shared_prefs folder,
     * so the file must be readable by the hooked processes.
     */
    fun makeHookPrefsReadable() {
        runCatching {
            val dir = File(appContext.applicationInfo.dataDir, "shared_prefs")
            dir.setReadable(true, false)
            dir.setExecutable(true, false)
            val file = File(dir, "$FILE_HOOKS.xml")
            if (file.exists()) file.setReadable(true, false)
        }
    }

    // ---- Recorded samples (real drain measurement) ----

    fun samples(): List<BatterySample> {
        val raw = prefs.getString(KEY_SAMPLES, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                BatterySample(
                    timeMs = item.getLong("t"),
                    levelPercent = item.getInt("l"),
                    charging = item.getBoolean("c"),
                    temperatureC = if (item.has("temp")) {
                        item.getDouble("temp").toFloat()
                    } else {
                        null
                    }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun recordSample(snapshot: BatterySnapshot) {
        val level = snapshot.levelPercent ?: return
        val now = System.currentTimeMillis()
        val existing = samples()
        val last = existing.lastOrNull()
        // Avoid filling history with duplicates: record at most every
        // 5 minutes unless the level or charging state changed.
        if (last != null &&
            now - last.timeMs < 5 * 60_000L &&
            last.levelPercent == level &&
            last.charging == snapshot.isCharging
        ) {
            return
        }
        val updated = (existing + BatterySample(
            timeMs = now,
            levelPercent = level,
            charging = snapshot.isCharging,
            temperatureC = snapshot.temperatureC
        )).takeLast(MAX_SAMPLES)

        val array = JSONArray()
        updated.forEach { sample ->
            val item = JSONObject()
                .put("t", sample.timeMs)
                .put("l", sample.levelPercent)
                .put("c", sample.charging)
            sample.temperatureC?.let { item.put("temp", it.toDouble()) }
            array.put(item)
        }
        prefs.edit().putString(KEY_SAMPLES, array.toString()).apply()
    }

    fun clearSamples() {
        prefs.edit().remove(KEY_SAMPLES).apply()
    }

    companion object {
        const val FILE_MAIN = "battery_rock"
        const val FILE_HOOKS = "battery_rock_hooks"

        const val KEY_HOOK_JOBS = "hook_telemetry_jobs"
        const val KEY_HOOK_ALARMS = "hook_telemetry_alarms"
        const val KEY_HOOK_WAKELOCK = "hook_wakelock_cap"

        private const val KEY_THEME = "theme_mode"
        private const val KEY_DYNAMIC = "dynamic_color"
        private const val KEY_MONITORING = "monitoring"
        private const val KEY_CHARGE_ALERT = "charge_alert"
        private const val KEY_CHARGE_ALERT_PERCENT = "charge_alert_percent"
        private const val KEY_TEMP_ALERT = "temp_alert"
        private const val KEY_TEMP_ALERT_C = "temp_alert_c"
        private const val KEY_LAST_CHARGE_ALERT = "last_charge_alert_level"
        private const val KEY_LAST_TEMP_ALERT = "last_temp_alert_level"
        private const val KEY_SAMPLES = "samples"
        private const val KEY_WIDGET_STYLE = "widget_style"
        private const val KEY_WIDGET_STATUS = "widget_show_status"
        private const val KEY_WIDGET_TEMP = "widget_show_temp"
        private const val KEY_WIDGET_VOLTAGE = "widget_show_voltage"
        private const val KEY_WIDGET_POWER = "widget_show_power"
        private const val KEY_WIDGET_TAP = "widget_tap_action"

        private const val MAX_SAMPLES = 1000
    }
}
