package dev.sayanthrock.batteryrock

import android.Manifest
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DataSaverOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BatteryRockApp() }
    }
}

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    IMPROVE("Improve", Icons.Filled.BatteryChargingFull),
    APPS("Apps", Icons.Filled.Apps),
    HISTORY("History", Icons.Filled.History),
    SETTINGS("Settings", Icons.Filled.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BatteryRockApp() {
    val context = LocalContext.current
    val prefs = remember { Prefs(context) }
    var themeMode by remember { mutableStateOf(prefs.themeMode) }
    var dynamicColor by remember { mutableStateOf(prefs.dynamicColor) }
    var tab by remember { mutableStateOf(Tab.HOME) }
    var snapshot by remember { mutableStateOf(BatterySnapshot.read(context)) }

    // Live updates from Android's battery broadcast; no polling.
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                snapshot = BatterySnapshot.read(ctx)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        prefs.recordSample(snapshot)
        prefs.makeHookPrefsReadable()
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme(
            primary = Color(0xFF7BD88F),
            onPrimary = Color(0xFF00391A),
            primaryContainer = Color(0xFF005227),
            onPrimaryContainer = Color(0xFF97F5AB),
            secondary = Color(0xFFB9CCBC),
            surface = Color(0xFF101410),
            surfaceVariant = Color(0xFF1C261E),
            onSurface = Color(0xFFE1E8E0),
            onSurfaceVariant = Color(0xFFB9CCBC)
        )
        else -> lightColorScheme(
            primary = Color(0xFF1B6B3A),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFA7F3C5),
            onPrimaryContainer = Color(0xFF00210F),
            secondary = Color(0xFF4C6352),
            surface = Color(0xFFF7FAF5),
            surfaceVariant = Color(0xFFE2EDE3),
            onSurface = Color(0xFF171D17),
            onSurfaceVariant = Color(0xFF414B42)
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val wide = maxWidth >= 600.dp
                Row(Modifier.fillMaxSize()) {
                    if (wide) {
                        NavigationRail(Modifier.fillMaxHeight()) {
                            Spacer(Modifier.height(16.dp))
                            Tab.entries.forEach { item ->
                                NavigationRailItem(
                                    selected = tab == item,
                                    onClick = { tab = item },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }
                    Scaffold(
                        modifier = Modifier.weight(1f),
                        topBar = {
                            TopAppBar(
                                title = {
                                    Text(
                                        "Battery-Rock",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                        },
                        bottomBar = {
                            if (!wide) {
                                RockNavigationBar(tab) { tab = it }
                            }
                        }
                    ) { padding ->
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(padding),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                Modifier
                                    .widthIn(max = 720.dp)
                                    .fillMaxSize()
                            ) {
                                AnimatedContent(
                                    targetState = tab,
                                    transitionSpec = {
                                        (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 24 })
                                            .togetherWith(fadeOut(tween(120)))
                                    },
                                    label = "tab"
                                ) { currentTab ->
                                when (currentTab) {
                                    Tab.HOME -> HomeScreen(snapshot, prefs) {
                                        snapshot = BatterySnapshot.read(context)
                                        prefs.recordSample(snapshot)
                                    }
                                    Tab.IMPROVE -> ImproveScreen()
                                    Tab.APPS -> AppsScreen()
                                    Tab.HISTORY -> HistoryScreen(prefs, snapshot)
                                    Tab.SETTINGS -> SettingsScreen(
                                        prefs = prefs,
                                        themeMode = themeMode,
                                        onThemeMode = {
                                            themeMode = it
                                            prefs.themeMode = it
                                        },
                                        dynamicColor = dynamicColor,
                                        onDynamicColor = {
                                            dynamicColor = it
                                            prefs.dynamicColor = it
                                        }
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RockNavigationBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Tab.entries.forEach { item ->
                val isSelected = selected == item
                val bg by androidx.compose.animation.animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else Color.Transparent,
                    tween(260), label = "navBg"
                )
                val fg by androidx.compose.animation.animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    tween(260), label = "navFg"
                )
                val scale by animateFloatAsState(
                    if (isSelected) 1.12f else 1f, tween(260), label = "navScale"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(bg)
                        .clickable { onSelect(item) }
                        .padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        item.icon, contentDescription = item.label, tint = fg,
                        modifier = Modifier.size(23.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                    )
                    Text(
                        item.label, color = fg,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun screenPadding() = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun InfoCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    fraction: Float? = null,
    fractionLabel: String? = null,
    detail: String? = null
) {
    var showDetail by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val enter by animateFloatAsState(
        if (appeared) 1f else 0f, tween(450, easing = FastOutSlowInEasing), label = "enter"
    )
    Card(
        modifier = modifier
            .graphicsLayer {
                alpha = enter
                translationY = (1f - enter) * 28f
                scaleX = 0.97f + 0.03f * enter
                scaleY = 0.97f + 0.03f * enter
            }
            .heightIn(min = 96.dp)
            .clickable { showDetail = true },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (fraction != null) {
                Spacer(Modifier.height(10.dp))
                val animatedFraction by animateFloatAsState(
                    fraction.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing),
                    label = "fraction"
                )
                LinearProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                fractionLabel?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("Tap for details", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
        }
    }
    if (showDetail) {
        AlertDialog(
            onDismissRequest = { showDetail = false },
            title = { Text(title) },
            text = {
                Column {
                    Text(value, style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold)
                    if (fraction != null) {
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { fraction.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        )
                        fractionLabel?.let {
                            Spacer(Modifier.height(6.dp)); Text(it)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(detail ?: "Read live from Android on this phone. " +
                        "If Android does not provide a value, Battery-Rock shows Unknown instead of inventing one.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showDetail = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun HomeScreen(
    snapshot: BatterySnapshot,
    prefs: Prefs,
    onRecordNow: () -> Unit
) {
    val context = LocalContext.current
    var monitoring by remember { mutableStateOf(prefs.monitoring) }
    val permissionLauncher = rememberNotificationPermissionLauncher {
        MonitorService.sync(context)
    }

    LazyColumn(
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            val pulse = rememberInfiniteTransition(label = "pulse")
            val glow by pulse.animateFloat(
                initialValue = 0.55f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Reverse),
                label = "glow"
            )
            Card(
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant
                                        .copy(alpha = glow)
                                )
                            )
                        )
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BatteryRing(snapshot.levelPercent)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        snapshot.statusLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        snapshot.powerSourceLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    snapshot.chargeTimeRemainingMs?.let { ms ->
                        if (snapshot.isCharging) {
                            Text(
                                "About ${formatDuration(ms)} until full (Android estimate)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        item { TodayCard(prefs, snapshot) }
        item { TopAppsTodayCard() }
        item { SectionTitle("Real battery data — tap any card") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Temperature",
                        snapshot.temperatureC?.let { "${"%.1f".format(it)} °C" } ?: "Unknown",
                        Modifier.weight(1f),
                        fraction = snapshot.temperatureC?.let { it / 50f },
                        fractionLabel = snapshot.temperatureC?.let {
                            "${(it / 50f * 100).roundToInt()}% of a 0–50 °C scale (visual scale)"
                        },
                        detail = "Real battery temperature from Android. " +
                            "The bar uses a fixed 0–50 °C visual scale; it is not a health percentage. " +
                            "Warm batteries age faster, so avoid charging while gaming in heat."
                    )
                    InfoCard(
                        "Health",
                        snapshot.healthLabel,
                        Modifier.weight(1f),
                        detail = "Android reports battery health as a state (Good, Overheating, Dead, " +
                            "Over voltage, Cold or Failure), not as a percentage. " +
                            "Battery-Rock shows that real state and does not invent a health %."
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Voltage",
                        snapshot.voltageV?.let { "${"%.2f".format(it)} V" } ?: "Unknown",
                        Modifier.weight(1f),
                        fraction = snapshot.voltageV?.let { it / 4.4f },
                        fractionLabel = snapshot.voltageV?.let {
                            "${(it / 4.4f * 100).roundToInt()}% of a 4.4 V scale (visual scale)"
                        },
                        detail = "Real battery voltage from Android. Voltage rises while charging " +
                            "and falls as the battery empties. The bar is a visual 0–4.4 V scale."
                    )
                    InfoCard(
                        "Current",
                        snapshot.currentMa?.let { "$it mA" } ?: "Not provided",
                        Modifier.weight(1f),
                        fraction = snapshot.currentMa?.let { kotlin.math.abs(it) / 3000f },
                        fractionLabel = snapshot.currentMa?.let {
                            "${(kotlin.math.abs(it) / 3000f * 100).roundToInt()}% of a 3000 mA scale (visual scale)"
                        },
                        detail = "Real instantaneous current from Android when the phone provides it. " +
                            "Sign meaning varies by phone maker, so Battery-Rock shows the raw mA value."
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Power (calculated)",
                        snapshot.wattage?.let { "${"%.1f".format(it)} W" } ?: "Unknown",
                        Modifier.weight(1f),
                        fraction = snapshot.wattage?.let { it / 15f },
                        fractionLabel = snapshot.wattage?.let {
                            "${(it / 15f * 100).roundToInt()}% of a 15 W scale (visual scale)"
                        },
                        detail = "Calculated from real voltage × real current. " +
                            "It is labelled calculated because Android does not report watts directly here."
                    )
                    InfoCard(
                        "Capacity remaining",
                        snapshot.chargeCounterMah?.let { "$it mAh" } ?: "Not provided",
                        Modifier.weight(1f),
                        fraction = snapshot.levelPercent?.let { it / 100f },
                        fractionLabel = snapshot.levelPercent?.let { "$it% charge remaining (real level)" },
                        detail = "Charge counter is the remaining charge Android reports, in mAh, " +
                            "when the phone provides it. Full capacity is only estimated in the card below; " +
                            "Android does not give a guaranteed design capacity to normal apps."
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Cycle count",
                        snapshot.cycleCount?.toString() ?: "Not provided",
                        Modifier.weight(1f),
                        detail = "Charge cycle count from Android 14+ when the phone reports it. " +
                            "No percentage is shown because Android gives no rated cycle life here."
                    )
                    InfoCard(
                        "Battery type",
                        snapshot.technology ?: "Unknown",
                        Modifier.weight(1f),
                        detail = "Battery technology reported by Android, for example Li-ion or Li-poly. " +
                            "If Android reports nothing, this stays Unknown."
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Charging status",
                        snapshot.statusLabel,
                        Modifier.weight(1f),
                        fraction = snapshot.levelPercent?.let { it / 100f },
                        fractionLabel = snapshot.levelPercent?.let { "$it% · ${snapshot.powerSourceLabel}" },
                        detail = "Status: ${snapshot.statusLabel}. Power source: ${snapshot.powerSourceLabel}. " +
                            (snapshot.chargeTimeRemainingMs?.let {
                                "Android estimates about ${formatDuration(it)} until full."
                            } ?: "Android gave no time-to-full estimate.")
                    )
                    val estimatedFull = if (snapshot.chargeCounterMah != null &&
                        (snapshot.levelPercent ?: 0) > 0
                    ) {
                        (snapshot.chargeCounterMah * 100f / snapshot.levelPercent!!).roundToInt()
                    } else null
                    InfoCard(
                        "Full capacity (estimated)",
                        estimatedFull?.let { "≈ $it mAh" } ?: "Unknown",
                        Modifier.weight(1f),
                        fraction = snapshot.levelPercent?.let { it / 100f },
                        fractionLabel = snapshot.levelPercent?.let { "$it% of estimated full capacity" },
                        detail = "Estimated from remaining mAh divided by the real charge percentage. " +
                            "This is an estimate, not the printed design capacity, and it moves as readings change."
                    )
                }
            }
        }

        item { SectionTitle("More real battery & phone info") }
        item {
            val designMah = remember { DeviceChecks.designCapacityMah(context) }
            val drainRate = remember(prefs) { ratePerHour(prefs.samples(), charging = false) }
            val chargeRate = remember(prefs) { ratePerHour(prefs.samples(), charging = true) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Design capacity",
                        designMah?.let { "$it mAh" } ?: "Unknown",
                        Modifier.weight(1f),
                        fraction = if (designMah != null && snapshot.chargeCounterMah != null)
                            snapshot.chargeCounterMah.toFloat() / designMah else null,
                        fractionLabel = if (designMah != null && snapshot.chargeCounterMah != null)
                            "Remaining vs design capacity" else null,
                        detail = "Design capacity is shown only when this phone exposes it through " +
                            "its power profile or power_supply files. Many phones block it for normal " +
                            "apps; then it stays Unknown. This is different from the estimated full " +
                            "capacity card above, which is calculated from live readings.")
                    InfoCard("Battery present / low",
                        (if (snapshot.present) "Present" else "Not reported") +
                            (snapshot.batteryLow?.let { if (it) " · Low" else " · Not low" } ?: ""),
                        Modifier.weight(1f),
                        detail = "Present and battery-low flags exactly as Android reports them.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Average current",
                        snapshot.currentAverageMa?.let { "$it mA" } ?: "Not provided",
                        Modifier.weight(1f),
                        detail = "Average current from Android BatteryManager when the phone provides it.")
                    InfoCard("Energy counter",
                        snapshot.energyCounterWh?.let { "${"%.2f".format(it)} Wh" } ?: "Not provided",
                        Modifier.weight(1f),
                        detail = "Remaining energy counter from Android when provided, converted from nanowatt-hours.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Capacity property",
                        snapshot.capacityPercent?.let { "$it%" } ?: "Not provided",
                        Modifier.weight(1f),
                        fraction = snapshot.capacityPercent?.let { it / 100f },
                        fractionLabel = snapshot.capacityPercent?.let { "$it% (BatteryManager capacity)" },
                        detail = "BatteryManager capacity property. Raw level/scale: " +
                            "${snapshot.levelRaw ?: "unknown"}/${snapshot.scaleRaw ?: "unknown"}.")
                    InfoCard("Time to full",
                        snapshot.chargeTimeRemainingMs?.let { formatDuration(it) } ?: "Not provided",
                        Modifier.weight(1f),
                        detail = "Android computeChargeTimeRemaining estimate while charging. " +
                            "Android gives no official time-to-empty to normal apps, so drain rate below is measured from samples.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Charging speed (measured)",
                        chargeRate?.let { "+${"%.1f".format(it)} %/hour" } ?: "Not enough data yet",
                        Modifier.weight(1f),
                        detail = "Measured from real samples recorded on this phone in the last 24 hours.")
                    InfoCard("Drain rate (measured)",
                        drainRate?.let { "${"%.1f".format(it)} %/hour" } ?: "Not enough data yet",
                        Modifier.weight(1f),
                        detail = "Measured from real samples recorded on this phone in the last 24 hours. " +
                            "Turn on monitoring for better measurement.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Phone",
                        "${Build.MANUFACTURER} ${Build.MODEL}",
                        Modifier.weight(1f),
                        detail = "Brand: ${Build.BRAND}\nManufacturer: ${Build.MANUFACTURER}\n" +
                            "Model: ${Build.MODEL}\nDevice: ${Build.DEVICE}\nProduct: ${Build.PRODUCT}\n" +
                            "Hardware: ${Build.HARDWARE}\nBoard: ${Build.BOARD}")
                    InfoCard("Android version",
                        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                        Modifier.weight(1f),
                        detail = "Android ${Build.VERSION.RELEASE}, SDK/API ${Build.VERSION.SDK_INT}, " +
                            "security patch ${Build.VERSION.SECURITY_PATCH ?: "unknown"}.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Thermal / screen",
                        "${DeviceChecks.thermalLabel(context)} · ${DeviceChecks.screenOnLabel(context)}",
                        Modifier.weight(1f),
                        detail = "Thermal status: ${DeviceChecks.thermalLabel(context)}. " +
                            "${DeviceChecks.screenOnLabel(context)}. ${DeviceChecks.deviceIdleLabel(context)}. " +
                            "Battery Saver: ${if (DeviceChecks.isPowerSaveMode(context)) "On" else "Off"}.")
                    InfoCard("Uptime",
                        DeviceChecks.uptimeLabel(),
                        Modifier.weight(1f),
                        detail = "Time since the phone last restarted, from Android elapsed realtime.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Storage",
                        DeviceChecks.storageLabel(),
                        Modifier.weight(1f),
                        fraction = DeviceChecks.storageFraction(),
                        fractionLabel = DeviceChecks.storageFraction()?.let {
                            "${(it * 100).roundToInt()}% free" },
                        detail = "Real internal storage free/total from Android StatFs.")
                    InfoCard("RAM",
                        DeviceChecks.ramLabel(context),
                        Modifier.weight(1f),
                        fraction = DeviceChecks.ramFraction(context),
                        fractionLabel = DeviceChecks.ramFraction(context)?.let {
                            "${(it * 100).roundToInt()}% available" },
                        detail = "Real available/total RAM from Android ActivityManager.")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard("Display",
                        DeviceChecks.displayLabel(context),
                        Modifier.weight(1f),
                        detail = "Resolution and current refresh rate. Brightness: " +
                            "${DeviceChecks.brightnessLabel(context)}. Timeout: ${DeviceChecks.screenTimeoutLabel(context)}.")
                    InfoCard("Plugged / source",
                        snapshot.powerSourceLabel,
                        Modifier.weight(1f),
                        fraction = snapshot.levelPercent?.let { it / 100f },
                        fractionLabel = snapshot.levelPercent?.let { "$it% · ${snapshot.statusLabel}" },
                        detail = "Plugged state from Android: AC, USB, wireless, dock, or on battery.")
                }
            }
        }
        item { SectionTitle("Monitoring") }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    SwitchRow(
                        title = "Monitor battery",
                        description = "Records real samples on battery changes and " +
                            "shows a live notification. No polling, so it does " +
                            "not drain the battery itself.",
                        checked = monitoring,
                        onCheckedChange = { value ->
                            monitoring = value
                            prefs.monitoring = value
                            if (value) {
                                permissionLauncher()
                            } else {
                                MonitorService.sync(context)
                            }
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = onRecordNow, modifier = Modifier.fillMaxWidth()) {
                        Text("Record a sample now")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun TodayCard(prefs: Prefs, snapshot: BatterySnapshot) {
    val samples = remember(snapshot.levelPercent) { prefs.samples() }
    val startOfDay = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val today = samples.filter { it.timeMs >= startOfDay }
    var drained = 0; var charged = 0
    for (i in 1 until today.size) {
        val diff = today[i].levelPercent - today[i - 1].levelPercent
        if (diff < 0) drained += -diff else charged += diff
    }
    Card(shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp)) {
            Text("Today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (today.size < 2) {
                Text("Not enough recorded samples today yet. Turn on monitoring and Battery-Rock " +
                    "will measure today's real drain and charging from samples. No number is guessed.")
            } else {
                Text("Drained today: $drained%  ·  Charged today: +$charged%",
                    style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("Drain", style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(progress = { (drained / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                Spacer(Modifier.height(8.dp))
                Text("Charging", style = MaterialTheme.typography.labelLarge)
                LinearProgressIndicator(progress = { (charged / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                Spacer(Modifier.height(6.dp))
                Text("From ${today.size} real samples recorded today on this phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun TopAppsTodayCard() {
    val context = LocalContext.current
    val hasAccess = remember { DeviceChecks.hasUsageAccess(context) }
    var apps by remember { mutableStateOf<List<AppUsage>?>(null) }
    LaunchedEffect(hasAccess) {
        if (hasAccess) apps = withContext(Dispatchers.IO) { loadAppUsage(context).take(3) }
    }
    Card(shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp)) {
            Text("Most used today", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            when {
                !hasAccess -> Text("Allow Usage access in the Apps tab to see today's most-used apps. " +
                    "Ranking uses real foreground time; Android does not give exact per-app mAh to normal apps.")
                apps == null -> Text("Loading today's real app usage…")
                apps!!.isEmpty() -> Text("No app usage recorded today yet.")
                else -> apps!!.forEach { app ->
                    Text("${app.label} — ${formatDuration(app.foregroundMs)} · " +
                        "${"%.1f".format(app.sharePercent)}% of screen time",
                        style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { (app.sharePercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (hasAccess && !apps.isNullOrEmpty()) {
                Text("Longest foreground time usually drains most, but exact per-app mAh is not " +
                    "provided by Android to normal apps, so no mAh number is invented.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BatteryRing(levelPercent: Int?) {
    val ringColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
    val animatedLevel by animateIntAsState(
        levelPercent ?: 0, tween(900, easing = FastOutSlowInEasing), label = "level"
    )
    val animatedFraction by animateFloatAsState(
        (levelPercent ?: 0).coerceIn(0, 100) / 100f,
        tween(900, easing = FastOutSlowInEasing), label = "ring"
    )
    Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            val fraction = animatedFraction
            if (fraction > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * fraction,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            levelPercent?.let { "$animatedLevel%" } ?: "--%",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Returns a lambda that requests notification permission if needed. */
@Composable
private fun rememberNotificationPermissionLauncher(
    onReady: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onReady() }
    return {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onReady()
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalMinutes = (ms / 60_000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> "$hours h $minutes min"
        hours > 0 -> "$hours h"
        else -> "$minutes min"
    }
}

private data class ImproveItem(
    val title: String,
    val value: String,
    val description: String,
    val icon: ImageVector,
    val settingsAction: String
)

@Composable
private fun ImproveScreen() {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }

    val items = remember(refresh) {
        listOf(
            ImproveItem(
                "Battery Saver",
                if (DeviceChecks.isPowerSaveMode(context)) "On" else "Off",
                "Android's own saver limits background work and visual effects.",
                Icons.Filled.BatteryFull,
                "android.settings.BATTERY_SAVER_SETTINGS"
            ),
            ImproveItem(
                "Battery usage",
                "Standby bucket: ${DeviceChecks.standbyBucketLabel(context)}",
                "See which apps Android is restricting, and restrict heavy apps.",
                Icons.AutoMirrored.Filled.List,
                Settings.ACTION_BATTERY_SAVER_SETTINGS
            ),
            ImproveItem(
                "Data Saver",
                DeviceChecks.dataSaverLabel(context),
                "Stops apps using mobile data in the background.",
                Icons.Filled.DataSaverOn,
                Settings.ACTION_DATA_ROAMING_SETTINGS
            ),
            ImproveItem(
                "Screen timeout",
                DeviceChecks.screenTimeoutLabel(context),
                "A shorter timeout is one of the biggest real savings.",
                Icons.Filled.Timer,
                Settings.ACTION_DISPLAY_SETTINGS
            ),
            ImproveItem(
                "Brightness",
                DeviceChecks.brightnessLabel(context),
                "Auto brightness adapts to light instead of staying bright.",
                Icons.Filled.Brightness6,
                Settings.ACTION_DISPLAY_SETTINGS
            ),
            ImproveItem(
                "Refresh rate",
                DeviceChecks.refreshRateLabel(context),
                "60 Hz uses less power than 90/120 Hz on most phones.",
                Icons.Filled.Speed,
                Settings.ACTION_DISPLAY_SETTINGS
            ),
            ImproveItem(
                "Dark theme",
                "Open display settings",
                "On OLED screens dark pixels use less power.",
                Icons.Filled.DarkMode,
                Settings.ACTION_DISPLAY_SETTINGS
            ),
            ImproveItem(
                "Wi-Fi",
                DeviceChecks.wifiLabel(context),
                "Turn Wi-Fi off when you are not using it for a long time.",
                Icons.Filled.Wifi,
                Settings.ACTION_WIFI_SETTINGS
            ),
            ImproveItem(
                "Bluetooth",
                DeviceChecks.bluetoothLabel(context),
                "Turn Bluetooth off when no device is connected.",
                Icons.Filled.Bluetooth,
                Settings.ACTION_BLUETOOTH_SETTINGS
            ),
            ImproveItem(
                "Location",
                DeviceChecks.locationLabel(context),
                "Battery-saving location mode uses less GPS power.",
                Icons.Filled.LocationOn,
                Settings.ACTION_LOCATION_SOURCE_SETTINGS
            ),
            ImproveItem(
                "Auto-sync",
                DeviceChecks.autoSyncLabel(context),
                "Less background sync means fewer wake-ups.",
                Icons.Filled.Sync,
                Settings.ACTION_SYNC_SETTINGS
            ),
            ImproveItem(
                "Background restriction (this app)",
                when {
                    DeviceChecks.isBackgroundRestricted(context) -> "Restricted"
                    DeviceChecks.isIgnoringBatteryOptimizations(context) ->
                        "Unrestricted"
                    else -> "Optimised (normal)"
                },
                "Battery-Rock itself should stay optimised; it needs no exemption.",
                Icons.Filled.BatteryChargingFull,
                Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS
            )
        )
    }

    LazyColumn(
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Every value below is read live from your phone. " +
                    "Tap Open to change it in system Settings — " +
                    "Battery-Rock never fakes a switch it cannot really control.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { refresh++ },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Refresh values")
            }
        }
        items(items) { item ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                ListItem(
                    headlineContent = { Text(item.title) },
                    supportingContent = {
                        Column {
                            Text(
                                item.value,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(item.description)
                        }
                    },
                    leadingContent = {
                        Icon(item.icon, contentDescription = null)
                    },
                    trailingContent = {
                        TextButton(
                            onClick = {
                                DeviceChecks.openSettings(context, item.settingsAction)
                            }
                        ) { Text("Open") }
                    }
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private data class AppUsage(
    val packageName: String,
    val label: String,
    val foregroundMs: Long,
    val lastUsedMs: Long,
    val sharePercent: Float
)

@Composable
private fun AppsScreen() {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val hasAccess = remember(refresh) { DeviceChecks.hasUsageAccess(context) }
    var apps by remember { mutableStateOf<List<AppUsage>?>(null) }

    LaunchedEffect(hasAccess, refresh) {
        if (!hasAccess) {
            apps = null
            return@LaunchedEffect
        }
        apps = withContext(Dispatchers.IO) { loadAppUsage(context) }
    }

    LazyColumn(
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Real foreground time today, from Android " +
                    "Usage Stats. Android does not give per-app mAh to apps, " +
                    "so no battery number is invented here.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!hasAccess) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Usage access is off",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Allow Battery-Rock in Usage access settings to see " +
                                "which apps you really used."
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                DeviceChecks.openSettings(
                                    context, Settings.ACTION_USAGE_ACCESS_SETTINGS
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Open Usage access settings") }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { refresh++ },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("I allowed it — check again") }
                    }
                }
            }
        } else {
            item {
                OutlinedButton(
                    onClick = { refresh++ },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text("Refresh")
                }
            }
            val currentApps = apps
            when {
                currentApps == null -> item {
                    Text("Loading real usage data…")
                }
                currentApps.isEmpty() -> item {
                    Text("No app usage recorded today.")
                }
                else -> items(currentApps) { app ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        ListItem(
                            headlineContent = { Text(app.label) },
                            supportingContent = {
                                Column {
                                    Text(
                                        "${formatDuration(app.foregroundMs)} today · " +
                                            "${"%.1f".format(app.sharePercent)}% of screen time\n" +
                                            "Last used ${formatTime(app.lastUsedMs)}"
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (app.sharePercent / 100f).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            },
                            trailingContent = {
                                TextButton(
                                    onClick = {
                                        DeviceChecks.openAppDetails(
                                            context, app.packageName
                                        )
                                    }
                                ) { Text("App info") }
                            }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun loadAppUsage(context: Context): List<AppUsage> {
    val manager = context.getSystemService(UsageStatsManager::class.java)
        ?: return emptyList()
    val end = System.currentTimeMillis()
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val stats = runCatching {
        manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
    }.getOrNull() ?: return emptyList()

    data class Aggregate(var foregroundMs: Long, var lastUsedMs: Long)

    val byPackage = mutableMapOf<String, Aggregate>()
    stats.forEach { stat ->
        if (stat.totalTimeInForeground <= 0) return@forEach
        val aggregate = byPackage.getOrPut(stat.packageName) { Aggregate(0L, 0L) }
        aggregate.foregroundMs += stat.totalTimeInForeground
        if (stat.lastTimeUsed > aggregate.lastUsedMs) {
            aggregate.lastUsedMs = stat.lastTimeUsed
        }
    }

    val total = byPackage.values.sumOf { it.foregroundMs }.coerceAtLeast(1L)
    val packageManager = context.packageManager
    return byPackage.entries
        .sortedByDescending { it.value.foregroundMs }
        .take(50)
        .map { (packageName, aggregate) ->
            val label = runCatching {
                val info = packageManager.getApplicationInfo(packageName, 0)
                packageManager.getApplicationLabel(info).toString()
            }.getOrDefault(packageName)
            AppUsage(
                packageName = packageName,
                label = label,
                foregroundMs = aggregate.foregroundMs,
                lastUsedMs = aggregate.lastUsedMs,
                sharePercent = aggregate.foregroundMs * 100f / total
            )
        }
}

private fun formatTime(timeMs: Long): String =
    if (timeMs <= 0) {
        "unknown"
    } else {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
            .format(Date(timeMs))
    }

@Composable
private fun HistoryScreen(prefs: Prefs, snapshot: BatterySnapshot) {
    var refresh by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val samples = remember(refresh, snapshot.levelPercent) { prefs.samples() }

    val drainPerHour = remember(samples) { ratePerHour(samples, charging = false) }
    val chargePerHour = remember(samples) { ratePerHour(samples, charging = true) }

    LazyColumn(
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Drain is measured from real samples recorded on this phone. " +
                    "Turn on monitoring, use the phone normally (or leave it " +
                    "overnight), then compare the rate before and after a change.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoCard(
                    "Drain (last 24 h)",
                    drainPerHour?.let { "${"%.1f".format(it)} %/hour" }
                        ?: "Not enough data yet",
                    Modifier.weight(1f)
                )
                InfoCard(
                    "Charging speed",
                    chargePerHour?.let { "+${"%.1f".format(it)} %/hour" }
                        ?: "Not enough data yet",
                    Modifier.weight(1f)
                )
            }
        }
        if (samples.size >= 2) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            "Battery level history",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(12.dp))
                        LevelChart(samples)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { refresh++ },
                    modifier = Modifier.weight(1f)
                ) { Text("Refresh") }
                OutlinedButton(
                    onClick = { confirmClear = true },
                    modifier = Modifier.weight(1f),
                    enabled = samples.isNotEmpty()
                ) { Text("Clear history") }
            }
        }
        if (samples.isEmpty()) {
            item {
                Text(
                    "No samples yet. Open Home and tap \"Record a sample now\", " +
                        "or turn on monitoring."
                )
            }
        } else {
            item { SectionTitle("Recorded samples (${samples.size})") }
            items(samples.asReversed().take(100)) { sample ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    ListItem(
                        headlineContent = { Text("${sample.levelPercent}%") },
                        supportingContent = {
                            val temp = sample.temperatureC
                                ?.let { " · ${"%.1f".format(it)} °C" } ?: ""
                            Text(
                                "${if (sample.charging) "Charging" else "Discharging"}$temp\n" +
                                    formatTime(sample.timeMs)
                            )
                        }
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear history?") },
            text = { Text("All recorded battery samples will be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    prefs.clearSamples()
                    confirmClear = false
                    refresh++
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Percent per hour from the first and last matching samples in the last
 * 24 hours. Returns null until there is at least one hour of real data,
 * instead of guessing.
 */
private fun ratePerHour(samples: List<BatterySample>, charging: Boolean): Float? {
    val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
    val matching = samples.filter { it.charging == charging && it.timeMs >= cutoff }
    if (matching.size < 2) return null
    val first = matching.first()
    val last = matching.last()
    val hours = (last.timeMs - first.timeMs) / 3_600_000f
    if (hours < 1f) return null
    val change = if (charging) {
        last.levelPercent - first.levelPercent
    } else {
        first.levelPercent - last.levelPercent
    }
    if (change <= 0) return null
    return change / hours
}

@Composable
private fun LevelChart(samples: List<BatterySample>) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        val minTime = samples.first().timeMs.toFloat()
        val maxTime = samples.last().timeMs.toFloat()
        val timeSpan = (maxTime - minTime).coerceAtLeast(1f)

        listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = size.height * (1f - fraction)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        var previous: Offset? = null
        samples.forEach { sample ->
            val x = (sample.timeMs - minTime) / timeSpan * size.width
            val y = size.height * (1f - sample.levelPercent / 100f)
            val point = Offset(x, y)
            previous?.let { drawLine(lineColor, it, point, strokeWidth = 3.dp.toPx()) }
            drawCircle(lineColor, radius = 3.dp.toPx(), center = point)
            previous = point
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("0%", style = MaterialTheme.typography.labelMedium)
        Text("100%", style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    prefs: Prefs,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColor: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var monitoring by remember { mutableStateOf(prefs.monitoring) }
    var chargeAlert by remember { mutableStateOf(prefs.chargeAlertEnabled) }
    var chargePercent by remember { mutableIntStateOf(prefs.chargeAlertPercent) }
    var tempAlert by remember { mutableStateOf(prefs.tempAlertEnabled) }
    var tempLimit by remember { mutableIntStateOf(prefs.tempAlertC) }
    var widgetStyle by remember { mutableStateOf(if (prefs.widgetStyle == "Green") "Colour" else prefs.widgetStyle) }
    var widgetStatus by remember { mutableStateOf(prefs.widgetShowStatus) }
    var widgetTemp by remember { mutableStateOf(prefs.widgetShowTemp) }
    var widgetVoltage by remember { mutableStateOf(prefs.widgetShowVoltage) }
    var widgetPower by remember { mutableStateOf(prefs.widgetShowPower) }
    var widgetTap by remember { mutableStateOf(prefs.widgetTapAction) }
    var widgetColor by remember { mutableStateOf(prefs.widgetColor) }
    var widgetOpacity by remember { mutableIntStateOf(prefs.widgetOpacity) }
    var widgetCorner by remember { mutableIntStateOf(prefs.widgetCorner) }
    var widgetTextSize by remember { mutableStateOf(prefs.widgetTextSize) }
    var widgetLayout by remember { mutableStateOf(prefs.widgetLayout) }
    var widgetVisual by remember { mutableStateOf(prefs.widgetVisual) }
    var widgetOrder by remember { mutableStateOf(prefs.widgetOrder) }
    var widgetHealth by remember { mutableStateOf(prefs.widgetShowHealth) }
    var widgetCurrent by remember { mutableStateOf(prefs.widgetShowCurrent) }
    var widgetCapacity by remember { mutableStateOf(prefs.widgetShowCapacity) }
    var hookJobs by remember { mutableStateOf(prefs.hookTelemetryJobs) }
    var hookAlarms by remember { mutableStateOf(prefs.hookTelemetryAlarms) }
    var hookWakelock by remember { mutableStateOf(prefs.hookWakelockCap) }

    val permissionLauncher = rememberNotificationPermissionLauncher {
        MonitorService.sync(context)
    }

    LazyColumn(
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionTitle("Appearance") }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(
                                    index = index,
                                    count = ThemeMode.entries.size
                                )
                            ) {
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Dynamic colour",
                        description = "Use colours from your wallpaper (Android 12+).",
                        checked = dynamicColor,
                        onCheckedChange = onDynamicColor
                    )
                }
            }
        }

        item { SectionTitle("Monitoring and alerts") }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    SwitchRow(
                        title = "Monitor battery",
                        description = "Live notification and real drain samples.",
                        checked = monitoring,
                        onCheckedChange = { value ->
                            monitoring = value
                            prefs.monitoring = value
                            if (value) permissionLauncher()
                            else MonitorService.sync(context)
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    SwitchRow(
                        title = "Charge alert",
                        description = "Notify when charging reaches the level below.",
                        checked = chargeAlert,
                        onCheckedChange = { value ->
                            chargeAlert = value
                            prefs.chargeAlertEnabled = value
                            if (value) permissionLauncher()
                            else MonitorService.sync(context)
                        }
                    )
                    Text(
                        "Alert at $chargePercent%",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Slider(
                        value = chargePercent.toFloat(),
                        onValueChange = { chargePercent = it.roundToInt() },
                        onValueChangeFinished = {
                            prefs.chargeAlertPercent = chargePercent
                        },
                        valueRange = 50f..100f,
                        steps = 9
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Temperature alert",
                        description = "Notify when the battery gets warm.",
                        checked = tempAlert,
                        onCheckedChange = { value ->
                            tempAlert = value
                            prefs.tempAlertEnabled = value
                            if (value) permissionLauncher()
                            else MonitorService.sync(context)
                        }
                    )
                    Text(
                        "Alert at $tempLimit °C",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Slider(
                        value = tempLimit.toFloat(),
                        onValueChange = { tempLimit = it.roundToInt() },
                        onValueChangeFinished = { prefs.tempAlertC = tempLimit },
                        valueRange = 35f..50f,
                        steps = 14
                    )
                }
            }
        }

        item { SectionTitle("Widget customisation") }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Add the widget by long-pressing your home screen, then choose " +
                            "Battery-Rock. Changes below update placed widgets immediately. " +
                            "The Refresh text on the widget updates it from the home screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Style", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Dark", "Light", "Colour", "Transparent")
                            .forEachIndexed { index, style ->
                                SegmentedButton(
                                    selected = widgetStyle == style,
                                    onClick = {
                                        widgetStyle = style
                                        prefs.widgetStyle = style
                                        BatteryWidgetProvider.updateAll(context)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index, 4)
                                ) { Text(style, maxLines = 1) }
                            }
                    }
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("Show status", "Charging or discharging.", widgetStatus) {
                        widgetStatus = it; prefs.widgetShowStatus = it
                        BatteryWidgetProvider.updateAll(context)
                    }
                    SwitchRow("Show temperature", "Real battery temperature.", widgetTemp) {
                        widgetTemp = it; prefs.widgetShowTemp = it
                        BatteryWidgetProvider.updateAll(context)
                    }
                    SwitchRow("Show voltage", "Real battery voltage.", widgetVoltage) {
                        widgetVoltage = it; prefs.widgetShowVoltage = it
                        BatteryWidgetProvider.updateAll(context)
                    }
                    SwitchRow("Show power", "Calculated watts, labelled in the app.", widgetPower) {
                        widgetPower = it; prefs.widgetShowPower = it
                        BatteryWidgetProvider.updateAll(context)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Tap widget to", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Open app", "Refresh", "Battery settings")
                            .forEachIndexed { index, action ->
                                SegmentedButton(
                                    selected = widgetTap == action,
                                    onClick = {
                                        widgetTap = action
                                        prefs.widgetTapAction = action
                                        BatteryWidgetProvider.updateAll(context)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index, 3)
                                ) { Text(action, maxLines = 1) }
                            }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text("Live preview", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    WidgetPreview(
                        style = widgetStyle, colorName = widgetColor,
                        opacity = widgetOpacity, corner = widgetCorner,
                        textSize = widgetTextSize, layout = widgetLayout,
                        visual = widgetVisual, order = widgetOrder,
                        showStatus = widgetStatus, showTemp = widgetTemp,
                        showVoltage = widgetVoltage, showPower = widgetPower,
                        showHealth = widgetHealth, showCurrent = widgetCurrent,
                        showCapacity = widgetCapacity
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Placed widget updates immediately when you change anything below. " +
                        "Resize it on the home screen by long-pressing it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text("Colour (use Style = Colour)", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    listOf(listOf("Green", "Blue", "Purple", "Orange"),
                        listOf("Pink", "Teal", "Black", "White")).forEach { rowColors ->
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            rowColors.forEachIndexed { index, name ->
                                SegmentedButton(selected = widgetColor == name,
                                    onClick = { widgetColor = name; prefs.widgetColor = name
                                        if (widgetStyle != "Colour") {
                                            widgetStyle = "Colour"; prefs.widgetStyle = "Colour"
                                        }
                                        BatteryWidgetProvider.updateAll(context) },
                                    shape = SegmentedButtonDefaults.itemShape(index, 4)
                                ) { Text(name, maxLines = 1) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text("Transparency: $widgetOpacity% solid", style = MaterialTheme.typography.bodyLarge)
                    Slider(value = widgetOpacity.toFloat(),
                        onValueChange = { widgetOpacity = it.roundToInt()
                            prefs.widgetOpacity = widgetOpacity
                            BatteryWidgetProvider.updateAll(context) },
                        valueRange = 10f..100f, steps = 17)
                    Text("Corner radius: $widgetCorner dp", style = MaterialTheme.typography.bodyLarge)
                    Slider(value = widgetCorner.toFloat(),
                        onValueChange = { widgetCorner = it.roundToInt()
                            prefs.widgetCorner = widgetCorner
                            BatteryWidgetProvider.updateAll(context) },
                        valueRange = 0f..40f, steps = 19)
                    Text("Layout / size style", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Compact", "Detailed", "Wide").forEachIndexed { index, name ->
                            SegmentedButton(selected = widgetLayout == name,
                                onClick = { widgetLayout = name; prefs.widgetLayout = name
                                    BatteryWidgetProvider.updateAll(context) },
                                shape = SegmentedButtonDefaults.itemShape(index, 3)
                            ) { Text(name, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Ring or bar", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Ring", "Bar", "None").forEachIndexed { index, name ->
                            SegmentedButton(selected = widgetVisual == name,
                                onClick = { widgetVisual = name; prefs.widgetVisual = name
                                    BatteryWidgetProvider.updateAll(context) },
                                shape = SegmentedButtonDefaults.itemShape(index, 3)
                            ) { Text(name, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Text size", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Small", "Medium", "Large", "Extra large")
                            .forEachIndexed { index, name ->
                            SegmentedButton(selected = widgetTextSize == name,
                                onClick = { widgetTextSize = name; prefs.widgetTextSize = name
                                    BatteryWidgetProvider.updateAll(context) },
                                shape = SegmentedButtonDefaults.itemShape(index, 4)
                            ) { Text(name, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Item order", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Status first", "Details first").forEachIndexed { index, name ->
                            SegmentedButton(selected = widgetOrder == name,
                                onClick = { widgetOrder = name; prefs.widgetOrder = name
                                    BatteryWidgetProvider.updateAll(context) },
                                shape = SegmentedButtonDefaults.itemShape(index, 2)
                            ) { Text(name, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("Show health", "Real Android health state.", widgetHealth) {
                        widgetHealth = it; prefs.widgetShowHealth = it
                        BatteryWidgetProvider.updateAll(context) }
                    SwitchRow("Show current", "Real mA when provided.", widgetCurrent) {
                        widgetCurrent = it; prefs.widgetShowCurrent = it
                        BatteryWidgetProvider.updateAll(context) }
                    SwitchRow("Show capacity left", "Real mAh remaining when provided.", widgetCapacity) {
                        widgetCapacity = it; prefs.widgetShowCapacity = it
                        BatteryWidgetProvider.updateAll(context) }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { BatteryWidgetProvider.updateAll(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Refresh widget now") }
                }
            }
        }

        item { SectionTitle("Root / LSPosed hooks") }
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Thermostat, contentDescription = null)
                        Spacer(Modifier.size(12.dp))
                        Column {
                            Text(
                                DeviceChecks.rootLabel(context),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (ModuleStatus.isModuleActive()) {
                                    "Hooks below apply to the LSPosed scope. " +
                                        "Restart the scoped apps (or reboot) after changing them."
                                } else {
                                    "Without root + LSPosed these switches do nothing. " +
                                        "Everything else in Battery-Rock works without root."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SwitchRow(
                        title = "Block telemetry jobs",
                        description = "Drops background jobs from telemetry packages " +
                            "(Oplus/Realme/OnePlus analytics). Update packages are never blocked.",
                        checked = hookJobs,
                        onCheckedChange = { value ->
                            hookJobs = value
                            prefs.hookTelemetryJobs = value
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Throttle telemetry alarms",
                        description = "Telemetry packages can wake the phone at most " +
                            "once every 30 minutes.",
                        checked = hookAlarms,
                        onCheckedChange = { value ->
                            hookAlarms = value
                            prefs.hookTelemetryAlarms = value
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SwitchRow(
                        title = "Cap telemetry wakelocks",
                        description = "Inside telemetry apps only, wakelocks longer " +
                            "than 10 minutes are capped at 10 minutes. SystemUI is never touched.",
                        checked = hookWakelock,
                        onCheckedChange = { value ->
                            hookWakelock = value
                            prefs.hookWakelockCap = value
                        }
                    )
                }
            }
        }

        item { SectionTitle("About") }
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surfaceVariant))
                    ).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primary) {
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(14.dp).size(34.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Battery-Rock", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Version ${BuildConfig.VERSION_NAME} · Made by Sayanth Rock",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(10.dp))
                    Text("Real battery data, honest Unknown values, no fake percentages " +
                        "and no dead buttons. Every option really works, or says clearly why Android blocks it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp)) {
                    listOf(
                        "Live level, health, temperature, voltage, current and power",
                        "Today drain, charging and most-used apps from real samples",
                        "Customisable home-screen widget",
                        "Optional LSPosed hooks, all off by default",
                        "Works without root; root only adds the hooks"
                    ).forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(10.dp))
                            Text(line, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(onClick = { runCatching { context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/SayanthRock"))) } },
                        modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Star, contentDescription = null)
                        Spacer(Modifier.size(8.dp)); Text("Follow SayanthRock on GitHub")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { runCatching { context.startActivity(
                        Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/SayanthRock/Battery-Rock"))) } },
                        modifier = Modifier.fillMaxWidth()) { Text("Battery-Rock on GitHub") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { runCatching { context.startActivity(
                        Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/SayanthRock/Battery-Rock/releases"))) } },
                        modifier = Modifier.fillMaxWidth()) { Text("Releases and updates") }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT,
                                "Battery-Rock — real battery info, no fake numbers: " +
                                "https://github.com/SayanthRock/Battery-Rock")
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share Battery-Rock")) }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.size(8.dp)); Text("Share Battery-Rock")
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Test build signed with a debug key. Phone test decides if it works.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}


@Composable
private fun WidgetPreview(
    style: String, colorName: String, opacity: Int, corner: Int,
    textSize: String, layout: String, visual: String, order: String,
    showStatus: Boolean, showTemp: Boolean, showVoltage: Boolean,
    showPower: Boolean, showHealth: Boolean, showCurrent: Boolean,
    showCapacity: Boolean
) {
    val context = LocalContext.current
    val snapshot = remember(style, colorName, opacity, corner, textSize, layout,
        visual, order, showStatus, showTemp, showVoltage, showPower,
        showHealth, showCurrent, showCapacity) { BatterySnapshot.read(context) }
    val base = when (style) {
        "Light" -> Color(0xFFF2F7F2); "Transparent" -> Color.Transparent
        "Dark" -> Color(0xFF14201A)
        else -> Color(BatteryWidgetProvider.colorFor(colorName))
    }
    val bg = if (style == "Transparent") base else base.copy(alpha = opacity / 100f)
    val fg = if (style == "Light" || (style == "Colour" && colorName == "White"))
        Color(0xFF171D17) else Color.White
    val scale = when (textSize) {
        "Small" -> 0.8f; "Large" -> 1.25f; "Extra large" -> 1.5f; else -> 1f
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 130.dp)
            .clip(RoundedCornerShape(corner.dp)).background(bg).padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (visual == "Ring" && layout != "Compact") {
                    Box(Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.fillMaxSize()) {
                            val stroke = 8.dp.toPx()
                            drawArc(fg.copy(alpha = 0.25f), -90f, 360f, false,
                                style = Stroke(stroke, cap = StrokeCap.Round))
                            drawArc(fg, -90f,
                                360f * (snapshot.levelPercent ?: 0) / 100f, false,
                                style = Stroke(stroke, cap = StrokeCap.Round))
                        }
                    }
                    Spacer(Modifier.size(10.dp))
                }
                Text(snapshot.levelPercent?.let { "$it%" } ?: "--%", color = fg,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = MaterialTheme.typography.headlineMedium.fontSize * scale)
            }
            if (visual == "Bar") {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (snapshot.levelPercent ?: 0) / 100f },
                    modifier = Modifier.fillMaxWidth().height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = fg, trackColor = fg.copy(alpha = 0.25f))
            }
            val status = listOfNotNull(
                if (showStatus) snapshot.statusLabel else null,
                if (showTemp) snapshot.temperatureC?.let { "${"%.1f".format(it)}°C" } else null
            ).joinToString(" · ")
            val details = if (layout == "Compact") "" else listOfNotNull(
                if (showVoltage) snapshot.voltageV?.let { "${"%.2f".format(it)} V" } else null,
                if (showPower) snapshot.wattage?.let { "${"%.1f".format(it)} W" } else null,
                if (showCurrent) snapshot.currentMa?.let { "$it mA" } else null,
                if (showHealth) "Health ${snapshot.healthLabel}" else null,
                if (showCapacity) snapshot.chargeCounterMah?.let { "$it mAh left" } else null,
                if (layout == "Wide") snapshot.powerSourceLabel else null
            ).joinToString(" · ")
            val lines = if (order == "Details first") listOf(details, status)
                else listOf(status, details)
            lines.filter { it.isNotEmpty() }.forEach {
                Spacer(Modifier.height(6.dp))
                Text(it, color = fg, style = MaterialTheme.typography.bodyMedium,
                    fontSize = MaterialTheme.typography.bodyMedium.fontSize * scale)
            }
            if (layout != "Compact") {
                Spacer(Modifier.height(6.dp))
                Text("Refresh ⟳", color = fg, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
