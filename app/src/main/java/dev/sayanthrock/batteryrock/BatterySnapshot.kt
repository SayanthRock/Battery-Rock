package dev.sayanthrock.batteryrock

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * One real reading of the device battery.
 *
 * Every value comes from Android ([BatteryManager] / the sticky
 * [Intent.ACTION_BATTERY_CHANGED] intent). A value Android does not
 * expose on this device stays null and the UI must show "Unknown"
 * instead of an invented number. The only derived values are
 * [capacityMahEstimate] and [minutesToFullEstimate], and both are
 * estimates that must be labelled as such wherever they are shown.
 * Used by every widget and the widget designer preview.
 */
data class BatterySnapshot(
    val percentage: Int?,
    val temperatureC: Float?,
    val isCharging: Boolean,
    val statusText: String,
    val healthText: String,
    val voltageMv: Int?,
    val currentMa: Float?,
    val wattageW: Float?,
    val cycleCount: Int?,
    val capacityMahEstimate: Float?,
    val minutesToFullEstimate: Int?
) {
    val percentageText: String get() = percentage?.let { "$it%" } ?: "—%"
    val temperatureText: String
        get() = temperatureC?.let { String.format(Locale.US, "%.1f°C", it) } ?: "Unknown"
    val voltageText: String
        get() = voltageMv?.let { String.format(Locale.US, "%.2f V", it / 1000f) } ?: "Unknown"
    val currentText: String
        get() = currentMa?.let { String.format(Locale.US, "%.1f A", abs(it) / 1000f) } ?: "Unknown"
    val wattageText: String
        get() = wattageW?.let { String.format(Locale.US, "%.1f W", it) } ?: "Unknown"

    /** Honest charging line: real status, estimate only when computable. */
    val chargingLine: String
        get() = when {
            !isCharging -> statusText
            minutesToFullEstimate != null -> "Charging · ~$minutesToFullEstimate min until full (est.)"
            else -> "Charging"
        }
}

fun readBatterySnapshot(context: Context): BatterySnapshot {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager

    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percentage = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
    } else {
        batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
    }

    val statusCode = intent?.getIntExtra(
        BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN
    ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN
    val isCharging = statusCode == BatteryManager.BATTERY_STATUS_CHARGING ||
        statusCode == BatteryManager.BATTERY_STATUS_FULL
    val statusText = when (statusCode) {
        BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
        BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
        BatteryManager.BATTERY_STATUS_FULL -> "Full"
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
        else -> "Unknown"
    }

    val healthText = when (intent?.getIntExtra(
        BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN
    )) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
        BatteryManager.BATTERY_HEALTH_DEAD -> "Critical"
        BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
        BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
        BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
        else -> "Unknown"
    }

    val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val temperatureC = tempRaw?.takeIf { it != Int.MIN_VALUE }?.let { it / 10f }

    val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }

    val currentUa = batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
    val currentMa = currentUa?.takeIf { it != Int.MIN_VALUE && it != 0 }?.let { it / 1000f }
    val wattageW = if (voltageMv != null && currentMa != null) {
        abs((voltageMv / 1000f) * (currentMa / 1000f))
    } else {
        null
    }

    val cycleCount = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)?.takeIf { it >= 0 }
    } else {
        null
    }

    // Capacity is only estimated when Android exposes the remaining
    // charge counter; otherwise it stays unknown, never assumed.
    val chargeCounterUaH =
        batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
    val capacityMahEstimate = if (chargeCounterUaH != null && chargeCounterUaH > 0 &&
        percentage != null && percentage > 0
    ) {
        (chargeCounterUaH / 1000f) * (100f / percentage)
    } else {
        null
    }

    val minutesToFullEstimate = if (isCharging && percentage != null && percentage < 100 &&
        capacityMahEstimate != null && currentMa != null && currentMa != 0f
    ) {
        val remainingMah = capacityMahEstimate * ((100 - percentage) / 100f)
        val minutes = (remainingMah / abs(currentMa) * 60f).roundToInt()
        minutes.takeIf { it in 1..(24 * 60) }
    } else {
        null
    }

    return BatterySnapshot(
        percentage = percentage,
        temperatureC = temperatureC,
        isCharging = isCharging,
        statusText = statusText,
        healthText = healthText,
        voltageMv = voltageMv,
        currentMa = currentMa,
        wattageW = wattageW,
        cycleCount = cycleCount,
        capacityMahEstimate = capacityMahEstimate,
        minutesToFullEstimate = minutesToFullEstimate
    )
}
