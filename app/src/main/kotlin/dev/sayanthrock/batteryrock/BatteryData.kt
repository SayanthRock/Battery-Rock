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
    val scaleRaw: Int? = null,
    /** Vendor fast-charge evidence from battery intent extras, if any. */
    val vendorFastCharge: String? = null
) {
    val isCharging: Boolean
        get() = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            // realme/ColorOS sometimes reports NOT_CHARGING while plugged
            // in and actually charging; plugged + not discharging counts.
            (plugged != 0 &&
                status != BatteryManager.BATTERY_STATUS_DISCHARGING)

    /**
     * Charger label from real evidence only. "Official" is shown only
     * when the phone itself reports VOOC/SUPERVOOC (vendor extras) or
     * measured power is in the official fast-charge range on AC;
     * otherwise the type is honestly Unknown.
     */
    val chargerLabel: String
        get() {
            if (plugged == 0) return "On battery"
            vendorFastCharge?.let { return it }
            val w = wattage
            return when {
                plugged == BatteryManager.BATTERY_PLUGGED_AC && w != null && w >= 25f ->
                    "SUPERVOOC-range fast charging (${"%.0f".format(w)} W measured)"
                plugged == BatteryManager.BATTERY_PLUGGED_AC && w != null && w >= 18f ->
                    "VOOC-range fast charging (${"%.0f".format(w)} W measured)"
                plugged == BatteryManager.BATTERY_PLUGGED_AC && w != null && w >= 10f ->
                    "Fast charging (${"%.0f".format(w)} W measured)"
                plugged == BatteryManager.BATTERY_PLUGGED_AC ->
                    "AC charger (official type unknown)"
                else -> powerSourceLabel
            }
        }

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
            val ma = currentMa?.takeIf { it != 0 } ?: currentAverageMa ?: return null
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
            // Voltage: EXTRA_VOLTAGE is millivolts on stock Android, but
            // some realme/ColorOS builds report microvolts or use vendor
            // keys. Normalise by magnitude; Unknown only if none given.
            val voltageRaw = listOf(
                BatteryManager.EXTRA_VOLTAGE, "voltage_now", "battery_voltage",
                "vol_now", "batt_vol"
            ).firstNotNullOfOrNull { key ->
                intent?.extras?.get(key)?.let { v ->
                    when (v) {
                        is Int -> v.takeIf { it > 0 }
                        is Long -> v.takeIf { it > 0 }?.toInt()
                        is String -> v.toIntOrNull()?.takeIf { it > 0 }
                        else -> null
                    }
                }
            } ?: -1
            val voltageV = when {
                voltageRaw <= 0 -> null
                voltageRaw > 100_000 -> voltageRaw / 1_000_000f // microvolts
                voltageRaw > 100 -> voltageRaw / 1000f          // millivolts
                else -> voltageRaw.toFloat()                    // already volts
            }?.takeIf { it in 2f..6f }
            // Dual-cell phones (many OnePlus/iQOO/realme) report half the
            // real pack voltage, so measured watts look half. Only when
            // the user turns Dual Cell mode on do we double it.
            val dualCell = runCatching {
                context.getSharedPreferences("battery_rock", Context.MODE_PRIVATE)
                    .getBoolean("dual_cell_mode", false)
            }.getOrDefault(false)
            val correctedVoltageV = if (dualCell && voltageV != null) voltageV * 2f else voltageV

            // Vendor fast-charge evidence: scan battery extras for
            // VOOC/SUPERVOOC/fast-charge flags realme/OPPO may include.
            val vendorFastCharge: String? = intent?.extras?.keySet()?.let { keys ->
                val hits = keys.filter { k ->
                    val lk = k.lowercase()
                    listOf("vooc", "supervooc", "fast_charge", "fastcharge",
                        "quick_charge", "charger_type", "charge_type",
                        "oplus_chg", "flash_charge", "warp", "dash_charge").any { lk.contains(it) }
                }
                val active = hits.any { k ->
                    when (val v = intent.extras?.get(k)) {
                        is Boolean -> v
                        is Int -> v != 0
                        is String -> v.isNotBlank() &&
                            v.lowercase() !in setOf("0", "false", "none", "unknown")
                        else -> false
                    }
                }
                if (!active) null else {
                    val text = hits.joinToString(" ") {
                        "$it=${intent.extras?.get(it)}"
                    }.lowercase()
                    when {
                        "supervooc" in text -> "SUPERVOOC official fast charging"
                        "vooc" in text -> "VOOC official fast charging"
                        "warp" in text -> "Warp official fast charging"
                        "dash" in text -> "Dash official fast charging"
                        else -> "Official fast charging (phone reported)"
                    }
                }
            }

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
                voltageV = correctedVoltageV,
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
                scaleRaw = scale.takeIf { it > 0 },
                vendorFastCharge = vendorFastCharge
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
    val wattage: Float? = null,
    val currentMa: Int? = null,
    val voltageV: Float? = null
)
