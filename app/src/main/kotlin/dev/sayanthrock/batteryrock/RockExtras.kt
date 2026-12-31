package dev.sayanthrock.batteryrock

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Own-design extras inspired by common battery-app behaviour.
 *  All free, no Pro/ads. Real data only; estimates labelled. */

internal fun tr(prefs: Prefs, en: String, ml: String): String =
    if (prefs.appLanguage == "Malayalam") ml else en

internal fun formatTemp(prefs: Prefs, c: Float?): String = when {
    c == null -> "Unknown"
    prefs.tempUnit == "Fahrenheit" -> "%.1f °F".format(c * 9f / 5f + 32f)
    else -> "%.1f °C".format(c)
}

internal fun estimatedFullMahX(snapshot: BatterySnapshot): Int? {
    // Calibrated full capacity learned from counter movement across
    // level changes; fallback remaining/precise-level (not integer
    // level, which biases health by up to a whole percent).
    snapshot.estimatedFullMah?.takeIf { it > 0 }?.let { return it }
    val counter = snapshot.chargeCounterMah ?: return null
    val level = snapshot.precisePercent ?: snapshot.levelPercent?.toFloat()
        ?: return null
    if (level <= 0f) return null
    return (counter * 100f / level).roundToInt()
}

@Composable
internal fun XCard(content: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
internal fun XToggle(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            if (desc.isNotEmpty()) Text(desc, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
internal fun XChoice(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { opt ->
                val sel = opt == selected
                Box(Modifier.clip(RoundedCornerShape(50))
                    .background(if (sel) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface)
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(opt, maxLines = 1,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
internal fun XSlider(title: String, value: Int, range: IntRange, suffix: String,
                     onDone: (Int) -> Unit) {
    var v by remember(value) { mutableIntStateOf(value) }
    Column {
        Text("$title: $v$suffix", fontWeight = FontWeight.Medium)
        Slider(value = v.toFloat(), onValueChange = { v = it.roundToInt() },
            onValueChangeFinished = { onDone(v) },
            valueRange = range.first.toFloat()..range.last.toFloat())
    }
}

/* ---------------- Details / Health / Charge status ---------------- */

@Composable
internal fun DetailsExtrasCard(prefs: Prefs, snapshot: BatterySnapshot) {
    val context = LocalContext.current
    val design = remember { DeviceChecks.designCapacityMah(context) }
    val estFull = estimatedFullMahX(snapshot)
    val healthPct = if (design != null && estFull != null && design > 0)
        (estFull * 100f / design).roundToInt().coerceIn(0, 120) else null
    var showHealth by remember { mutableStateOf(false) }
    var showCharge by remember { mutableStateOf(false) }
    var showCare by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniCard(tr(prefs, "Health (estimated)", "Health (ഏകദേശം)"),
                healthPct?.let { "$it%" } ?: snapshot.healthLabel,
                Modifier.weight(1f)) { showHealth = true }
            MiniCard(tr(prefs, "Plugged", "Plugged"), snapshot.powerSourceLabel,
                Modifier.weight(1f)) { showCharge = true }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniCard(tr(prefs, "Max capacity (estimated)", "Max capacity (ഏകദേശം)"),
                estFull?.let { "≈ $it mAh" } ?: "Unknown",
                Modifier.weight(1f)) { showHealth = true }
            MiniCard(tr(prefs, "Charge status", "Charge status"), snapshot.statusLabel,
                Modifier.weight(1f)) { showCharge = true }
        }
        XCard {
            Row(Modifier.fillMaxWidth().clickable { showCare = !showCare },
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr(prefs, "Battery Care guide", "Battery Care guide"),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(tr(prefs, "What really wears a battery down, and what does not.",
                        "Battery-യെ ശരിക്കും ക്ഷയിപ്പിക്കുന്നതും അല്ലാത്തതും."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (showCare) "▲" else "›", style = MaterialTheme.typography.titleLarge)
            }
            if (showCare) {
                Text("• Heat is the biggest wear factor: avoid charging while gaming or in a hot car.\n" +
                    "• For daily use, stopping around 80% and not letting it sit at 0% is gentler.\n" +
                    "• Fast charging itself is designed for the phone; the heat it creates is what matters.\n" +
                    "• Occasional full charges help the percentage gauge stay accurate.\n" +
                    "• Use a good cable/charger; very slow charging under 5 W usually means a weak charger or cable.\n" +
                    "• Battery health below 100% is normal ageing, not a fault by itself.",
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        XCard {
            Text(tr(prefs, "Device profile", "Device profile"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(Build.MODEL, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Manufacturer", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Build.MANUFACTURER, fontWeight = FontWeight.Medium)
                }
                Column(Modifier.weight(1f)) {
                    Text("Board", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(Build.BOARD, fontWeight = FontWeight.Medium)
                }
            }
            Text("${DeviceChecks.brandFamily()} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showHealth) {
        val samples = prefs.samples()
        val healthHistory = remember(samples) {
            (6 downTo 0).map { offset ->
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    add(Calendar.DAY_OF_YEAR, -offset)
                }
                val start = cal.timeInMillis
                val caps = samples.filter { it.timeMs in start until start + 86_400_000L }
                    .mapNotNull { s -> s.chargeCounterMah?.takeIf { s.levelPercent > 0 }
                        ?.let { it * 100f / s.levelPercent } }
                SimpleDateFormat("EEE", Locale.getDefault()).format(Date(start)) to
                    caps.maxOrNull()
            }
        }
        AlertDialog(onDismissRequest = { showHealth = false },
            title = { Text(tr(prefs, "Health", "Health")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(healthPct?.let { "$it % (estimated)" } ?: "Unknown",
                        style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(when {
                        healthPct == null -> "Design capacity is not provided by this phone, so no health % is invented."
                        healthPct >= 90 -> "Excellent range (estimate)."
                        healthPct >= 80 -> "Good range (estimate)."
                        else -> "Worn range (estimate). Consider a service check if backup is poor."
                    })
                    Text("Estimated capacity: ${estFull?.let { "≈ $it mAh" } ?: "Unknown"}")
                    Text("Design capacity: ${design?.let { "$it mAh" } ?: "Unknown (phone does not provide it)"}")
                    Text("Charge cycles: ${snapshot.cycleCount?.toString() ?: "Unknown"}")
                    Text("Measured at: ${snapshot.levelPercent?.let { "$it%" } ?: "Unknown"}")
                    Text("Reported status: ${snapshot.healthLabel}")
                    Text("A full charge gives the most accurate estimate; below full it is estimated from the current level.",
                        style = MaterialTheme.typography.bodySmall)
                    Text(tr(prefs, "Health over time (estimated capacity, 7 days)",
                        "Health over time (7 ദിവസം)"), fontWeight = FontWeight.SemiBold)
                    val maxCap = healthHistory.mapNotNull { it.second }.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                    healthHistory.forEach { (day, cap) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(day, Modifier.size(width = 44.dp, height = 20.dp))
                            LinearProgressIndicator(
                                progress = { ((cap ?: 0f) / maxCap).coerceIn(0f, 1f) },
                                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)))
                            Text(cap?.let { " ≈ ${it.roundToInt()} mAh" } ?: " Unknown",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("Health is how much capacity remains versus when new. It falls slowly with age, cycles and heat. A clear trend needs a couple of weeks of samples.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showHealth = false }) { Text("Close") } })
    }
    if (showCharge) {
        AlertDialog(onDismissRequest = { showCharge = false },
            title = { Text(tr(prefs, "Charge status", "Charge status")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(snapshot.statusLabel, style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                    Text(snapshot.chargerLabel)
                    Text("Charging power: ${snapshot.wattage?.let { "%.2f W".format(it) } ?: "Unknown"}")
                    Text("Battery level: ${snapshot.levelPercent?.let { "$it%" } ?: "Unknown"}")
                    Text("Voltage: ${snapshot.voltageV?.let { "${(it * 1000).roundToInt()} mV (%.2f V)".format(it) } ?: "Unknown"}")
                    Text("Current: ${snapshot.currentMa?.let { "${abs(it)} mA" } ?: "Unknown"}")
                    Text("Temperature: ${formatTemp(prefs, snapshot.temperatureC)}")
                    if (prefs.dualCellMode) Text("Dual Cell mode is ON: cell voltage is shown with pack voltage (cell x2). Watts use the scale matching the charge counter, so they are not double-counted.",
                        style = MaterialTheme.typography.bodySmall)
                    Text("Fast charging appears when the charger delivers high current, usually early in the cycle; power tapers as the battery fills. Power = voltage × current.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showCharge = false }) { Text("Close") } })
    }
}

@Composable
private fun MiniCard(title: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier.clickable { onClick() }, shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(value, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("›", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

/* ---------------- Usage summary ---------------- */

private data class DayUsage(val label: String, val foregroundMs: Long)

private fun dailyForeground(context: Context, days: Int): List<DayUsage> {
    val manager = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
    val end = System.currentTimeMillis()
    val startCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(days - 1))
    }
    val stats = runCatching {
        manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startCal.timeInMillis, end)
    }.getOrNull() ?: return emptyList()
    val byDay = mutableMapOf<Long, Long>()
    stats.forEach { stat ->
        if (stat.totalTimeInForeground <= 0) return@forEach
        val day = Calendar.getInstance().apply {
            timeInMillis = stat.firstTimeStamp
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        byDay[day] = (byDay[day] ?: 0L) + stat.totalTimeInForeground
    }
    return (days - 1 downTo 0).map { offset ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -offset)
        }
        DayUsage(SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time),
            byDay[cal.timeInMillis] ?: 0L)
    }
}

private fun screenOnMsForDay(context: Context, daysAgo: Int): Long? {
    val manager = context.getSystemService(UsageStatsManager::class.java) ?: return null
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -daysAgo)
    }
    val start = cal.timeInMillis
    val end = minOf(start + 86_400_000L, System.currentTimeMillis())
    return runCatching {
        val events = manager.queryEvents(start, end)
        val event = UsageEvents.Event()
        var onSince: Long? = null; var total = 0L; var saw = false
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.SCREEN_INTERACTIVE -> { saw = true; if (onSince == null) onSince = event.timeStamp }
                UsageEvents.Event.SCREEN_NON_INTERACTIVE -> { saw = true; onSince?.let { total += event.timeStamp - it }; onSince = null }
            }
        }
        onSince?.let { total += end - it }
        if (saw) total else null
    }.getOrNull()
}

internal fun fmtDur(ms: Long): String {
    val mins = ms / 60_000
    return if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
}

@Composable
internal fun UsageSummaryCard(prefs: Prefs, appsCount: Int, mostUsed: String?) {
    val context = LocalContext.current
    var days by remember { mutableStateOf<List<DayUsage>>(emptyList()) }
    var screenToday by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            days = dailyForeground(context, 7)
            screenToday = screenOnMsForDay(context, 0)
        }
    }
    val todayFg = days.lastOrNull()?.foregroundMs ?: 0L
    val yesterday = days.getOrNull(days.size - 2)?.foregroundMs
    val avg = if (days.isNotEmpty()) days.sumOf { it.foregroundMs } / days.size else 0L
    val maxDay = days.maxOfOrNull { it.foregroundMs }?.coerceAtLeast(1L) ?: 1L
    XCard {
        Row {
            Text(tr(prefs, "TODAY", "ഇന്ന്"), Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$appsCount ${tr(prefs, "APPS", "APPS")}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Text(fmtDur(screenToday ?: todayFg),
                style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(12.dp))
            Text(if (screenToday != null) tr(prefs, "TOTAL\nSCREEN TIME", "TOTAL\nSCREEN TIME")
                else tr(prefs, "TOTAL APP\nFOREGROUND TIME", "TOTAL APP\nFOREGROUND TIME"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row {
            Column(Modifier.weight(1f)) {
                Text("MOST USED", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(mostUsed ?: "Unknown", fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Column(Modifier.weight(1f)) {
                Text("YESTERDAY", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(yesterday?.let { fmtDur(it) } ?: "Unknown", fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Text("DAILY AVG (7D)", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(fmtDur(avg), fontWeight = FontWeight.Bold)
            }
        }
        Text(tr(prefs, "Screen time — last 7 days (app foreground time)",
            "Screen time — കഴിഞ്ഞ 7 ദിവസം"), fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth().height(120.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom) {
            days.forEachIndexed { i, day ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(fmtDur(day.foregroundMs), style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.size(width = 26.dp,
                        height = (14 + 74 * day.foregroundMs.toFloat() / maxDay).dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (i == days.lastIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)))
                    Text(day.label, style = MaterialTheme.typography.labelSmall,
                        color = if (i == days.lastIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("Real Android Usage Stats. Yesterday/average use app foreground time; today uses screen-interactive time when Android provides it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/* ---------------- History extras ---------------- */

@Composable
internal fun HistoryExtrasCard(prefs: Prefs, snapshot: BatterySnapshot) {
    val samples = remember(snapshot.levelPercent) { prefs.samples() }
    var range by remember { mutableStateOf("7D") }
    val dayCount = if (range == "7D") 7 else 30
    val daily = remember(samples, dayCount) {
        (dayCount - 1 downTo 0).map { offset ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -offset)
            }
            val start = cal.timeInMillis
            val day = samples.filter { it.timeMs in start until start + 86_400_000L }
            var charged = 0
            for (i in 1 until day.size) {
                val diff = day[i].levelPercent - day[i - 1].levelPercent
                if (diff > 0 && day[i].charging) charged += diff
            }
            SimpleDateFormat(if (dayCount == 7) "EEE" else "d", Locale.getDefault())
                .format(Date(start)) to charged
        }
    }
    val weekSessions = remember(samples) {
        val cutoff = System.currentTimeMillis() - 7 * 86_400_000L
        var count = 0; var inSession = false
        samples.filter { it.timeMs >= cutoff }.forEach { s ->
            if (s.charging && !inSession) { count++; inSession = true }
            if (!s.charging) inSession = false
        }
        count
    }
    val currentSession = remember(samples, snapshot.isCharging) {
        if (!snapshot.isCharging) null else {
            val tail = mutableListOf<BatterySample>()
            for (s in samples.asReversed()) {
                if (s.charging) tail.add(s) else break
            }
            tail.asReversed().takeIf { it.isNotEmpty() }
        }
    }
    val maxCharged = daily.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    XCard {
        Row {
            Text(tr(prefs, "THIS WEEK", "ഈ ആഴ്ച"), Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$weekSessions ${tr(prefs, "SESSIONS", "SESSIONS")}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(if (weekSessions == 0) tr(prefs, "No charging recorded this week",
                "ഈ ആഴ്ച charging രേഖപ്പെടുത്തിയിട്ടില്ല")
            else "$weekSessions charging session(s) recorded this week",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Plug in with monitoring on to record sessions. Past sessions are listed below.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr(prefs, "Daily charging", "Daily charging"),
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Battery percent charged per day (recorded)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            listOf("7D", "1M").forEach { r ->
                val sel = range == r
                Box(Modifier.clip(RoundedCornerShape(50))
                    .background(if (sel) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface)
                    .clickable { range = r }
                    .padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Text(r, color = if (sel) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.size(8.dp))
            }
        }
        Row(Modifier.fillMaxWidth().height(110.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom) {
            daily.forEachIndexed { i, (label, charged) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (dayCount == 7) Text("$charged%", style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.size(width = if (dayCount == 7) 26.dp else 8.dp,
                        height = (8 + 66 * charged.toFloat() / maxCharged).dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (i == daily.lastIndex) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)))
                    if (dayCount == 7 || i % 5 == 0)
                        Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (snapshot.isCharging) {
            val first = currentSession?.firstOrNull()
            val since = first?.timeMs
            val durationMs = since?.let { System.currentTimeMillis() - it }
            val gained = if (first != null && snapshot.levelPercent != null)
                snapshot.levelPercent - first.levelPercent else null
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row {
                    Text(tr(prefs, "CHARGING NOW", "CHARGING NOW"), Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(since?.let { "SINCE " + SimpleDateFormat(
                        if (prefs.use24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
                        .format(Date(it)) } ?: "Start unknown",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(durationMs?.let { "~${fmtDur(it)}" } ?: "Unknown",
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                Text("Measured from recorded samples since plug-in was first seen; if monitoring was off, the start can be later than real plug-in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row {
                    Column(Modifier.weight(1f)) {
                        Text(gained?.let { "$it%" } ?: "Unknown", fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary)
                        Text("CHARGED", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("${first?.levelPercent?.toString() ?: "?"}% → ${snapshot.levelPercent?.toString() ?: "?"}%",
                            fontWeight = FontWeight.Bold)
                        Text("Battery level", style = MaterialTheme.typography.labelSmall)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(snapshot.wattage?.let { "%.1f W".format(it) } ?: "Unknown",
                            fontWeight = FontWeight.Bold)
                        Text("Wattage", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}


/** Charging Profile: real measured watts by battery level band and
 *  charging speed from recorded samples. Empty/Unknown until the
 *  phone has recorded charging samples — nothing is invented. */
@Composable
internal fun ChargingProfileCard(prefs: Prefs, snapshot: BatterySnapshot) {
    val samples = remember(snapshot.levelPercent, snapshot.isCharging) { prefs.samples() }
    val charging = remember(samples) { samples.filter { it.charging } }
    // Watts by 10% level band (average of real measured sample watts).
    val bands = remember(charging) {
        (0 until 10).map { band ->
            val inBand = charging.filter {
                it.levelPercent in (band * 10)..(band * 10 + 9) && it.wattage != null
            }
            val avgW = inBand.mapNotNull { it.wattage }.takeIf { it.isNotEmpty() }?.average()
            val avgMa = inBand.mapNotNull { it.currentMa }
                .takeIf { it.isNotEmpty() }?.map { kotlin.math.abs(it) }?.average()
            Triple(band, avgW, avgMa) to inBand.size
        }
    }
    // Sessions: consecutive charging runs.
    val sessions = remember(samples) {
        val result = mutableListOf<List<BatterySample>>()
        var current = mutableListOf<BatterySample>()
        samples.forEach { sample ->
            if (sample.charging) current.add(sample)
            else if (current.isNotEmpty()) { result.add(current); current = mutableListOf() }
        }
        if (current.isNotEmpty()) result.add(current)
        result
    }
    val speedStats = remember(sessions) {
        val rates = sessions.mapNotNull { session ->
            if (session.size < 2) return@mapNotNull null
            val gained = session.last().levelPercent - session.first().levelPercent
            val hours = (session.last().timeMs - session.first().timeMs) / 3_600_000f
            if (gained > 0 && hours > 0.02f) gained / hours else null
        }
        rates.takeIf { it.isNotEmpty() }?.average()
    }
    val avgWatts = remember(charging) {
        charging.mapNotNull { it.wattage }.takeIf { it.isNotEmpty() }?.average()
    }
    val avgMa = remember(charging) {
        charging.mapNotNull { it.currentMa }.takeIf { it.isNotEmpty() }
            ?.map { kotlin.math.abs(it) }?.average()
    }
    val maxWatts = remember(charging) { charging.mapNotNull { it.wattage }.maxOrNull() }
    XCard {
        Text("Charging Profile", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold)
        Text(
            "Charging power by level and speed, from real samples recorded " +
                "on this phone while charging. Fast chargers taper near full, " +
                "so watts usually fall in the higher bands.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (charging.isEmpty()) {
            Text(
                "No charging samples yet. Turn on monitoring, plug in your " +
                    "charger, and use the phone normally — this profile fills " +
                    "in from real measurements. Until then: Unknown.",
                style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                "Speed: ${speedStats?.let { "%.1f %%/hour".format(it) } ?: "Unknown yet"}" +
                    " · Time per 10%: ${speedStats?.let { "%.0f min".format(600f / it) } ?: "Unknown"}" +
                    "\nAverage power: ${avgWatts?.let { "%.1f W".format(it) } ?: "Unknown"}" +
                    " · Peak measured: ${maxWatts?.let { "%.1f W".format(it) } ?: "Unknown"}" +
                    " · Average current: ${avgMa?.let { "%.0f mA".format(it) } ?: "Unknown"}" +
                    "\nSessions recorded: ${sessions.size} · Charging samples: ${charging.size}" +
                    "\nNow: ${snapshot.chargerLabel}",
                style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            Text("Charging power by level",
                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            val maxBandW = bands.mapNotNull { it.first.second }.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
            bands.forEach { (bandData, count) ->
                val (band, avgW, bandMa) = bandData
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${band * 10}–${band * 10 + 9}%",
                        Modifier.size(width = 64.dp, height = 20.dp),
                        style = MaterialTheme.typography.bodySmall)
                    Box(Modifier.weight(1f).height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.surface)) {
                        if (avgW != null) {
                            Box(Modifier.fillMaxWidth(
                                (avgW / maxBandW).toFloat().coerceIn(0.03f, 1f))
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.primary))
                        }
                    }
                    Text(
                        if (avgW != null)
                            " %.1f W".format(avgW) +
                                (bandMa?.let { " · %.0f mA".format(it) } ?: "") +
                                " ($count)"
                        else " Unknown",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                "Bands with no recorded charging samples stay Unknown. " +
                    "Watts are measured voltage × current at sample time.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/* ---------------- Settings extras ---------------- */

@Composable
internal fun GeneralExtrasCard(prefs: Prefs) {
    val context = LocalContext.current
    var lang by remember { mutableStateOf(prefs.appLanguage) }
    var unit by remember { mutableStateOf(prefs.tempUnit) }
    var dual by remember { mutableStateOf(prefs.dualCellMode) }
    XCard {
        Text(tr(prefs, "App language", "App language"), fontWeight = FontWeight.SemiBold)
        val languages = listOf("English", "Malayalam", "Hindi", "Tamil", "Telugu",
            "Kannada", "Bengali", "Marathi", "Gujarati", "Punjabi", "Urdu", "Arabic",
            "Spanish", "French", "German", "Portuguese", "Russian", "Japanese",
            "Korean", "Chinese")
        languages.chunked(3).forEach { rowLangs ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowLangs.forEach { name ->
                    val sel = lang == name
                    Box(Modifier.clip(RoundedCornerShape(50))
                        .background(if (sel) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface)
                        .clickable {
                            lang = name; prefs.appLanguage = name
                            // Apply per-app locale where Android supports it.
                            if (Build.VERSION.SDK_INT >= 33) {
                                runCatching {
                                    val lm = context.getSystemService(
                                        android.app.LocaleManager::class.java)
                                    val tag = when (name) {
                                        "Malayalam" -> "ml"; "Hindi" -> "hi"; "Tamil" -> "ta"
                                        "Telugu" -> "te"; "Kannada" -> "kn"; "Bengali" -> "bn"
                                        "Marathi" -> "mr"; "Gujarati" -> "gu"; "Punjabi" -> "pa"
                                        "Urdu" -> "ur"; "Arabic" -> "ar"; "Spanish" -> "es"
                                        "French" -> "fr"; "German" -> "de"; "Portuguese" -> "pt"
                                        "Russian" -> "ru"; "Japanese" -> "ja"; "Korean" -> "ko"
                                        "Chinese" -> "zh"; else -> "en"
                                    }
                                    lm?.applicationLocales =
                                        android.os.LocaleList.forLanguageTags(tag)
                                }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(name, maxLines = 1,
                            color = if (sel) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Text("Malayalam applies to the new Battery-Rock sections now; other languages set the app locale (Android 13+) and apply where translations exist. System screens follow Android.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        XChoice(tr(prefs, "Temperature unit", "Temperature unit"),
            listOf("Celsius", "Fahrenheit"), unit) { unit = it; prefs.tempUnit = it }
        XToggle(tr(prefs, "Dual Cell Battery Mode", "Dual Cell Battery Mode"),
            "Dual-cell phones (many OnePlus, iQOO and realme models) report per-cell voltage. Turn this on to also see pack voltage (cell x2). Watts are calculated on the same scale as the charge counter, so turning this on does not fake-double the watts.",
            dual) { dual = it; prefs.dualCellMode = it; MonitorService.sync(context) }
    }
}

@Composable
internal fun AlertsExtrasCard(prefs: Prefs) {
    val context = LocalContext.current
    var chargeOn by remember { mutableStateOf(prefs.chargeAlertEnabled) }
    var lowOn by remember { mutableStateOf(prefs.lowAlertEnabled) }
    var tempOn by remember { mutableStateOf(prefs.tempAlertEnabled) }
    var alarmOn by remember { mutableStateOf(prefs.alarmSoundEnabled) }
    var toneName by remember { mutableStateOf(prefs.alarmToneName) }
    var format by remember { mutableStateOf(prefs.notifFormat) }
    var showLock by remember { mutableStateOf(prefs.showOnLockScreen) }
    var confirmClear by remember { mutableStateOf(false) }
    val toneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            prefs.alarmToneUri = uri.toString()
            toneName = uri.lastPathSegment ?: "Own audio"
            prefs.alarmToneName = toneName
        }
    }
    XCard {
        XToggle(tr(prefs, "Charging limit alert", "Charging limit alert"),
            if (chargeOn) "Alert at ${prefs.chargeAlertPercent}%" else "No alert set.",
            chargeOn) { chargeOn = it; prefs.chargeAlertEnabled = it; MonitorService.sync(context) }
        XSlider("Charging limit", prefs.chargeAlertPercent, 50..100, "%") {
            prefs.chargeAlertPercent = it }
        XToggle(tr(prefs, "Low battery alert", "Low battery alert"),
            if (lowOn) "Alert at ${prefs.lowAlertPercent}%" else "No alert set.",
            lowOn) { lowOn = it; prefs.lowAlertEnabled = it; MonitorService.sync(context) }
        XSlider("Low battery", prefs.lowAlertPercent, 5..50, "%") { prefs.lowAlertPercent = it }
        XToggle(tr(prefs, "Battery temperature limit", "Battery temperature limit"),
            if (tempOn) "Alert at ${formatTemp(prefs, prefs.tempAlertC.toFloat())}" else "No alert set.",
            tempOn) { tempOn = it; prefs.tempAlertEnabled = it; MonitorService.sync(context) }
        XSlider("Temperature limit (°C)", prefs.tempAlertC, 35..50, "°C") { prefs.tempAlertC = it }
        XToggle(tr(prefs, "Alarm sound", "Alarm sound"),
            if (alarmOn) "Limits play a sound plus notification."
            else "Off. Battery limits still show a notification.",
            alarmOn) { alarmOn = it; prefs.alarmSoundEnabled = it }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Alarm tone", fontWeight = FontWeight.SemiBold)
                Text(toneName ?: "Default Battery-Rock tone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { toneLauncher.launch(arrayOf("audio/*")) }) { Text("Choose") }
            if (toneName != null) TextButton(onClick = {
                prefs.alarmToneUri = null; prefs.alarmToneName = null; toneName = null
            }) { Text("Default") }
        }
        OutlinedButton(onClick = { ChargeSound.playAlert(context, full = true) },
            modifier = Modifier.fillMaxWidth()) { Text("Preview alarm") }
        XChoice(tr(prefs, "Notification format", "Notification format"),
            listOf("Compact", "Detailed", "Percent"), format) {
            format = it; prefs.notifFormat = it; MonitorService.sync(context) }
        XToggle(tr(prefs, "Show on lock screen", "Show on lock screen"),
            "Battery notification is shown on the lock screen. Android must also allow notifications there.",
            showLock) { showLock = it; prefs.showOnLockScreen = it; MonitorService.sync(context) }
        OutlinedButton(onClick = {
            DeviceChecks.openSettings(context, Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        }, modifier = Modifier.fillMaxWidth()) { Text("Hide/Show notifications (app settings)") }
        OutlinedButton(onClick = {
            DeviceChecks.openSettings(context, Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        }, modifier = Modifier.fillMaxWidth()) {
            Text("Additional permission (open app permissions)") }
        Text("Battery-Rock may need notification, usage, overlay or autostart permission on some phones. See Permissions check above; every button there opens the real Android screen.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = {
            runCatching {
                context.startActivity(Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + context.packageName)))
            }.onFailure {
                DeviceChecks.openSettings(context,
                    Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }
        }, modifier = Modifier.fillMaxWidth()) {
            Text(if (DeviceChecks.isIgnoringBatteryOptimizations(context))
                "Battery optimisation already off ✓" else "Disable battery optimisation") }
        OutlinedButton(onClick = { confirmClear = true },
            modifier = Modifier.fillMaxWidth()) { Text("Clear charge history") }
        Text("Permanently deletes all recorded samples and charge sessions on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (confirmClear) {
        AlertDialog(onDismissRequest = { confirmClear = false },
            title = { Text("Clear charge history?") },
            text = { Text("All recorded samples and sessions will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = { prefs.clearSamples(); confirmClear = false }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            })
    }
}

@Composable
internal fun DesignExtrasCard(prefs: Prefs) {
    val context = LocalContext.current
    var aod by remember { mutableStateOf(prefs.aodActivation) }
    var clock by remember { mutableStateOf(prefs.clockStyle) }
    var speedo by remember { mutableStateOf(prefs.speedoStyle) }
    var color by remember { mutableStateOf(prefs.speedoColor) }
    var details by remember { mutableStateOf(prefs.detailsStyle) }
    var watts by remember { mutableStateOf(prefs.showWatts) }
    var percentPrimary by remember { mutableStateOf(prefs.percentPrimary) }
    var moreInfo by remember { mutableStateOf(prefs.moreInfoButton) }
    var media by remember { mutableStateOf(prefs.mediaControls) }
    var aodNotif by remember { mutableStateOf(prefs.aodNotifications) }
    var torch by remember { mutableStateOf(prefs.torchHold) }
    var camera by remember { mutableStateOf(prefs.cameraHold) }
    var powerSave by remember { mutableStateOf(prefs.powerSavingScreen) }
    var dim by remember { mutableStateOf(prefs.dimAfter) }
    var hide by remember { mutableStateOf(prefs.hideAfter) }
    var schedule by remember { mutableStateOf(prefs.hideSchedule) }
    var doubleTap by remember { mutableStateOf(prefs.doubleTapExit) }
    var oled by remember { mutableStateOf(prefs.oledShift) }
    var dateFmt by remember { mutableStateOf(prefs.dateFormatStyle) }
    var h24 by remember { mutableStateOf(prefs.use24Hour) }
    XCard {
        Text(tr(prefs, "Charging screen design (all free)", "Charging screen design (എല്ലാം free)"),
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        XChoice("Always-on charging screen activation",
            listOf("When charging", "AC only", "Off"), aod) {
            aod = it; prefs.aodActivation = it
            if (it != "Off") prefs.lockScreenAnimEnabled = true }
        XChoice("Clock style", listOf("Off", "Digital", "Bold"), clock) {
            clock = it; prefs.clockStyle = it }
        XChoice("Charging animation style",
            listOf("Ring", "Arc", "Dots", "Bar", "Wave", "Orbit", "Pulse", "Segments"), speedo) {
            speedo = it; prefs.speedoStyle = it; prefs.lockStyle = "Ring" }
        XChoice("Speedometer colour", listOf("Green", "Pink", "Purple", "Blue"), color) {
            color = it; prefs.speedoColor = it }
        XSlider("Speedometer brightness", prefs.speedoBrightness, 30..100, "%") {
            prefs.speedoBrightness = it }
        XChoice("Battery details style", listOf("Chips", "List", "None"), details) {
            details = it; prefs.detailsStyle = it }
        XToggle("Show watts instead of mA", "Main reading shows charging wattage.", watts) {
            watts = it; prefs.showWatts = it }
        XToggle("Percentage as primary", "Percentage is featured prominently; off makes watts primary.",
            percentPrimary) { percentPrimary = it; prefs.percentPrimary = it }
        XToggle("Show more-info button", "Quickly view all battery information on the charging screen.",
            moreInfo) { moreInfo = it; prefs.moreInfoButton = it }
        XToggle("Show media player controls",
            "Needs notification access. Android only lets apps with that access read/control media sessions; Battery-Rock shows the real controls only when access is granted.",
            media) { media = it; prefs.mediaControls = it }
        if (media) OutlinedButton(onClick = {
            DeviceChecks.openSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }, modifier = Modifier.fillMaxWidth()) { Text("Allow notification access for media") }
        XToggle("Show notifications on charging screen",
            "Needs notification access; without it Android blocks other apps' notifications, so nothing fake is shown.",
            aodNotif) { aodNotif = it; prefs.aodNotifications = it }
        if (aodNotif) OutlinedButton(onClick = {
            DeviceChecks.openSettings(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }, modifier = Modifier.fillMaxWidth()) { Text("Allow notification access") }
        XToggle("Torch (tap & hold)", "Hold the torch button on the charging screen.", torch) {
            torch = it; prefs.torchHold = it }
        XToggle("Camera (tap & hold)", "Hold the camera button on the charging screen.", camera) {
            camera = it; prefs.cameraHold = it }
        XToggle("Power saving mode",
            "The animation rests after 30 seconds without a touch. Tap the screen to wake it.",
            powerSave) { powerSave = it; prefs.powerSavingScreen = it }
        XChoice("Dim full screen after", listOf("Never", "30s", "1m", "5m"), dim) {
            dim = it; prefs.dimAfter = it }
        XChoice("Hide full screen after", listOf("Never", "1m", "5m", "15m"), hide) {
            hide = it; prefs.hideAfter = it }
        XToggle("Hide on a schedule",
            "Keep the charging screen away during set hours, for example overnight.",
            schedule) { schedule = it; prefs.hideSchedule = it }
        if (schedule) {
            XSlider("Hide from (hour)", prefs.hideFromHour, 0..23, ":00") { prefs.hideFromHour = it }
            XSlider("Hide until (hour)", prefs.hideUntilHour, 0..23, ":00") { prefs.hideUntilHour = it }
        }
        XToggle("Double tap to exit", "Double tap in full-screen mode to exit.", doubleTap) {
            doubleTap = it; prefs.doubleTapExit = it }
        XToggle("OLED burn-in protection",
            "Periodically shifts screen contents to reduce burn-in risk on OLED displays.",
            oled) { oled = it; prefs.oledShift = it }
        XChoice("Date format", listOf("EEE, d MMM", "d MMMM yyyy", "yyyy-MM-dd"), dateFmt) {
            dateFmt = it; prefs.dateFormatStyle = it }
        XToggle("Use 24-hour time", "Applies to the clock, history and timestamps.", h24) {
            h24 = it; prefs.use24Hour = it }
        Button(onClick = { ChargingScreen.show(context, force = true) },
            modifier = Modifier.fillMaxWidth()) { Text("Preview charging screen") }
        Text("Honest limit: Android does not let any app replace the real lock screen or true always-on display. Battery-Rock shows this screen over the lock screen while charging.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


/** Raw charger diagnostics the user can screenshot: exactly what the
 *  phone reports, so fast-charge/watts problems can be seen honestly. */
@Composable
internal fun ChargerDiagnosticsCard(prefs: Prefs) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    val snapshot = remember(refresh) { BatterySnapshot.read(context) }
    XCard {
        Text("Charger diagnostics",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            "Plug in your original charger, tap Refresh, and screenshot this card. " +
                "It shows the raw values your phone reports — watts are measured " +
                "from real voltage × current, and an official SUPERVOOC/VOOC label " +
                "is shown only when the phone itself reports it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "Charger: ${snapshot.chargerLabel}\n" +
                "Watts measured: ${snapshot.wattage?.let { "%.2f W".format(it) } ?: "Unknown"}" +
                " · Cell voltage: ${snapshot.cellVoltageV?.let { "%.3f V".format(it) } ?: "Unknown"}" +
                " · Pack voltage: ${snapshot.packVoltageV?.let { "%.3f V".format(it) } ?: "—"}" +
                " · Current: ${snapshot.currentMa?.let { "$it mA" } ?: "Unknown"}" +
                " · Avg current: ${snapshot.currentAverageMa?.let { "$it mA" } ?: "Unknown"}\n" +
                "Precise level: ${snapshot.precisePercent?.let { "%.2f%%".format(it) } ?: "Unknown"}" +
                " · Remaining: ${snapshot.chargeCounterMah?.let { "$it mAh" } ?: "Unknown"}" +
                " · Design: ${snapshot.designCapacityMah?.let { "$it mAh" } ?: "Unknown"}" +
                " · Dual Cell mode: ${if (prefs.dualCellMode) "ON" else "OFF"}",
            style = MaterialTheme.typography.bodyMedium)
        Text(snapshot.rawDiagnostics ?: "No raw data",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { refresh++; copied = false },
                modifier = Modifier.weight(1f)) { Text("Refresh") }
            OutlinedButton(onClick = {
                runCatching {
                    val clipboard = context.getSystemService(
                        android.content.ClipboardManager::class.java)
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText(
                        "Battery-Rock charger diagnostics",
                        "Charger: ${snapshot.chargerLabel}\n" +
                            "Watts: ${snapshot.wattage}\n" +
                            (snapshot.rawDiagnostics ?: "")))
                    copied = true
                }
            }, modifier = Modifier.weight(1f)) { Text(if (copied) "Copied ✓" else "Copy") }
        }
        if (snapshot.taperNote != null) {
            Text(snapshot.taperNote!!, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (snapshot.isCharging && snapshot.wattage != null &&
            snapshot.wattage!! in 1f..20f
        ) {
            Text(
                "Watts look lower than a fast charger. Some realme/OPPO/OnePlus " +
                    "above 80% and when warm, charging tapers and watts drop " +
                    "naturally — that is real taper, not the charger's maximum. " +
                    "Dual Cell mode shows pack voltage without double-counting watts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/* ---------------- Live metrics + graphs ---------------- */

private data class LivePoint(val timeMs: Long, val watts: Float?, val tempC: Float?,
                             val currentMa: Int?, val voltageV: Float?, val charging: Boolean)

@Composable
internal fun LiveMetricsCard(prefs: Prefs, snapshot: BatterySnapshot) {
    val context = LocalContext.current
    var monitoring by remember { mutableStateOf(prefs.monitoring) }
    var points by remember { mutableStateOf<List<LivePoint>>(emptyList()) }
    var graph by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            val snap = BatterySnapshot.read(context)
            points = (points + LivePoint(System.currentTimeMillis(), snap.wattage,
                snap.temperatureC, snap.currentMa, snap.voltageV, snap.isCharging))
                .takeLast(1800)
            kotlinx.coroutines.delay(2000)
        }
    }
    val design = remember { DeviceChecks.designCapacityMah(context) }
    // Anchored precise % from BatteryData (level + counter fraction).
    // remaining/design was wrong: 71.30% shown at a real 77-78%.
    val precise = snapshot.precisePercent ?: snapshot.levelPercent?.toFloat()
    val samples = remember(snapshot.levelPercent) { prefs.samples() }
    fun series(kind: String): List<Pair<Long, Float>> {
        val fromSamples = samples.mapNotNull { s ->
            val v = when (kind) {
                "Wattage" -> s.wattage
                "Temperature" -> s.temperatureC
                "Current" -> s.currentMa?.let { abs(it).toFloat() }
                else -> s.voltageV
            }
            v?.let { s.timeMs to it }
        }
        val live = points.mapNotNull { pt ->
            val v = when (kind) {
                "Wattage" -> pt.watts
                "Temperature" -> pt.tempC
                "Current" -> pt.currentMa?.let { abs(it).toFloat() }
                else -> pt.voltageV
            }
            v?.let { pt.timeMs to it }
        }
        return (fromSamples + live).distinctBy { it.first }.sortedBy { it.first }
    }
    XCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(precise?.let { "%.2f%%".format(it) } ?: "Unknown",
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                Text(snapshot.preciseSource?.let {
                        "Precise level: $it" }
                    ?: "Battery level (phone does not provide a charge counter)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${snapshot.statusLabel} · ${snapshot.chargerLabel}",
                    fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(if (monitoring) "Monitoring active" else "Monitoring off",
                    color = if (monitoring) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = {
                    monitoring = !monitoring; prefs.monitoring = monitoring
                    MonitorService.sync(context)
                }) { Text(if (monitoring) "Turn off" else "Turn on") }
            }
        }
        listOf(
            "Voltage" to (snapshot.voltageV?.let { "%.2f V".format(it) } ?: "Unknown"),
            "Current" to (snapshot.currentMa?.let { "${abs(it)} mA" } ?: "Unknown"),
            "Wattage" to (snapshot.wattage?.let { "%.2f W".format(it) } ?: "Unknown"),
            "Temperature" to formatTemp(prefs, snapshot.temperatureC)
        ).chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (kind, value) ->
                    Card(Modifier.weight(1f).clickable { graph = kind },
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp)) {
                            Text(kind.uppercase(), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary)
                            Sparkline(series(kind).takeLast(40).map { it.second })
                            Text("Tap for graph", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
    graph?.let { kind ->
        MetricGraphDialog(prefs, kind, series(kind), snapshot) { graph = null }
    }
}

@Composable
private fun Sparkline(values: List<Float>) {
    val color = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(36.dp)) {
        if (values.size < 2) {
            drawLine(color.copy(alpha = 0.4f),
                androidx.compose.ui.geometry.Offset(0f, size.height / 2),
                androidx.compose.ui.geometry.Offset(size.width, size.height / 2), 3f)
            return@Canvas
        }
        val min = values.min(); val max = values.max()
        val span = (max - min).takeIf { it > 0f } ?: 1f
        val path = androidx.compose.ui.graphics.Path()
        values.forEachIndexed { i, v ->
            val x = size.width * i / (values.size - 1)
            val y = size.height - 4f - (size.height - 8f) * (v - min) / span
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(3f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round))
    }
}

@Composable
private fun MetricGraphDialog(prefs: Prefs, kind: String,
                              all: List<Pair<Long, Float>>,
                              snapshot: BatterySnapshot, onClose: () -> Unit) {
    var range by remember { mutableStateOf("10m") }
    var tab by remember { mutableStateOf(if (snapshot.isCharging) "Charging" else "Discharging") }
    val rangeMs = when (range) {
        "1m" -> 60_000L; "10m" -> 600_000L; "1h" -> 3_600_000L; else -> 21_600_000L
    }
    val samples = remember { prefs.samples() }
    val data = remember(all, range, tab) {
        val cutoff = System.currentTimeMillis() - rangeMs
        var pts = all.filter { it.first >= cutoff }
        if (kind == "Current") {
            val chargingTimes = samples.filter { it.charging }.map { it.timeMs }.toSet()
            // Live points are recent; classify by current snapshot for the
            // newest, recorded samples by their own charging flag.
            pts = pts.filter { (t, _) ->
                val recorded = samples.minByOrNull { abs(it.timeMs - t) }
                val isChg = if (recorded != null && abs(recorded.timeMs - t) < 120_000)
                    recorded.charging else snapshot.isCharging
                if (tab == "Charging") isChg else !isChg
            }
            chargingTimes.size // referenced for clarity
        }
        pts
    }
    val unit = when (kind) {
        "Wattage" -> "W"; "Current" -> "mA"; "Voltage" -> "V"
        else -> if (prefs.tempUnit == "Fahrenheit") "°F" else "°C"
    }
    fun conv(v: Float): Float =
        if (kind == "Temperature" && prefs.tempUnit == "Fahrenheit") v * 9f / 5f + 32f else v
    val values = data.map { conv(it.second) }
    val current = when (kind) {
        "Wattage" -> snapshot.wattage; "Current" -> snapshot.currentMa?.let { abs(it).toFloat() }
        "Voltage" -> snapshot.voltageV; else -> snapshot.temperatureC
    }?.let { conv(it) }
    AlertDialog(onDismissRequest = onClose,
        title = { Text(when (kind) {
            "Current" -> "Electric current"; "Temperature" -> "Temperature"
            "Wattage" -> "Wattage"; else -> "Voltage"
        }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(current?.let { "%.2f $unit".format(it) } ?: "Unknown",
                    style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary)
                if (kind == "Wattage") Text(
                    "${snapshot.currentMa?.let { "${abs(it)} mA" } ?: "Current unknown"} · " +
                    "${snapshot.voltageV?.let { "${(it * 1000).roundToInt()} mV" } ?: "Voltage unknown"}")
                if (kind == "Temperature") {
                    val t = snapshot.temperatureC
                    Text(when {
                        t == null -> "Temperature unknown"
                        t >= 45f -> "⚠ Hot — stop charging/gaming and let it cool."
                        t >= 40f -> "⚠ Warmer than usual — charging may slow to protect the battery."
                        t >= 35f -> "Warm, still in a normal charging range."
                        else -> "Condition: safe range."
                    }, fontWeight = FontWeight.Medium)
                    Text("Safe everyday range is roughly 15–35 °C; brief warmth while fast charging is normal.",
                        style = MaterialTheme.typography.bodySmall)
                    XChoice("Unit", listOf("Celsius", "Fahrenheit"), prefs.tempUnit) {
                        prefs.tempUnit = it }
                }
                if (kind == "Current") {
                    XChoice("", listOf("Charging", "Discharging"), tab) { tab = it }
                }
                // Gradient area graph
                val primary = MaterialTheme.colorScheme.primary
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                    // dashed grid
                    for (i in 0..4) {
                        val y = size.height * i / 4
                        drawLine(primary.copy(alpha = 0.18f),
                            androidx.compose.ui.geometry.Offset(0f, y),
                            androidx.compose.ui.geometry.Offset(size.width, y), 1.5f,
                            pathEffect = androidx.compose.ui.graphics.PathEffect
                                .dashPathEffect(floatArrayOf(8f, 8f)))
                    }
                    if (values.size >= 2) {
                        val min = values.min(); val max = values.max()
                        val span = (max - min).takeIf { it > 0f } ?: 1f
                        val line = androidx.compose.ui.graphics.Path()
                        val area = androidx.compose.ui.graphics.Path()
                        values.forEachIndexed { i, v ->
                            val x = size.width * i / (values.size - 1)
                            val y = size.height - 8f - (size.height - 16f) * (v - min) / span
                            if (i == 0) { line.moveTo(x, y); area.moveTo(x, size.height); area.lineTo(x, y) }
                            else { line.lineTo(x, y); area.lineTo(x, y) }
                        }
                        area.lineTo(size.width, size.height); area.close()
                        drawPath(area, androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(primary.copy(alpha = 0.45f), primary.copy(alpha = 0.02f))))
                        drawPath(line, primary, style =
                            androidx.compose.ui.graphics.drawscope.Stroke(4f,
                                cap = androidx.compose.ui.graphics.StrokeCap.Round))
                    }
                }
                if (values.size < 2) Text(
                    "Not enough recorded points in this range yet. Keep this screen/monitoring on; live points are added every 2 seconds here and samples every minute.",
                    style = MaterialTheme.typography.bodySmall)
                XChoice("Range", listOf("1m", "10m", "1h", "6h"), range) { range = it }
                Row {
                    Column(Modifier.weight(1f)) {
                        Text("Average", style = MaterialTheme.typography.labelSmall)
                        Text(values.takeIf { it.isNotEmpty() }
                            ?.let { "%.1f $unit".format(it.average()) } ?: "Unknown",
                            fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Minimum", style = MaterialTheme.typography.labelSmall)
                        Text(values.minOrNull()?.let { "%.1f $unit".format(it) } ?: "Unknown",
                            fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Maximum", style = MaterialTheme.typography.labelSmall)
                        Text(values.maxOrNull()?.let { "%.1f $unit".format(it) } ?: "Unknown",
                            fontWeight = FontWeight.Bold)
                    }
                }
                if (kind == "Current") {
                    Text("Current: ${snapshot.currentMa?.let { "${abs(it)} mA" } ?: "Unknown"}")
                    Text("Voltage: ${snapshot.voltageV?.let { "${(it * 1000).roundToInt()} mV" } ?: "Unknown"}")
                }
                Text(when (kind) {
                    "Wattage" -> "Power is voltage × current — the real charging speed in watts. It is usually highest at a low battery level and tapers as the battery fills."
                    "Current" -> "Current is how fast charge flows, in milliamps. Sign meaning varies by phone maker, so Battery-Rock shows the size and separates charging/discharging by real state."
                    "Temperature" -> "Battery temperature from Android. Heat ages batteries fastest; the alert limit is in Settings → Alerts."
                    else -> "Battery voltage rises while charging and falls as the battery empties. Dual Cell mode corrects half-reporting phones."
                }, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Close") } })
}

/* ---------------- Permissions onboarding ---------------- */

@Composable
internal fun PermissionsRequiredCard(prefs: Prefs) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val notifOk = remember(refresh) { MonitorService.notificationsAllowed(context) }
    val overlayOk = remember(refresh) { Settings.canDrawOverlays(context) }
    val usageOk = remember(refresh) { DeviceChecks.hasUsageAccess(context) }
    XCard {
        Text(tr(prefs, "Permissions required", "Permissions required"),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("Battery-Rock works without these, but alerts, usage and the overlay pill need them. Everything is free; no account.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        PermLine("Notifications", "Required for charge/temperature alerts and monitoring.",
            notifOk) {
            DeviceChecks.openSettings(context, Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        }
        PermLine("Display over other apps (optional)",
            "Only for the optional status-bar overlay pill. How to enable: tap Allow, choose Battery-Rock, turn it on.",
            overlayOk) {
            runCatching { context.startActivity(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + context.packageName))) }
        }
        PermLine("Usage access (additional)",
            "For most-used apps and screen time. How to enable: tap Allow, choose Battery-Rock, turn Allow usage access on.",
            usageOk) {
            DeviceChecks.openSettings(context, Settings.ACTION_USAGE_ACCESS_SETTINGS)
        }
        PermLine("Additional permissions",
            "Battery optimisation off + realme/OPPO autostart keep alerts alive in the background.",
            DeviceChecks.isIgnoringBatteryOptimizations(context)) {
            runCatching { context.startActivity(Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:" + context.packageName))) }
                .onFailure { DeviceChecks.openSettings(context,
                    Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
        }
        OutlinedButton(onClick = { refresh++ }, modifier = Modifier.fillMaxWidth()) {
            Text("Check again") }
    }
}

@Composable
private fun PermLine(title: String, desc: String, ok: Boolean, action: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (ok) "Allowed ✓" else "Not allowed",
                style = MaterialTheme.typography.labelMedium,
                color = if (ok) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error)
        }
        OutlinedButton(onClick = action) { Text(if (ok) "Open" else "Allow") }
    }
}

/* ---------------- Onboarding / get started ---------------- */

@Composable
internal fun OnboardingExtrasCard(prefs: Prefs, snapshot: BatterySnapshot) {
    val samples = remember { prefs.samples() }
    val chargeRate = remember(samples) {
        val chg = samples.filter { it.charging }
        if (chg.size >= 2) {
            val hours = (chg.last().timeMs - chg.first().timeMs) / 3_600_000f
            val gain = chg.last().levelPercent - chg.first().levelPercent
            if (hours >= 0.25f && gain > 0) gain / hours else null
        } else null
    }
    val level = snapshot.levelPercent ?: 0
    XCard {
        Text(tr(prefs, "Get started — battery care", "Get started — battery care"),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("For everyday battery care, keeping charge roughly between 20% and 80% is gentler than always sitting at 100%. Battery-Rock can alert you at your chosen limit — free, no Pro.",
            style = MaterialTheme.typography.bodyMedium)
        // 20-80 segmented bar with current level marker
        Row(Modifier.fillMaxWidth().height(22.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (seg in 0 until 10) {
                val segStart = seg * 10
                val inCare = segStart in 20 until 80
                val filled = level > segStart
                Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(6.dp))
                    .background(when {
                        filled && inCare -> MaterialTheme.colorScheme.primary
                        filled -> MaterialTheme.colorScheme.tertiary
                        inCare -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        else -> MaterialTheme.colorScheme.surface
                    }))
            }
        }
        Row {
            Text("0%", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
            Text("20% care zone 80%", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text("100%", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
        }
        Text("Now: $level% · ${snapshot.statusLabel}", fontWeight = FontWeight.Medium)
        Text(when {
            chargeRate != null && level < 80 ->
                "Learned charge speed ≈ ${"%.0f".format(chargeRate)}%/hour on this phone, so 20%→80% takes about ${"%.1f".format(60f / chargeRate)} hours (learned from your recorded samples)."
            chargeRate != null ->
                "Learned charge speed ≈ ${"%.0f".format(chargeRate)}%/hour on this phone (from recorded samples)."
            else ->
                "Charge time is learned from your real charging samples. Keep monitoring on and charge once; Battery-Rock will show your 20%→80% time here. Nothing is guessed before that."
        }, style = MaterialTheme.typography.bodyMedium)
        snapshot.chargeTimeRemainingMs?.let {
            Text("Android estimates full in about ${it / 60_000} min.",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}
