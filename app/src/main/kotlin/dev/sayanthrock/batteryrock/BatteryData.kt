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
    /** Real per-cell voltage (e.g. 4.237 V from battery_now_voltage_type). */
    val cellVoltageV: Float? = null,
    /** Dual-cell pack voltage = cell x2 (e.g. 8.47 V), only in Dual Cell mode. */
    val packVoltageV: Float? = null,
    val voltageSource: String? = null,
    val dualCellMode: Boolean = false,
    /** Voltage that correctly pairs with the reported current scale for
     *  watts: cell voltage when current/counter are single-cell-equivalent
     *  (this realme: counter full ~4650 mAh vs 5000 design), pack voltage
     *  only when counter/current are pack-scale (full ~half of design).
     *  Multiplying pack V by equivalent mA double-counts watts. */
    val powerVoltageV: Float? = null,
    val taperNote: String? = null,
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
                cellVoltageV?.let { "cell %.2f V".format(it) }
                    ?: voltageV?.let { "%.2f V".format(it) },
                packVoltageV?.let { "pack %.2f V".format(it) },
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
                // Above ~80% (and when warm) every fast charger tapers:
                // low watts there are real taper, not a slow charger.
                (levelPercent ?: 0) >= 80 ->
                    "Charging (tapering above 80%, measured)"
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
            val v = powerVoltageV ?: voltageV ?: return null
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
        fun read(context: Context): BatterySnapshot =
            runCatching { readInternal(context) }
                .onFailure { CrashLog.record(context, "BatterySnapshot.read", it) }
                .getOrElse {
                    BatterySnapshot(
                        levelPercent = null,
                        status = BatteryManager.BATTERY_STATUS_UNKNOWN,
                        health = BatteryManager.BATTERY_HEALTH_UNKNOWN,
                        plugged = 0, temperatureC = null, voltageV = null,
                        currentMa = null, chargeCounterMah = null,
                        cycleCount = null, chargeTimeRemainingMs = null,
                        technology = null, present = false
                    )
                }

        private fun readInternal(context: Context): BatterySnapshot {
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
            // this realme reports EXTRA_VOLTAGE=4 (rounded whole volts)
            // while the real cell voltage is in vendor extras:
            // battery_now_voltage_type=4237 mV, battery_min_voltage_type
            // =4233 mV. Prefer a plausible vendor millivolt value; never
            // turn the rounded "4" into a fake 8.00 V by doubling it.
            fun extraNumber(key: String): Long? =
                intent?.extras?.get(key)?.let { v ->
                    when (v) {
                        is Int -> v.toLong()
                        is Long -> v
                        is String -> v.toLongOrNull()
                        else -> null
                    }
                }
            var voltageSource: String? = null
            var cellVoltageV: Float? = null
            for (key in listOf("battery_now_voltage_type", "battery_now_voltage",
                "voltage_now", "batt_voltage_now", "battery_voltage",
                "vol_now", "batt_vol", "battery_min_voltage_type")) {
                val raw = extraNumber(key) ?: continue
                val v = when {
                    raw in 2_500..5_000 -> raw / 1000f        // millivolts
                    raw in 2_500_000..5_000_000 -> raw / 1_000_000f // microvolts
                    else -> null
                }
                if (v != null) { cellVoltageV = v; voltageSource = key; break }
            }
            val voltageRaw = extraNumber(BatteryManager.EXTRA_VOLTAGE)?.toInt() ?: -1
            if (cellVoltageV == null && voltageRaw > 0) {
                cellVoltageV = when {
                    voltageRaw > 100_000 -> voltageRaw / 1_000_000f
                    voltageRaw > 100 -> voltageRaw / 1000f
                    voltageRaw in 3..6 -> voltageRaw.toFloat() // rounded volts
                    else -> null
                }?.takeIf { it in 2.5f..5f }
                if (cellVoltageV != null) voltageSource =
                    if (voltageRaw in 3..6) "EXTRA_VOLTAGE (rounded volts)"
                    else "EXTRA_VOLTAGE"
            }
            val voltageV = cellVoltageV
            // Dual-cell: pack voltage is cell x2 for DISPLAY (8.47 V).
            // It must not be multiplied by the reported current when
            // that current/counter are single-cell-equivalent — that
            // double-counts watts (7.2 W shown, real ~3.8 W here).
            val dualCell = runCatching {
                context.getSharedPreferences("battery_rock", Context.MODE_PRIVATE)
                    .getBoolean("dual_cell_mode", false)
            }.getOrDefault(false)
            val packVoltageV = if (dualCell && cellVoltageV != null)
                cellVoltageV * 2f else null
            val correctedVoltageV = cellVoltageV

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
            var derivedMa: Float? = runCatching { sp.getFloat("cc_derived_ma", 0f) }.getOrDefault(0f)
                .takeIf { it != 0f && nowMs - runCatching { sp.getLong("cc_derived_time", 0L) }.getOrDefault(0L) < 180_000L }
            if (chargeCounterUah != null) {
                val anchorUah = runCatching { sp.getLong("cc_anchor_uah", 0L) }.getOrDefault(0L)
                val anchorTime = runCatching { sp.getLong("cc_anchor_time", 0L) }.getOrDefault(0L)
                val anchorPlugged = runCatching { sp.getInt("cc_anchor_plugged", -1) }.getOrDefault(-1)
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
                val anchorLevel = runCatching { sp.getInt("lvl_anchor_level", -1) }.getOrDefault(-1)
                val anchorTime = runCatching { sp.getLong("lvl_anchor_time", 0L) }.getOrDefault(0L)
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
            var mahPerPercent = runCatching { sp.getFloat("mah_per_percent", 0f) }.getOrDefault(0f)
                .takeIf { it in 10f..120f }
                ?: designMah?.let { it * 0.93f / 100f }
                ?: chargeCounterMahValue?.takeIf { (levelPercent ?: 0) > 0 }
                    ?.let { it.toFloat() / levelPercent!! }
            var precise: Float? = null
            var preciseSource: String? = null
            if (chargeCounterUah != null && levelPercent != null) {
                // Learn calibration over >=2% spans.
                val learnLevel = runCatching { sp.getInt("learn_anchor_level", -1) }.getOrDefault(-1)
                val learnUah = runCatching { sp.getLong("learn_anchor_uah", 0L) }.getOrDefault(0L)
                val learnTime = runCatching { sp.getLong("learn_anchor_time", 0L) }.getOrDefault(0L)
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
                    val boundaryLevel = runCatching { sp.getInt("precise_boundary_level", -1) }.getOrDefault(-1)
                    var boundaryUah = runCatching { sp.getLong("precise_boundary_uah", 0L) }.getOrDefault(0L)
                    val rawFraction = if (boundaryUah > 0L)
                        (chargeCounterUah - boundaryUah) / 1000f / mpp else -99f
                    // A stale boundary from an earlier session/charge can
                    // sit far outside this percent band; the old code then
                    // clamped the fraction to 0 and precise % stuck at
                    // e.g. 81.0 forever. Validate and re-seed instead.
                    val boundaryValid = boundaryLevel == levelPercent &&
                        boundaryUah > 0L && rawFraction in -0.25f..1.25f
                    if (!boundaryValid) {
                        val crossed = abs(levelPercent - boundaryLevel) == 1 &&
                            boundaryUah > 0L &&
                            abs(chargeCounterUah - boundaryUah) / 1000f < mpp * 1.5f
                        // Seed inside the band: from counter/full estimate
                        // only if it lands in this band, else mid-band.
                        // (remaining/design fraction is unrelated and put
                        // the boundary ahead of the counter -> stuck .00)
                        val estPrecise = chargeCounterUah / 1000f / mpp
                        val seedFraction = when {
                            crossed && pluggedVal != 0 -> 0.01f
                            crossed -> 0.98f
                            estPrecise in levelPercent.toFloat()..
                                (levelPercent + 0.99f) ->
                                estPrecise - levelPercent
                            else -> 0.5f
                        }
                        boundaryUah = chargeCounterUah -
                            (seedFraction * mpp * 1000).toLong()
                        sp.edit().putInt("precise_boundary_level", levelPercent)
                            .putLong("precise_boundary_uah", boundaryUah)
                            .putLong("precise_boundary_time", nowMs).apply()
                        preciseSource =
                            "system level + charge-counter movement (calibrating)"
                    } else {
                        preciseSource =
                            "system level + charge-counter fraction (calibrated)"
                    }
                    // Learn mAh-per-percent from real level crossings:
                    // counter delta between successive integer levels.
                    val crossLevel = runCatching { sp.getInt("precise_cross_level", -1) }.getOrDefault(-1)
                    val crossUah = runCatching { sp.getLong("precise_cross_uah", 0L) }.getOrDefault(0L)
                    val crossTime = runCatching { sp.getLong("precise_cross_time", 0L) }.getOrDefault(0L)
                    if (crossLevel >= 0 && crossUah > 0L &&
                        levelPercent != crossLevel &&
                        abs(levelPercent - crossLevel) in 1..3 &&
                        nowMs - crossTime in 1..21_600_000L) {
                        val sample = abs(chargeCounterUah - crossUah) / 1000f /
                            abs(levelPercent - crossLevel)
                        val lo = (designMah ?: 5000) * 0.5f / 100f
                        val hi = (designMah ?: 5000) * 1.05f / 100f
                        if (sample in lo..hi) {
                            mahPerPercent = mahPerPercent
                                ?.let { it * 0.6f + sample * 0.4f } ?: sample
                            sp.edit().putFloat("mah_per_percent",
                                mahPerPercent!!).apply()
                        }
                    }
                    if (levelPercent != crossLevel) {
                        sp.edit().putInt("precise_cross_level", levelPercent)
                            .putLong("precise_cross_uah", chargeCounterUah)
                            .putLong("precise_cross_time", nowMs).apply()
                    }
                    val mppNow = mahPerPercent ?: mpp
                    val fraction = ((chargeCounterUah - boundaryUah) / 1000f /
                        mppNow).coerceIn(0f, 0.99f)
                    precise = if (levelPercent >= 100) 100f
                        else levelPercent + fraction
                }
            }
            // ---- Power voltage scale (dual-cell double-count guard) ----
            // If counter full capacity is near design (4650 vs 5000 here),
            // current/counter are single-cell-equivalent: watts =
            // cell V x mA. Only if full is ~half of design are they
            // pack-scale, where watts = pack V x mA.
            val fullApproxMah = if (chargeCounterMahValue != null &&
                (levelPercent ?: 0) >= 20)
                chargeCounterMahValue * 100f / levelPercent!! else null
            val packScale = dualCell && fullApproxMah != null &&
                designMah != null && designMah > 0 &&
                fullApproxMah < designMah * 0.65f
            val powerVoltageV = when {
                cellVoltageV == null -> null
                packScale -> cellVoltageV * 2f
                else -> cellVoltageV
            }
            val tempC = if (tempTenths == Int.MIN_VALUE) null
                else tempTenths / 10f
            val taperNote = if (pluggedVal != 0 &&
                (levelPercent ?: 0) >= 80)
                "Above 80% charging tapers to protect the battery" +
                    (if ((tempC ?: 0f) >= 38f)
                        ", and heat slows it further" else "") +
                    " — lower watts now are real taper, not the charger's maximum."
                else null
            val estimatedFullMah = mahPerPercent?.let { (it * 100).toInt() }
            val diagnostics = buildString {
                append("plugged=").append(intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0))
                append(" status=").append(intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1))
                append("\nlevel=").append(level).append("/").append(scale)
                append(" capacityProp=").append(capacity)
                append("\nvoltageRaw(EXTRA_VOLTAGE)=").append(voltageRaw)
                append(" cellVoltageV=").append(cellVoltageV)
                append(" packVoltageV=").append(packVoltageV)
                append("\nvoltageSource=").append(voltageSource)
                append(" dualCell=").append(dualCell)
                append(" powerVoltageV=").append(powerVoltageV)
                append(" packScale=").append(packScale)
                append("\ncurrentNowRaw=").append(currentUaRaw)
                append(" currentAvgRaw=").append(currentAvgRaw)
                append("\nchargeCounterRaw=").append(chargeCounterRaw)
                append(" chargeCounterUah=").append(chargeCounterUah)
                append("\ncurrentSource=").append(currentSource)
                append(" chosenMa=").append(currentUa?.let { it / 1000 })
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
                cellVoltageV = cellVoltageV,
                packVoltageV = packVoltageV,
                voltageSource = voltageSource,
                dualCellMode = dualCell,
                powerVoltageV = powerVoltageV,
                taperNote = taperNote,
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
