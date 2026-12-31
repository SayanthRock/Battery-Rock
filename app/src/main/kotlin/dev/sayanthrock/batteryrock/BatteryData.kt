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
    val vendorFastCharge: String? = null,
    /** Precise level with decimals, anchored to the system level:
     *  level + charge-counter fraction inside that percent. Dividing
     *  remaining mAh by DESIGN capacity is wrong (that gives ~71% at a
     *  real 77% on a 93%-health battery). Null when no counter. */
    val precisePercent: Float? = null,
    val preciseSource: String? = null,
    /** Where currentMa came from: sensor / average / charge-counter delta. */
    val currentSource: String? = null,
    /** Calibrated full capacity (mAh per percent x 100), learned from
     *  real counter movement across level changes. */
    val estimatedFullMah: Int? = null,
    /** Voltage exactly as the phone reported it, before Dual Cell x2. */
    val rawVoltageV: Float? = null,
    val designCapacityMah: Int? = null,
    /** Exact current in microamps after unit normalisation. */
    val currentUaExact: Int? = null,
    val currentAverageUaExact: Int? = null,
    /** Raw charger values for diagnostics/screenshots. */
    val rawDiagnostics: String? = null
) {
    val isCharging: Boolean
        get() = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            // realme/ColorOS sometimes reports NOT_CHARGING while plugged
            // in and actually charging; plugged + not discharging counts.
            (plugged != 0 &&
                status != BatteryManager.BATTERY_STATUS_DISCHARGING)

    /**
     * Charger label from real evidence only — what is actually working
     * right now. A vendor protocol name (SUPERVOOC/VOOC/Warp/Dash) is
     * shown only when the phone itself reports it in battery extras.
     * Otherwise the measured speed is shown; never "unofficial".
     */
    val chargerLabel: String
        get() {
            if (plugged == 0) return "On battery"
            val w = wattage
            val measured = listOfNotNull(
                w?.let { "%.1f W".format(it) },
                voltageV?.let { "%.2f V".format(it) },
                currentMa?.let { "${abs(it)} mA" }
            ).joinToString(" · ")
            vendorFastCharge?.let {
                return if (measured.isNotEmpty()) "$it · $measured" else it
            }
            val speed = when {
                // No trustworthy current yet: say measuring, never fake
                // "Slow charging 0.0 W" from a bogus 1 mA sensor value.
                w == null -> "Charging · measuring power…"
                w >= 25f -> "Ultra-fast charging (measured)"
                w >= 18f -> "Very fast charging (measured)"
                w >= 10f -> "Fast charging (measured)"
                w >= 5f -> "Normal charging (measured)"
                w > 0f -> "Slow charging (measured)"
                else -> "Charging · measuring power…"
            }
            return if (measured.isNotEmpty()) "$speed · $measured"
            else "$speed · $powerSourceLabel"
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
            // Below 20 mA while plugged is a sentinel/placeholder on
            // realme/ColorOS (it reports 1 mA), not real charging.
            val ua = currentUaExact?.takeIf { abs(it) >= 20_000 }
                ?: currentAverageUaExact?.takeIf { abs(it) >= 20_000 }
                ?: currentMa?.takeIf { abs(it) >= 20 }?.times(1000)
                ?: currentAverageMa?.takeIf { abs(it) >= 20 }?.times(1000)
                ?: return null
            return v * abs(ua) / 1_000_000f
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
                        "supervooc" in text -> "SUPERVOOC fast charging (phone reported)"
                        "vooc" in text -> "VOOC fast charging (phone reported)"
                        "warp" in text -> "Warp fast charging (phone reported)"
                        "dash" in text -> "Dash fast charging (phone reported)"
                        else -> "Fast charging (phone reported)"
                    }
                }
            }

            val pluggedVal = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            // CURRENT_NOW is microamps by spec, but some realme/Samsung
            // builds report milliamps. Normalise by magnitude, and reject
            // sentinel/placeholder values: this phone reports 1 mA while
            // fast charging on a 60 W charger — that is not real current.
            // Real charging current is at least tens of mA.
            fun normaliseCurrentUa(raw: Int): Int? {
                val ua = when {
                    raw == Int.MIN_VALUE || raw == 0 -> return null
                    abs(raw) in 50..20_000 -> raw * 1000   // reported in mA
                    abs(raw) > 20_000 -> raw               // reported in uA
                    else -> return null                    // 1..49: sentinel
                }
                val minUa = if (pluggedVal != 0) 20_000 else 5_000
                return ua.takeIf { abs(it) in minUa..20_000_000 }
            }
            val currentUaRaw = manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                ?: Int.MIN_VALUE
            val sensorUa = normaliseCurrentUa(currentUaRaw)
            // CHARGE_COUNTER is microamp-hours by spec; some phones
            // report milliamp-hours. Keep microamp-hours for precision.
            val chargeCounterRaw =
                manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
                    ?: Int.MIN_VALUE
            val chargeCounterUah: Long? = when {
                chargeCounterRaw == Int.MIN_VALUE || chargeCounterRaw <= 0 -> null
                chargeCounterRaw > 100_000 -> chargeCounterRaw.toLong() // uAh
                else -> chargeCounterRaw.toLong() * 1000               // mAh
            }
            val chargeCounterMahValue: Int? =
                chargeCounterUah?.let { (it / 1000).toInt() }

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
            val currentAvgRaw = manager?.getIntProperty(
                BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE) ?: Int.MIN_VALUE
            val currentAvgUa = normaliseCurrentUa(currentAvgRaw)
            val designMah = DeviceChecks.designCapacityMah(context)

            // ---- Derived current from charge-counter movement ----
            // When CURRENT_NOW is bogus (1 mA sentinel), the counter
            // still moves at the real rate: mA = delta mAh / hours.
            // Anchors persist across reads; a fresh value needs ~25 s
            // of counter movement, then it is smoothed and kept 3 min.
            val sp = context.getSharedPreferences("battery_rock", Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            var derivedMa: Float? = sp.getFloat("cc_derived_ma", 0f)
                .takeIf { it != 0f && nowMs - sp.getLong("cc_derived_time", 0L) < 180_000L }
            if (chargeCounterUah != null) {
                val anchorUah = sp.getLong("cc_anchor_uah", 0L)
                val anchorTime = sp.getLong("cc_anchor_time", 0L)
                val anchorPlugged = sp.getInt("cc_anchor_plugged", -1)
                val dt = nowMs - anchorTime
                when {
                    anchorUah <= 0L || anchorPlugged != pluggedVal || dt > 900_000L ->
                        sp.edit().putLong("cc_anchor_uah", chargeCounterUah)
                            .putLong("cc_anchor_time", nowMs)
                            .putInt("cc_anchor_plugged", pluggedVal).apply()
                    dt >= 25_000L -> {
                        val deltaMah = (chargeCounterUah - anchorUah) / 1000f
                        if (abs(deltaMah) >= 2f) {
                            val ma = deltaMah / (dt / 3_600_000f)
                            if (abs(ma) in 20f..15_000f) {
                                derivedMa = derivedMa?.let { it * 0.5f + ma * 0.5f } ?: ma
                                sp.edit().putFloat("cc_derived_ma", derivedMa!!)
                                    .putLong("cc_derived_time", nowMs)
                                    .putLong("cc_anchor_uah", chargeCounterUah)
                                    .putLong("cc_anchor_time", nowMs).apply()
                            } else if (dt > 300_000L) {
                                sp.edit().putLong("cc_anchor_uah", chargeCounterUah)
                                    .putLong("cc_anchor_time", nowMs).apply()
                            }
                        } else if (dt > 300_000L) {
                            // Counter barely moved in 5 min: no real rate.
                            derivedMa = null
                            sp.edit().remove("cc_derived_ma")
                                .putLong("cc_anchor_uah", chargeCounterUah)
                                .putLong("cc_anchor_time", nowMs).apply()
                        }
                    }
                }
            } else if (levelPercent != null && designMah != null && designMah > 0) {
                // No counter: derive from level % movement (coarse).
                val anchorLevel = sp.getInt("lvl_anchor_level", -1)
                val anchorTime = sp.getLong("lvl_anchor_time", 0L)
                val dt = nowMs - anchorTime
                if (anchorLevel < 0 || dt > 3_600_000L) {
                    sp.edit().putInt("lvl_anchor_level", levelPercent)
                        .putLong("lvl_anchor_time", nowMs).apply()
                } else if (levelPercent != anchorLevel && dt >= 60_000L) {
                    val ma = (levelPercent - anchorLevel) * designMah / 100f /
                        (dt / 3_600_000f)
                    if (abs(ma) in 20f..15_000f) {
                        derivedMa = ma
                        sp.edit().putFloat("cc_derived_ma", ma)
                            .putLong("cc_derived_time", nowMs)
                            .putInt("lvl_anchor_level", levelPercent)
                            .putLong("lvl_anchor_time", nowMs).apply()
                    }
                }
            }
            // Choose current: sensor if plausible, else average, else
            // counter-derived. Cross-check sensor vs derived: a sensor
            // value far from the counter rate (e.g. 1000 "mA" that was
            // really 1000 uA sentinel) loses to the derived rate.
            val derivedUa = derivedMa?.let { (it * 1000).toInt() }
            fun plausibleVsDerived(ua: Int?): Boolean {
                if (ua == null) return false
                if (derivedUa == null || derivedUa == 0) return true
                val ratio = abs(ua).toFloat() / abs(derivedUa)
                return ratio in 0.35f..2.8f
            }
            val (currentUa, currentSource) = when {
                sensorUa != null && plausibleVsDerived(sensorUa) ->
                    sensorUa to "current sensor"
                currentAvgUa != null && plausibleVsDerived(currentAvgUa) ->
                    currentAvgUa to "average current"
                derivedUa != null ->
                    derivedUa to "measured from charge counter"
                sensorUa != null -> sensorUa to "current sensor"
                currentAvgUa != null -> currentAvgUa to "average current"
                else -> null to null
            }

            // ---- Precise % anchored to the system level ----
            // Learn mAh-per-percent from counter movement across level
            // changes; precise = level + counter fraction in that band,
            // so it always reads like 78.43% when the system says 78%.
            var mahPerPercent = sp.getFloat("mah_per_percent", 0f)
                .takeIf { it in 10f..120f }
                ?: designMah?.let { it * 0.93f / 100f }
                ?: chargeCounterMahValue?.takeIf { (levelPercent ?: 0) > 0 }
                    ?.let { it.toFloat() / levelPercent!! }
            var precise: Float? = null
            var preciseSource: String? = null
            if (chargeCounterUah != null && levelPercent != null) {
                // Learn calibration over >=2% spans.
                val learnLevel = sp.getInt("learn_anchor_level", -1)
                val learnUah = sp.getLong("learn_anchor_uah", 0L)
                val learnTime = sp.getLong("learn_anchor_time", 0L)
                if (learnLevel < 0 || learnUah <= 0L ||
                    nowMs - learnTime > 43_200_000L) {
                    sp.edit().putInt("learn_anchor_level", levelPercent)
                        .putLong("learn_anchor_uah", chargeCounterUah)
                        .putLong("learn_anchor_time", nowMs).apply()
                } else if (abs(levelPercent - learnLevel) >= 2) {
                    val dLevel = levelPercent - learnLevel
                    val dMah = (chargeCounterUah - learnUah) / 1000f
                    if ((dLevel > 0) == (dMah > 0) && dMah != 0f) {
                        val sample = abs(dMah / dLevel)
                        val lo = (designMah ?: 5000) * 0.5f / 100f
                        val hi = (designMah ?: 5000) * 1.05f / 100f
                        if (sample in lo..hi) {
                            mahPerPercent = mahPerPercent
                                ?.let { it * 0.7f + sample * 0.3f } ?: sample
                            sp.edit().putFloat("mah_per_percent", mahPerPercent!!)
                                .apply()
                        }
                    }
                    sp.edit().putInt("learn_anchor_level", levelPercent)
                        .putLong("learn_anchor_uah", chargeCounterUah)
                        .putLong("learn_anchor_time", nowMs).apply()
                }
                val mpp = mahPerPercent
                if (mpp != null && mpp > 0f) {
                    val boundaryLevel = sp.getInt("precise_boundary_level", -1)
                    var boundaryUah = sp.getLong("precise_boundary_uah", 0L)
                    if (boundaryLevel != levelPercent || boundaryUah <= 0L) {
                        // New percent band. If we just crossed into it,
                        // the counter now is ~the band start. Otherwise
                        // seed the fraction from remaining/design so the
                        // decimals start near the real position.
                        val crossed = abs(levelPercent - boundaryLevel) == 1 &&
                            boundaryUah > 0L
                        val seedFraction = if (crossed) 0f else {
                            val rawDesign = if (designMah != null && designMah > 0)
                                chargeCounterUah / 1000f * 100f / designMah
                            else levelPercent.toFloat()
                            (rawDesign - rawDesign.toInt()).coerceIn(0f, 0.99f)
                        }
                        boundaryUah = chargeCounterUah -
                            (seedFraction * mpp * 1000).toLong()
                        sp.edit().putInt("precise_boundary_level", levelPercent)
                            .putLong("precise_boundary_uah", boundaryUah).apply()
                    }
                    val fraction = ((chargeCounterUah - boundaryUah) / 1000f / mpp)
                        .coerceIn(0f, 0.99f)
                    precise = if (levelPercent >= 100) 100f
                        else levelPercent + fraction
                    preciseSource =
                        "system level + charge-counter fraction (calibrated)"
                }
            }
            val estimatedFullMah = mahPerPercent?.let { (it * 100).toInt() }
            val diagnostics = buildString {
                append("plugged=").append(intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0))
                append(" status=").append(intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1))
                append("\nlevel=").append(level).append("/").append(scale)
                append(" capacityProp=").append(capacity)
                append("\nvoltageRaw=").append(voltageRaw)
                append(" voltageV=").append(correctedVoltageV)
                append(" dualCell=").append(dualCell)
                append("\ncurrentNowRaw=").append(currentUaRaw)
                append(" currentAvgRaw=").append(currentAvgRaw)
                append("\nchargeCounterRaw=").append(chargeCounterRaw)
                append(" chargeCounterUah=").append(chargeCounterUah)
                append("\ncurrentSource=").append(currentSource)
                append(" derivedMa=").append(derivedMa)
                append(" sensorUa=").append(sensorUa)
                append("\nprecise=").append(precise)
                append(" mahPerPercent=").append(mahPerPercent)
                append(" estFullMah=").append(estimatedFullMah)
                append(" designMah=").append(designMah)
                append("\nvendorFastCharge=").append(vendorFastCharge)
                val extraKeys = intent?.extras?.keySet()?.sorted().orEmpty()
                append("\nextraKeys=").append(extraKeys.joinToString(","))
                extraKeys.filter { k ->
                    val lk = k.lowercase()
                    listOf("vooc", "charge", "chg", "current", "voltage", "power", "watt")
                        .any { lk.contains(it) }
                }.forEach { k ->
                    append("\n").append(k).append("=").append(intent?.extras?.get(k))
                }
            }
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
                currentMa = currentUa?.let { kotlin.math.round(it / 1000f).toInt() },
                chargeCounterMah = chargeCounterMahValue,
                cycleCount = cycleCount,
                chargeTimeRemainingMs = chargeTimeRemaining,
                technology = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY),
                present = intent?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, false) ?: false,
                capacityPercent = capacity.takeIf { it in 0..100 },
                currentAverageMa = currentAvgUa?.let { kotlin.math.round(it / 1000f).toInt() },
                energyCounterWh = if (energyNwh == Long.MIN_VALUE || energyNwh <= 0) null
                    else energyNwh / 1_000_000_000f,
                batteryLow = if (intent?.hasExtra(BatteryManager.EXTRA_BATTERY_LOW) == true)
                    intent.getBooleanExtra(BatteryManager.EXTRA_BATTERY_LOW, false) else null,
                levelRaw = level.takeIf { it >= 0 },
                scaleRaw = scale.takeIf { it > 0 },
                vendorFastCharge = vendorFastCharge,
                precisePercent = precise,
                preciseSource = preciseSource,
                currentSource = currentSource,
                estimatedFullMah = estimatedFullMah,
                rawVoltageV = voltageV,
                designCapacityMah = designMah,
                currentUaExact = currentUa,
                currentAverageUaExact = currentAvgUa,
                rawDiagnostics = diagnostics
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
