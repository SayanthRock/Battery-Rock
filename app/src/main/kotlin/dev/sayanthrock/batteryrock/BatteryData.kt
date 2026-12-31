package dev.sayanthrock.batteryrock

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlin.math.abs

/**
 * One real reading from Android. Every field is either a value Android
 * actually reported, or null when the device does not provide it.
 * Nothing here is invented, assumed or hard-coded.
 */
data class BatterySnapshot(
    val levelPercent: Int?,
    val status: Int,
    val health: Int,
    val plugged: Int,
    val temperatureC: Float?,
    val voltageV: Float?,
    val currentMa: Int?,
    val chargeCounterMah: Int?,
    val cycleCount: Int?,
    val chargeTimeRemainingMs: Long?,
    val technology: String?,
    val present: Boolean,
    val capacityPercent: Int? = null,
    val currentAverageMa: Int? = null,
    val energyCounterWh: Float? = null,
    val batteryLow: Boolean? = null,
    val levelRaw: Int? = null,
    val scaleRaw: Int? = null
) {
    val isCharging: Boolean
        get() = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

    val statusLabel: String
        get() = when (status) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }

    val healthLabel: String
        get() = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheating"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }

    val powerSourceLabel: String
        get() = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            BatteryManager.BATTERY_PLUGGED_DOCK -> "Dock"
            0 -> "On battery"
            else -> "Unknown"
        }

    /** Computed from real voltage and current, so it is labelled as such. */
    val wattage: Float?
        get() {
            val v = voltageV ?: return null
            val ma = currentMa ?: return null
            if (ma == 0) return null
            return v * abs(ma) / 1000f
        }

    companion object {
        fun read(context: Context): BatterySnapshot {
            val manager = context.getSystemService(BatteryManager::class.java)
            val intent: Intent? = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )

            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val levelPercent = if (level >= 0 && scale > 0) level * 100 / scale else null

            val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
                ?: Int.MIN_VALUE
            val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1

            val currentUa = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                ?: Int.MIN_VALUE
            val chargeCounterUah =
                manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                    ?: Int.MIN_VALUE

            val cycleCount = if (Build.VERSION.SDK_INT >= 34) {
                intent?.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT, -1)
                    ?.takeIf { it >= 0 }
            } else {
                null
            }

            val chargeTimeRemaining = if (Build.VERSION.SDK_INT >= 28) {
                manager?.computeChargeTimeRemaining()?.takeIf { it > 0 }
            } else {
                null
            }

            val capacity = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                ?: Int.MIN_VALUE
            val currentAvgUa = manager?.getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) ?: Int.MIN_VALUE
            val energyNwh = manager?.getLongProperty(
                BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER) ?: Long.MIN_VALUE
            return BatterySnapshot(
                levelPercent = levelPercent,
                status = intent?.getIntExtra(
                    BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN
                ) ?: BatteryManager.BATTERY_STATUS_UNKNOWN,
                health = intent?.getIntExtra(
                    BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN
                ) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN,
                plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0,
                temperatureC = if (tempTenths == Int.MIN_VALUE) null else tempTenths / 10f,
                voltageV = if (voltageMv > 0) voltageMv / 1000f else null,
                currentMa = if (currentUa == Int.MIN_VALUE) null else currentUa / 1000,
                chargeCounterMah = if (chargeCounterUah == Int.MIN_VALUE || chargeCounterUah <= 0) {
                    null
                } else {
                    chargeCounterUah / 1000
                },
                cycleCount = cycleCount,
                chargeTimeRemainingMs = chargeTimeRemaining,
                technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY),
                present = intent?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false) ?: false,
                capacityPercent = capacity.takeIf { it in 0..100 },
                currentAverageMa = if (currentAvgUa == Int.MIN_VALUE) null else currentAvgUa / 1000,
                energyCounterWh = if (energyNwh == Long.MIN_VALUE || energyNwh <= 0) null
                    else energyNwh / 1_000_000_000f,
                batteryLow = if (intent?.hasExtra(BatteryManager.EXTRA_BATTERY_LOW) == true)
                    intent.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false) else null,
                levelRaw = level.takeIf { it >= 0 },
                scaleRaw = scale.takeIf { it > 0 }
            )
        }
    }
}

/** A recorded real sample, used for honest drain measurement. */
data class BatterySample(
    val timeMs: Long,
    val levelPercent: Int,
    val charging: Boolean,
    val temperatureC: Float?,
    val chargeCounterMah: Int? = null,
    val cycleCount: Int? = null,
    val wattage: Float? = null
)
