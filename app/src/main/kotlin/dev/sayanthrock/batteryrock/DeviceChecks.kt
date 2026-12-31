package dev.sayanthrock.batteryrock

import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.hardware.display.DisplayManager
import java.io.File
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock

/** Real device state for the Improve tab. Read-only; changes happen in
 *  the system Settings screens each card opens. */
object DeviceChecks {

    /** Brand family from Build fields (real device data). */
    fun brandFamily(): String {
        val b = (Build.BRAND + " " + Build.MANUFACTURER).lowercase()
        return when {
            listOf("oppo", "realme", "oneplus", "oplus").any { it in b } ->
                "OPPO / realme / OnePlus (ColorOS family)"
            "samsung" in b -> "Samsung (One UI)"
            listOf("xiaomi", "redmi", "poco").any { it in b } ->
                "Xiaomi / Redmi / POCO (HyperOS/MIUI)"
            listOf("vivo", "iqoo").any { it in b } -> "vivo / iQOO (Funtouch/OriginOS)"
            "motorola" in b || "moto" in b -> "Motorola"
            "google" in b -> "Google Pixel"
            "nothing" in b -> "Nothing"
            listOf("honor", "huawei").any { it in b } -> "HONOR / Huawei"
            "sony" in b -> "Sony"
            "asus" in b -> "ASUS"
            listOf("infinix", "tecno", "itel").any { it in b } ->
                "Infinix / Tecno / itel"
            else -> "Unknown brand (${Build.BRAND})"
        }
    }

    /** Per-brand background/charging guidance. Guidance only; Battery-Rock
     *  reads the same real Android battery data on every brand and never
     *  claims a brand feature the phone did not report. */
    fun brandGuidance(): String = when {
        brandFamily().startsWith("OPPO") ->
            "VOOC/SUPERVOOC/Warp fast charging is shown only when the phone " +
            "reports it or measured watts prove it. Allow autostart and set " +
            "battery use to unrestricted so alerts keep working."
        brandFamily().startsWith("Samsung") ->
            "Super Fast Charging is shown from measured watts. In Settings → " +
            "Battery → Background usage limits, keep Battery-Rock out of " +
            "sleeping apps."
        brandFamily().startsWith("Xiaomi") ->
            "HyperCharge/Turbo charging is shown from measured watts. Allow " +
            "autostart and set battery saver to No restrictions for alerts."
        brandFamily().startsWith("vivo") ->
            "FlashCharge is shown from measured watts. Allow autostart and " +
            "background power use for alerts."
        brandFamily().startsWith("Google") ->
            "Adaptive charging is a system feature; Battery-Rock shows real " +
            "watts/voltage and alerts as Android reports them."
        brandFamily().startsWith("HONOR") ->
            "SuperCharge is shown from measured watts. Allow manual manage / " +
            "autostart in battery settings for alerts."
        else ->
            "Battery-Rock shows real voltage, current and watts as Android " +
            "reports them; anything the phone does not report is Unknown. " +
            "Allow background use for alerts."
    }


    fun isPowerSaveMode(context: Context): Boolean = runCatching {
        context.getSystemService(PowerManager::class.java)?.isPowerSaveMode ?: false
    }.getOrDefault(false)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean = runCatching {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    }.getOrDefault(false)

    fun isBackgroundRestricted(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 28) {
            context.getSystemService(ActivityManager::class.java)
                ?.isBackgroundRestricted ?: false
        } else {
            false
        }
    }.getOrDefault(false)

    /** Android's own standby bucket for this app, as a readable label. */
    fun standbyBucketLabel(context: Context): String = runCatching {
        if (Build.VERSION.SDK_INT < 28) return@runCatching "Not available"
        val bucket = context.getSystemService(UsageStatsManager::class.java)
            ?.appStandbyBucket ?: return@runCatching "Unknown"
        when (bucket) {
            UsageStatsManager.STANDBY_BUCKET_ACTIVE -> "Active"
            UsageStatsManager.STANDBY_BUCKET_WORKING_SET -> "Working set"
            UsageStatsManager.STANDBY_BUCKET_FREQUENT -> "Frequent"
            UsageStatsManager.STANDBY_BUCKET_RARE -> "Rare"
            UsageStatsManager.STANDBY_BUCKET_RESTRICTED -> "Restricted"
            else -> "Bucket $bucket"
        }
    }.getOrDefault("Unknown")

    fun dataSaverLabel(context: Context): String = runCatching {
        val manager = context.getSystemService(ConnectivityManager::class.java)
            ?: return@runCatching "Unknown"
        when (manager.restrictBackgroundStatus) {
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED -> "On"
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_WHITELISTED ->
                "On (this app allowed)"
            ConnectivityManager.RESTRICT_BACKGROUND_STATUS_DISABLED -> "Off"
            else -> "Unknown"
        }
    }.getOrDefault("Unknown")

    fun screenTimeoutLabel(context: Context): String {
        val ms = runCatching {
            Settings.System.getInt(
                context.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT
            )
        }.getOrNull() ?: return "Unknown"
        return when {
            ms == Int.MAX_VALUE -> "Never"
            ms < 60_000 -> "${ms / 1000} seconds"
            else -> "${ms / 60_000} minutes"
        }
    }

    fun brightnessLabel(context: Context): String {
        val mode = runCatching {
            Settings.System.getInt(
                context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE
            )
        }.getOrNull()
        val value = runCatching {
            Settings.System.getInt(
                context.contentResolver, Settings.System.SCREEN_BRIGHTNESS
            )
        }.getOrNull()
        val modeLabel = when (mode) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC -> "Auto"
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL -> "Manual"
            else -> "Unknown"
        }
        return if (value != null) "$modeLabel · $value/255" else modeLabel
    }

    fun refreshRateLabel(context: Context): String = runCatching {
        val display = context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            ?: return@runCatching "Unknown"
        val current = display.refreshRate
        val max = display.supportedModes.maxOfOrNull { it.refreshRate } ?: current
        if (max > current + 1f) {
            "${current.toInt()} Hz now · up to ${max.toInt()} Hz"
        } else {
            "${current.toInt()} Hz"
        }
    }.getOrDefault("Unknown")

    fun wifiLabel(context: Context): String =
        when (runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.WIFI_ON)
        }.getOrNull()) {
            1 -> "On"
            0 -> "Off"
            else -> "Unknown"
        }

    fun bluetoothLabel(context: Context): String =
        when (runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON)
        }.getOrNull()) {
            1 -> "On"
            0 -> "Off"
            else -> "Unknown"
        }

    fun locationLabel(context: Context): String =
        when (runCatching {
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.LOCATION_MODE)
        }.getOrNull()) {
            Settings.Secure.LOCATION_MODE_OFF -> "Off"
            Settings.Secure.LOCATION_MODE_SENSORS_ONLY -> "Device only"
            Settings.Secure.LOCATION_MODE_BATTERY_SAVING -> "Battery saving"
            Settings.Secure.LOCATION_MODE_HIGH_ACCURACY -> "High accuracy"
            else -> "Unknown"
        }

    fun autoSyncLabel(context: Context): String = runCatching {
        if (android.content.ContentResolver.getMasterSyncAutomatically()) "On" else "Off"
    }.getOrDefault("Unknown")

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** Honest root detection: looks for su/Magisk, never runs su. */
    fun rootLabel(context: Context): String {
        val suPaths = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su",
            "/data/adb/magisk", "/data/adb/ksu", "/data/adb/ap"
        )
        val found = suPaths.any { File(it).exists() }
        val magiskApp = runCatching {
            context.packageManager.getPackageInfo("com.topjohnwu.magisk", 0)
            true
        }.getOrDefault(false)
        return when {
            ModuleStatus.isModuleActive() -> "LSPosed module active"
            found || magiskApp -> "Root detected (module not active)"
            else -> "Not detected"
        }
    }

    /** Opens a system Settings screen, falling back to main Settings. */
    fun openSettings(context: Context, action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
    }

    fun openAppDetails(context: Context, packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun thermalLabel(context: Context): String = runCatching {
        if (Build.VERSION.SDK_INT < 29) return@runCatching "Not available"
        when (context.getSystemService(PowerManager::class.java)?.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> "None"
            PowerManager.THERMAL_STATUS_LIGHT -> "Light"
            PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
            PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
            PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
            PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
            PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
            else -> "Unknown"
        }
    }.getOrDefault("Unknown")

    fun screenOnLabel(context: Context): String = runCatching {
        if (context.getSystemService(PowerManager::class.java)?.isInteractive == true)
            "Screen on" else "Screen off"
    }.getOrDefault("Unknown")

    fun deviceIdleLabel(context: Context): String = runCatching {
        if (Build.VERSION.SDK_INT < 23) "Not available"
        else if (context.getSystemService(PowerManager::class.java)?.isDeviceIdleMode == true)
            "Doze (device idle)" else "Not in Doze"
    }.getOrDefault("Unknown")

    fun uptimeLabel(): String {
        val ms = SystemClock.elapsedRealtime()
        val h = ms / 3_600_000; val m = (ms % 3_600_000) / 60_000
        return if (h >= 24) "${h / 24} d ${h % 24} h" else "$h h $m min"
    }

    fun storageLabel(): String = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes; val free = stat.availableBytes
        fun gb(b: Long) = "%.1f GB".format(b / 1_000_000_000.0)
        "${gb(free)} free of ${gb(total)}"
    }.getOrDefault("Unknown")

    fun storageFraction(): Float? = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        if (stat.totalBytes > 0) stat.availableBytes.toFloat() / stat.totalBytes else null
    }.getOrNull()

    fun ramLabel(context: Context): String = runCatching {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(info)
        fun gb(b: Long) = "%.1f GB".format(b / 1_000_000_000.0)
        "${gb(info.availMem)} available of ${gb(info.totalMem)}" +
            if (info.lowMemory) " · low memory" else ""
    }.getOrDefault("Unknown")

    fun ramFraction(context: Context): Float? = runCatching {
        val info = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java)?.getMemoryInfo(info)
        if (info.totalMem > 0) info.availMem.toFloat() / info.totalMem else null
    }.getOrNull()

    fun displayLabel(context: Context): String = runCatching {
        val display = context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            ?: return@runCatching "Unknown"
        val mode = display.mode
        "${mode.physicalWidth} × ${mode.physicalHeight} · ${display.refreshRate.toInt()} Hz"
    }.getOrDefault("Unknown")

    /** Design capacity only if the phone actually exposes it: power profile
     *  reflection or readable power_supply sysfs. Null = Unknown, never guessed. */
    @Volatile private var cachedDesignMah: Int? = null
    @Volatile private var designCacheDone = false

    fun designCapacityMah(context: Context): Int? {
        if (designCacheDone) return cachedDesignMah
        val result = designCapacityMahUncached(context)
        cachedDesignMah = result; designCacheDone = true
        return result
    }

    private fun designCapacityMahUncached(context: Context): Int? {
        // sysfs charge_full_design / energy_full_design (micro units)
        for (path in listOf(
            "/sys/class/power_supply/battery/charge_full_design",
            "/sys/class/power_supply/battery/charge_full"
        )) {
            val v = runCatching { File(path).readText().trim().toLongOrNull() }.getOrNull()
            if (v != null && v > 0) {
                val mah = if (v > 100_000) v / 1000 else v
                if (mah in 500..20000) return mah.toInt()
            }
        }
        return runCatching {
            val cls = Class.forName("com.android.internal.os.PowerProfile")
            val ctor = cls.getConstructor(Context::class.java)
            val profile = ctor.newInstance(context)
            val value = cls.getMethod("getBatteryCapacity").invoke(profile) as? Double
            value?.takeIf { it in 500.0..20000.0 }?.toInt()
        }.getOrNull()
    }
}
