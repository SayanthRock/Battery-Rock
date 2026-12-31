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

/** Real device state for the Improve tab. Read-only; changes happen in
 *  the system Settings screens each card opens. */
object DeviceChecks {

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
}
