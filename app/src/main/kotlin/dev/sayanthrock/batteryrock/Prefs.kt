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

    var setupDone: Boolean
        get() = prefs.getBoolean(KEY_SETUP_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_SETUP_DONE, value).apply()

    var chargeSoundEnabled: Boolean
        get() = prefs.getBoolean("charge_sound_on", true)
        set(v) = prefs.edit().putBoolean("charge_sound_on", v).apply()
    var unplugSoundEnabled: Boolean
        get() = prefs.getBoolean("unplug_sound_on", true)
        set(v) = prefs.edit().putBoolean("unplug_sound_on", v).apply()
    var chargeSoundUri: String?
        get() = prefs.getString("charge_sound_uri", null)
        set(v) = prefs.edit().putString("charge_sound_uri", v).apply()
    var chargeSoundName: String?
        get() = prefs.getString("charge_sound_name", null)
        set(v) = prefs.edit().putString("charge_sound_name", v).apply()
    var unplugSoundUri: String?
        get() = prefs.getString("unplug_sound_uri", null)
        set(v) = prefs.edit().putString("unplug_sound_uri", v).apply()
    var unplugSoundName: String?
        get() = prefs.getString("unplug_sound_name", null)
        set(v) = prefs.edit().putString("unplug_sound_name", v).apply()
    /** Built-in synthesized preset ids (see ChargeSound.presets). A custom
     *  audio URI, when set, takes precedence over the preset. */
    var chargeSoundPreset: String
        get() = prefs.getString("charge_sound_preset", "aurora") ?: "aurora"
        set(v) = prefs.edit().putString("charge_sound_preset", v).apply()
    var unplugSoundPreset: String
        get() = prefs.getString("unplug_sound_preset", "aurora") ?: "aurora"
        set(v) = prefs.edit().putString("unplug_sound_preset", v).apply()
    var soundVolume: Int
        get() = prefs.getInt("sound_volume", 80)
        set(v) = prefs.edit().putInt("sound_volume", v).apply()
    /** Voice alerts via the phone's real text-to-speech engine. */
    var voiceAlertEnabled: Boolean
        get() = prefs.getBoolean("voice_alert_on", false)
        set(v) = prefs.edit().putBoolean("voice_alert_on", v).apply()
    var voiceAlertLanguage: String
        get() = prefs.getString("voice_alert_lang", "Malayalam") ?: "Malayalam"
        set(v) = prefs.edit().putString("voice_alert_lang", v).apply()
    /** Live 24-hour level graph inside the home-screen widget. */
    var widgetShowGraph: Boolean
        get() = prefs.getBoolean("widget_show_graph", false)
        set(v) = prefs.edit().putBoolean("widget_show_graph", v).commit().let {}
    /** Widget animation style: None/Pulse/Wave/Orbit/Glow. Android
     *  widgets cannot animate smoothly; frames update a few times a
     *  second and pause when the screen is off. */
    var widgetAnimStyle: String
        get() = prefs.getString("widget_anim_style", "None") ?: "None"
        set(v) = prefs.edit().putString("widget_anim_style", v).commit().let {}
    var widgetAnimSpeed: String
        get() = prefs.getString("widget_anim_speed", "Normal") ?: "Normal"
        set(v) = prefs.edit().putString("widget_anim_speed", v).commit().let {}
    var widgetAnimChargingOnly: Boolean
        get() = prefs.getBoolean("widget_anim_charging_only", true)
        set(v) = prefs.edit().putBoolean("widget_anim_charging_only", v).commit().let {}

    var lowAlertEnabled: Boolean
        get() = prefs.getBoolean("low_alert_on", true)
        set(v) = prefs.edit().putBoolean("low_alert_on", v).apply()
    var lowAlertPercent: Int
        get() = prefs.getInt("low_alert_percent", 20)
        set(v) = prefs.edit().putInt("low_alert_percent", v).apply()
    var fullAlertEnabled: Boolean
        get() = prefs.getBoolean("full_alert_on", true)
        set(v) = prefs.edit().putBoolean("full_alert_on", v).apply()
    var fullAlertPercent: Int
        get() = prefs.getInt("full_alert_percent", 100)
        set(v) = prefs.edit().putInt("full_alert_percent", v).apply()
    var lowSoundUri: String?
        get() = prefs.getString("low_sound_uri", null)
        set(v) = prefs.edit().putString("low_sound_uri", v).apply()
    var lowSoundName: String?
        get() = prefs.getString("low_sound_name", null)
        set(v) = prefs.edit().putString("low_sound_name", v).apply()
    var fullSoundUri: String?
        get() = prefs.getString("full_sound_uri", null)
        set(v) = prefs.edit().putString("full_sound_uri", v).apply()
    var fullSoundName: String?
        get() = prefs.getString("full_sound_name", null)
        set(v) = prefs.edit().putString("full_sound_name", v).apply()
    var lastLowAlertLevel: Int
        get() = prefs.getInt("last_low_alert", -1)
        set(v) = prefs.edit().putInt("last_low_alert", v).apply()
    var lastFullAlertLevel: Int
        get() = prefs.getInt("last_full_alert", -1)
        set(v) = prefs.edit().putInt("last_full_alert", v).apply()
    var lockStyle: String
        get() = prefs.getString("lock_style", "Ring") ?: "Ring"
        set(v) = prefs.edit().putString("lock_style", v).apply()
    var lockReducedMotion: Boolean
        get() = prefs.getBoolean("lock_reduced_motion", false)
        set(v) = prefs.edit().putBoolean("lock_reduced_motion", v).apply()
    var lockScreenAnimEnabled: Boolean
        get() = prefs.getBoolean("lock_screen_anim", false)
        set(v) = prefs.edit().putBoolean("lock_screen_anim", v).apply()

    var badChargerEnabled: Boolean
        get() = prefs.getBoolean("bad_charger_on", true)
        set(v) = prefs.edit().putBoolean("bad_charger_on", v).apply()
    var lastBadChargerWarned: Boolean
        get() = prefs.getBoolean("bad_charger_warned", false)
        set(v) = prefs.edit().putBoolean("bad_charger_warned", v).apply()

    var nightReminderEnabled: Boolean
        get() = prefs.getBoolean("night_reminder_on", true)
        set(v) = prefs.edit().putBoolean("night_reminder_on", v).apply()
    var nightReminderPercent: Int
        get() = prefs.getInt("night_reminder_percent", 80)
        set(v) = prefs.edit().putInt("night_reminder_percent", v).apply()
    var nightStartHour: Int
        get() = prefs.getInt("night_start_hour", 22)
        set(v) = prefs.edit().putInt("night_start_hour", v).apply()
    var nightEndHour: Int
        get() = prefs.getInt("night_end_hour", 7)
        set(v) = prefs.edit().putInt("night_end_hour", v).apply()
    var lastNightReminderDay: Int
        get() = prefs.getInt("last_night_reminder_day", -1)
        set(v) = prefs.edit().putInt("last_night_reminder_day", v).apply()

    var widgetDesignPreset: String
        get() = prefs.getString("widget_design_preset", "None") ?: "None"
        set(v) = prefs.edit().putString("widget_design_preset", v).commit().let {}
    /** Ready-made full widget preset last applied (one-tap). Custom
     *  changes after applying are preserved; this is only a label. */
    var widgetFullPreset: String
        get() = prefs.getString("widget_full_preset", "Custom") ?: "Custom"
        set(v) = prefs.edit().putString("widget_full_preset", v).commit().let {}
    /** How strongly the user's own image shows inside a design preset
     *  (preset gradient stays behind/over it as a tint). 0..100. */
    var widgetPresetImageAlpha: Int
        get() = prefs.getInt("widget_preset_image_alpha", 75)
        set(v) = prefs.edit().putInt("widget_preset_image_alpha", v).commit().let {}
    var widgetVideoEnabled: Boolean
        get() = prefs.getBoolean("widget_video_on", false)
        set(v) = prefs.edit().putBoolean("widget_video_on", v).commit().let {}
    var widgetVideoLoop: Boolean
        get() = prefs.getBoolean("widget_video_loop", true)
        set(v) = prefs.edit().putBoolean("widget_video_loop", v).commit().let {}
    var widgetVideoSpeed: String
        get() = prefs.getString("widget_video_speed", "1x") ?: "1x"
        set(v) = prefs.edit().putString("widget_video_speed", v).commit().let {}
    var widgetVideoFrame: Int
        get() = prefs.getInt("widget_video_frame", 0)
        set(v) = prefs.edit().putInt("widget_video_frame", v).commit().let {}
    var widgetVideoFrames: Int
        get() = prefs.getInt("widget_video_frames", 0)
        set(v) = prefs.edit().putInt("widget_video_frames", v).commit().let {}
    var widgetIconColor: String
        get() = prefs.getString("widget_icon_color", "Auto") ?: "Auto"
        set(v) = prefs.edit().putString("widget_icon_color", v).commit().let {}
    var widgetIconSize: Int
        get() = prefs.getInt("widget_icon_size", 54)
        set(v) = prefs.edit().putInt("widget_icon_size", v).commit().let {}
    var widgetIconPhoto: Boolean
        get() = prefs.getBoolean("widget_icon_photo", false)
        set(v) = prefs.edit().putBoolean("widget_icon_photo", v).commit().let {}
    var widgetIconZoom: Int
        get() = prefs.getInt("widget_icon_zoom", 100)
        set(v) = prefs.edit().putInt("widget_icon_zoom", v).commit().let {}
    var widgetIconCorner: Int
        get() = prefs.getInt("widget_icon_corner", 50)
        set(v) = prefs.edit().putInt("widget_icon_corner", v).commit().let {}

    // ---- Status-bar icon customisation ----
    var statusStyle: String
        get() = prefs.getString("status_style", "iPhone pill") ?: "iPhone pill"
        set(v) = prefs.edit().putString("status_style", v).apply()
    var statusColor: String
        get() = prefs.getString("status_color", "Auto") ?: "Auto"
        set(v) = prefs.edit().putString("status_color", v).apply()
    var statusSize: Int
        get() = prefs.getInt("status_size", 100)
        set(v) = prefs.edit().putInt("status_size", v).apply()
    var statusShowPercent: Boolean
        get() = prefs.getBoolean("status_show_percent", true)
        set(v) = prefs.edit().putBoolean("status_show_percent", v).apply()
    var statusChargingAnim: Boolean
        get() = prefs.getBoolean("status_charging_anim", true)
        set(v) = prefs.edit().putBoolean("status_charging_anim", v).apply()
    var statusNotifIcon: Boolean
        get() = prefs.getBoolean("status_notif_icon", false)
        set(v) = prefs.edit().putBoolean("status_notif_icon", v).apply()
    var statusOverlay: Boolean
        get() = prefs.getBoolean("status_overlay", false)
        set(v) = prefs.edit().putBoolean("status_overlay", v).apply()
    /** Cover mode: opaque pill sized/placed to visually cover the
     *  system battery icon area (closest Android allows without root). */
    var statusOverlayCover: Boolean
        get() = prefs.getBoolean("status_overlay_cover", true)
        set(v) = prefs.edit().putBoolean("status_overlay_cover", v).apply()
    var statusOverlayOffsetX: Int
        get() = prefs.getInt("status_overlay_x", 0)
        set(v) = prefs.edit().putInt("status_overlay_x", v).apply()
    var statusOverlayOffsetY: Int
        get() = prefs.getInt("status_overlay_y", 0)
        set(v) = prefs.edit().putInt("status_overlay_y", v).apply()


    // ---- Ampere-style extras (own implementation, all free) ----
    var appLanguage: String
        get() = prefs.getString("app_language", "English") ?: "English"
        set(v) = prefs.edit().putString("app_language", v).apply()
    var tempUnit: String
        get() = prefs.getString("temp_unit", "Celsius") ?: "Celsius"
        set(v) = prefs.edit().putString("temp_unit", v).apply()
    var dualCellMode: Boolean
        get() = prefs.getBoolean("dual_cell_mode", false)
        set(v) = prefs.edit().putBoolean("dual_cell_mode", v).apply()
    var alarmSoundEnabled: Boolean
        get() = prefs.getBoolean("alarm_sound_on", true)
        set(v) = prefs.edit().putBoolean("alarm_sound_on", v).apply()
    var alarmToneUri: String?
        get() = prefs.getString("alarm_tone_uri", null)
        set(v) = prefs.edit().putString("alarm_tone_uri", v).apply()
    var alarmToneName: String?
        get() = prefs.getString("alarm_tone_name", null)
        set(v) = prefs.edit().putString("alarm_tone_name", v).apply()
    var notifFormat: String
        get() = prefs.getString("notif_format", "Detailed") ?: "Detailed"
        set(v) = prefs.edit().putString("notif_format", v).apply()
    var showOnLockScreen: Boolean
        get() = prefs.getBoolean("show_on_lock", true)
        set(v) = prefs.edit().putBoolean("show_on_lock", v).apply()
    var aodActivation: String
        get() = prefs.getString("aod_activation", "When charging") ?: "When charging"
        set(v) = prefs.edit().putString("aod_activation", v).apply()
    var clockStyle: String
        get() = prefs.getString("clock_style", "Digital") ?: "Digital"
        set(v) = prefs.edit().putString("clock_style", v).apply()
    var speedoStyle: String
        get() = prefs.getString("speedo_style", "Ring") ?: "Ring"
        set(v) = prefs.edit().putString("speedo_style", v).apply()
    var speedoColor: String
        get() = prefs.getString("speedo_color", "Green") ?: "Green"
        set(v) = prefs.edit().putString("speedo_color", v).apply()
    var speedoBrightness: Int
        get() = prefs.getInt("speedo_brightness", 100)
        set(v) = prefs.edit().putInt("speedo_brightness", v).apply()
    var detailsStyle: String
        get() = prefs.getString("details_style", "Chips") ?: "Chips"
        set(v) = prefs.edit().putString("details_style", v).apply()
    var showWatts: Boolean
        get() = prefs.getBoolean("show_watts", true)
        set(v) = prefs.edit().putBoolean("show_watts", v).apply()
    var percentPrimary: Boolean
        get() = prefs.getBoolean("percent_primary", true)
        set(v) = prefs.edit().putBoolean("percent_primary", v).apply()
    var moreInfoButton: Boolean
        get() = prefs.getBoolean("more_info_button", true)
        set(v) = prefs.edit().putBoolean("more_info_button", v).apply()
    var mediaControls: Boolean
        get() = prefs.getBoolean("media_controls", false)
        set(v) = prefs.edit().putBoolean("media_controls", v).apply()
    var aodNotifications: Boolean
        get() = prefs.getBoolean("aod_notifications", false)
        set(v) = prefs.edit().putBoolean("aod_notifications", v).apply()
    var torchHold: Boolean
        get() = prefs.getBoolean("torch_hold", true)
        set(v) = prefs.edit().putBoolean("torch_hold", v).apply()
    var cameraHold: Boolean
        get() = prefs.edit().let { prefs.getBoolean("camera_hold", true) }
        set(v) = prefs.edit().putBoolean("camera_hold", v).apply()
    var powerSavingScreen: Boolean
        get() = prefs.getBoolean("power_saving_screen", false)
        set(v) = prefs.edit().putBoolean("power_saving_screen", v).apply()
    var dimAfter: String
        get() = prefs.getString("dim_after", "Never") ?: "Never"
        set(v) = prefs.edit().putString("dim_after", v).apply()
    var hideAfter: String
        get() = prefs.getString("hide_after", "Never") ?: "Never"
        set(v) = prefs.edit().putString("hide_after", v).apply()
    var hideSchedule: Boolean
        get() = prefs.getBoolean("hide_schedule", false)
        set(v) = prefs.edit().putBoolean("hide_schedule", v).apply()
    var hideFromHour: Int
        get() = prefs.getInt("hide_from_hour", 22)
        set(v) = prefs.edit().putInt("hide_from_hour", v).apply()
    var hideUntilHour: Int
        get() = prefs.getInt("hide_until_hour", 6)
        set(v) = prefs.edit().putInt("hide_until_hour", v).apply()
    var doubleTapExit: Boolean
        get() = prefs.getBoolean("double_tap_exit", true)
        set(v) = prefs.edit().putBoolean("double_tap_exit", v).apply()
    var oledShift: Boolean
        get() = prefs.getBoolean("oled_shift", true)
        set(v) = prefs.edit().putBoolean("oled_shift", v).apply()
    var dateFormatStyle: String
        get() = prefs.getString("date_format_style", "EEE, d MMM") ?: "EEE, d MMM"
        set(v) = prefs.edit().putString("date_format_style", v).apply()
    var use24Hour: Boolean
        get() = prefs.getBoolean("use_24_hour", false)
        set(v) = prefs.edit().putBoolean("use_24_hour", v).apply()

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
        get() = prefs.getBoolean(KEY_TEMP_ALERT, true)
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
                    },
                    chargeCounterMah = if (item.has("mah")) item.getInt("mah") else null,
                    cycleCount = if (item.has("cyc")) item.getInt("cyc") else null,
                    wattage = if (item.has("w")) item.getDouble("w").toFloat() else null,
                    currentMa = if (item.has("ma")) item.getInt("ma") else null,
                    voltageV = if (item.has("v")) item.getDouble("v").toFloat() else null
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
            now - last.timeMs < 60_000L &&
            last.levelPercent == level &&
            last.charging == snapshot.isCharging
        ) {
            return
        }
        val updated = (existing + BatterySample(
            timeMs = now,
            levelPercent = level,
            charging = snapshot.isCharging,
            temperatureC = snapshot.temperatureC,
            chargeCounterMah = snapshot.chargeCounterMah,
            cycleCount = snapshot.cycleCount,
            wattage = snapshot.wattage,
            currentMa = snapshot.currentMa,
            voltageV = snapshot.voltageV
        )).takeLast(MAX_SAMPLES)

        val array = JSONArray()
        updated.forEach { sample ->
            val item = JSONObject()
                .put("t", sample.timeMs)
                .put("l", sample.levelPercent)
                .put("c", sample.charging)
            sample.temperatureC?.let { item.put("temp", it.toDouble()) }
            sample.chargeCounterMah?.let { item.put("mah", it) }
            sample.cycleCount?.let { item.put("cyc", it) }
            sample.wattage?.let { item.put("w", it.toDouble()) }
            sample.currentMa?.let { item.put("ma", it) }
            sample.voltageV?.let { item.put("v", it.toDouble()) }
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

        private const val KEY_SETUP_DONE = "setup_done"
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
