package dev.sayanthrock.batteryrock

import android.Manifest
import android.app.usage.UsageStatsManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import kotlin.math.abs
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
    var showSetup by remember { mutableStateOf(!prefs.setupDone) }
    var showSplash by remember { mutableStateOf(true) }
    var snapshot by remember { mutableStateOf(BatterySnapshot.read(context)) }

    // If monitoring/alerts were left on, restart the service when the
    // app is opened (Android may have killed it while away).
    LaunchedEffect(Unit) {
        if (prefs.monitoring || prefs.chargeAlertEnabled || prefs.tempAlertEnabled) {
            MonitorService.sync(context)
        }
    }

    // Re-read every second so precise decimals (81.01, 81.02...),
    // current and watts move live; battery broadcasts alone are rare.
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            snapshot = BatterySnapshot.read(context)
        }
    }
    // Live updates from Android's battery broadcast.
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                snapshot = BatterySnapshot.read(ctx)
            }
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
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
      Box(Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (showSetup) {
                SetupScreen(
                    prefs = prefs,
                    themeMode = themeMode,
                    onThemeMode = { themeMode = it; prefs.themeMode = it },
                    dynamicColor = dynamicColor,
                    onDynamicColor = { dynamicColor = it; prefs.dynamicColor = it },
                    onDone = { prefs.setupDone = true; showSetup = false }
                )
            } else BoxWithConstraints(Modifier.fillMaxSize()) {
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
                                    Tab.APPS -> AppsScreen(prefs, snapshot)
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
                                        },
                                        onOpenSetup = { showSetup = true }
                                    )
                                }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (showSplash) {
            SplashOverlay(reducedMotion = prefs.lockReducedMotion) { showSplash = false }
        }
      }
    }
}


/**
 * Premium opening animation: percentage counts 0 -> 100 quickly,
 * then the Battery-Rock logo appears, then it fades into setup
 * (first open) or Home. About 1.4s total, tap to skip, and
 * reduced-motion / animator-off shows it almost instantly.
 */
@Composable
private fun SplashOverlay(reducedMotion: Boolean, onDone: () -> Unit) {
    val context = LocalContext.current
    val animatorOff = remember {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val instant = reducedMotion || animatorOff
    var percent by remember { mutableIntStateOf(0) }
    var showLogo by remember { mutableStateOf(instant) }
    var fading by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (instant) {
            percent = 100
            kotlinx.coroutines.delay(250)
            onDone()
            return@LaunchedEffect
        }
        // 0 -> 100 in ~0.9s with ease-out steps.
        var p = 0
        while (p < 100) {
            p = minOf(100, p + when {
                p < 60 -> 6; p < 85 -> 4; else -> 2
            })
            percent = p
            kotlinx.coroutines.delay(38)
        }
        showLogo = true
        kotlinx.coroutines.delay(520)
        fading = true
        kotlinx.coroutines.delay(260)
        onDone()
    }
    val alpha by animateFloatAsState(if (fading) 0f else 1f, tween(260), label = "splashFade")
    val ringProgress by animateFloatAsState(percent / 100f, tween(120), label = "splashRing")
    val logoScale by animateFloatAsState(if (showLogo) 1f else 0.7f,
        tween(420, easing = FastOutSlowInEasing), label = "splashLogo")
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.background)))
            .clickable { onDone() }
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Canvas(Modifier.size(220.dp)) {
                    drawArc(trackColor, -90f, 360f, false,
                        style = Stroke(16f, cap = StrokeCap.Round))
                    drawArc(Color(0xFF2ECC71), -90f, ringProgress * 360f, false,
                        style = Stroke(16f, cap = StrokeCap.Round))
                }
                if (showLogo) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            scaleX = logoScale; scaleY = logoScale
                        }) {
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = "Battery-Rock",
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.primary)
                        Text("Battery-Rock", style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text("$percent%", style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(if (showLogo) "Real battery data. All free." else "Opening… tap to skip",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetupScreen(
    prefs: Prefs,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColor: (Boolean) -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var monitoring by remember { mutableStateOf(prefs.monitoring) }
    val notifAllowed = remember(refresh) { MonitorService.notificationsAllowed(context) }
    val usageAllowed = remember(refresh) { DeviceChecks.hasUsageAccess(context) }
    val permissionLauncher = rememberNotificationPermissionLauncher { refresh++; MonitorService.sync(context) }
    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Text("Welcome to Battery-Rock", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Set up in one screen. Everything can be changed later in Settings.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        OnboardingExtrasCard(prefs, BatterySnapshot.read(context))
        Spacer(Modifier.height(10.dp))
        PermissionsRequiredCard(prefs)
        Spacer(Modifier.height(10.dp))
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Notifications", fontWeight = FontWeight.SemiBold)
                        Text(if (notifAllowed) "Allowed" else "Not allowed — alerts cannot arrive",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!notifAllowed) Button(onClick = { permissionLauncher() }) { Text("Allow") }
                    else Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Usage access", fontWeight = FontWeight.SemiBold)
                        Text(if (usageAllowed) "Allowed" else "For today's most-used apps",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!usageAllowed) OutlinedButton(onClick = {
                        DeviceChecks.openSettings(context, Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    }) { Text("Open") } else Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                SwitchRow("Monitor battery", "Live notification and real drain samples.", monitoring) { value ->
                    monitoring = value; prefs.monitoring = value
                    if (value) permissionLauncher() else MonitorService.sync(context)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Home-screen widget", fontWeight = FontWeight.SemiBold)
                        Text("Battery at a glance, fully customisable in Settings.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = {
                        val manager = AppWidgetManager.getInstance(context)
                        val added = runCatching {
                            manager.isRequestPinAppWidgetSupported &&
                                manager.requestPinAppWidget(
                                    ComponentName(context, BatteryWidgetProvider::class.java), null, null)
                        }.getOrDefault(false)
                        if (!added) android.widget.Toast.makeText(context,
                            "Long-press your home screen, then choose Widgets → Battery-Rock",
                            android.widget.Toast.LENGTH_LONG).show()
                    }) { Text("Add") }
                }
                var soundsOn by remember { mutableStateOf(prefs.chargeSoundEnabled || prefs.unplugSoundEnabled) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Charger sounds", fontWeight = FontWeight.SemiBold)
                        Text("Sound on plug-in and unplug. Own audio in Settings.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { ChargeSound.play(context, charging = true) }) { Text("Preview") }
                    Switch(checked = soundsOn, onCheckedChange = { v ->
                        soundsOn = v; prefs.chargeSoundEnabled = v; prefs.unplugSoundEnabled = v
                    })
                }
                var levelAlertsOn by remember { mutableStateOf(prefs.lowAlertEnabled && prefs.fullAlertEnabled) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("20% / 100% alerts", fontWeight = FontWeight.SemiBold)
                        Text("Sound + notification. Thresholds and sounds in Settings.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = levelAlertsOn, onCheckedChange = { v ->
                        levelAlertsOn = v; prefs.lowAlertEnabled = v; prefs.fullAlertEnabled = v
                        MonitorService.sync(context)
                    })
                }
                TextButton(onClick = { refresh++ }) { Text("Check permissions again") }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Theme", fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            ThemeMode.entries.forEachIndexed { index, mode ->
                SegmentedButton(selected = themeMode == mode, onClick = { onThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(index, ThemeMode.entries.size)) {
                    Text(when (mode) { ThemeMode.SYSTEM -> "System"; ThemeMode.LIGHT -> "Light"; ThemeMode.DARK -> "Dark" })
                }
            }
        }
        SwitchRow("Dynamic colour", "Use colours from your wallpaper (Android 12+).", dynamicColor, onDynamicColor)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Skip") }
            Button(onClick = onDone, modifier = Modifier.weight(1f)) { Text("Continue") }
        }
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
                    BatteryRing(snapshot.levelPercent, prefs.batteryIconStyle, snapshot.isCharging)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        snapshot.statusLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        snapshot.chargerLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(14.dp))
                    TimeToFullPill(snapshot, prefs)
                    Spacer(Modifier.height(10.dp))
                    FastChargingChip(snapshot)
                }
            }
        }

        item { LiveMetricsCard(prefs, snapshot) }
        item { DetailsExtrasCard(prefs, snapshot) }
        item { TodayCard(prefs, snapshot) }
        item { TopAppsTodayCard(prefs, snapshot) }
        item { SectionTitle("Real battery data — tap any card") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Temperature",
                        formatTemp(prefs, snapshot.temperatureC),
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
                        fraction = snapshot.voltageV?.let {
                            it / if (it > 6f) 9.2f else 4.4f },
                        fractionLabel = snapshot.voltageV?.let {
                            val scaleMax = if (it > 6f) 9.2f else 4.4f
                            "${(it / scaleMax * 100).roundToInt()}% of a $scaleMax V scale (visual scale)"
                        },
                        detail = "Real cell voltage from the phone" +
                            (snapshot.packVoltageV?.let {
                                " (dual-cell pack ${"%.2f".format(it)} V)" } ?: "") +
                            ". Voltage rises while charging " +
                            "and falls as the battery empties."
                    )
                    InfoCard(
                        "Current",
                        snapshot.currentMa?.let { "$it mA" }
                            ?: if (snapshot.plugged != 0) "Measuring…"
                            else "Not provided",
                        Modifier.weight(1f),
                        fraction = snapshot.currentMa?.let { kotlin.math.abs(it) / 3000f },
                        fractionLabel = snapshot.currentMa?.let {
                            "${(kotlin.math.abs(it) / 3000f * 100).roundToInt()}% of a 3000 mA scale (visual scale)"
                        },
                        detail = "Real current: " +
                            (snapshot.currentSource ?: "measuring from the charge counter") +
                            ". Some phones report a bogus 1 mA while fast charging; " +
                            "Battery-Rock rejects that and measures the counter rate instead."
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoCard(
                        "Power (calculated)",
                        snapshot.wattage?.let { "${"%.1f".format(it)} W" }
                            ?: if (snapshot.plugged != 0) "Measuring…" else "Unknown",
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


/**
 * Time to full charge, shown clearly in the Home hero: big duration,
 * the clock time it should be ready by, and how much charge is left
 * to go. Uses Android's own estimate first; if Android gives none,
 * falls back to the charging speed measured from real samples on
 * this phone, labelled as measured. Never invented.
 */
@Composable
private fun TimeToFullPill(snapshot: BatterySnapshot, prefs: Prefs) {
    val level = snapshot.levelPercent
    val measuredRate = remember(prefs, level) {
        ratePerHour(prefs.samples(), charging = true)
    }
    val androidMs = snapshot.chargeTimeRemainingMs?.takeIf { snapshot.isCharging }
    val measuredMs = if (androidMs == null && snapshot.isCharging &&
        level != null && level in 0..99 && measuredRate != null && measuredRate > 0f
    ) {
        ((100 - level) / measuredRate * 3_600_000f).toLong()
    } else null
    val etaMs = androidMs ?: measuredMs
    val isFull = level != null && level >= 100 ||
        snapshot.statusLabel == "Full"

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Timer, contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    when {
                        isFull -> "Fully charged"
                        etaMs != null -> "Full charge in about ${formatDuration(etaMs)}"
                        snapshot.isCharging -> "Charging — time to full not known yet"
                        else -> "Plug in to see time to full charge"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                when {
                    isFull -> "Battery is at 100%. You can unplug the charger."
                    etaMs != null -> {
                        val readyAt = DateFormat.getTimeInstance(DateFormat.SHORT)
                            .format(Date(System.currentTimeMillis() + etaMs))
                        val left = level?.let { "${100 - it}% left to charge · " } ?: ""
                        // Time to 80% (battery-care target), from the
                        // same real rate: precise level + measured mA
                        // over calibrated full capacity, else samples.
                        val preciseNow = snapshot.precisePercent
                            ?: level?.toFloat() ?: 100f
                        val ratePctPerHour = snapshot.currentMa?.let { ma ->
                            snapshot.estimatedFullMah?.takeIf { it > 0 }
                                ?.let { full -> kotlin.math.abs(ma) * 100f / full }
                        } ?: measuredRate
                        val to80 = if (preciseNow < 80f &&
                            ratePctPerHour != null && ratePctPerHour > 0f) {
                            val mins80 = ((80f - preciseNow) / ratePctPerHour * 60f)
                                .toInt().coerceAtLeast(1)
                            " · 80% in about $mins80 min"
                        } else ""
                        left + "Ready by about $readyAt" + to80 + " · " +
                            if (androidMs != null) "Android estimate"
                            else "measured from charging on this phone"
                    }
                    snapshot.isCharging ->
                        "Android has not given an estimate yet. Keep charging and " +
                            "turn on monitoring so Battery-Rock can measure the speed."
                    else ->
                        "When charging starts, Battery-Rock shows how long until " +
                            "100% and the time it should be ready."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (level != null && (snapshot.isCharging || isFull)) {
                Spacer(Modifier.height(10.dp))
                val animated by animateFloatAsState(
                    level / 100f, tween(800, easing = FastOutSlowInEasing),
                    label = "timeToFullProgress"
                )
                LinearProgressIndicator(
                    progress = { animated },
                    modifier = Modifier.fillMaxWidth().height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Now $level%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Full 100%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}


/**
 * Fast-charging detection from real measured power only:
 * watts = real voltage x real current reported by Android.
 * Thresholds are shown to the user; nothing is guessed from the
 * charger name. If the phone does not report current, detection
 * honestly says so. Power at the battery naturally falls as the
 * battery fills and when the phone is warm.
 */
private fun chargingSpeedType(watts: Float): String = when {
    watts >= 25f -> "Super fast charging"
    watts >= 18f -> "Very fast charging"
    watts >= 10f -> "Fast charging"
    watts >= 5f -> "Normal charging"
    else -> "Slow charging"
}

@Composable
private fun FastChargingChip(snapshot: BatterySnapshot) {
    val watts = snapshot.wattage
    val charging = snapshot.isCharging && snapshot.statusLabel != "Full"
    val (title, subtitle) = when {
        snapshot.statusLabel == "Full" ->
            "Fully charged" to "Charging has finished."
        !charging ->
            "Not charging" to "Plug in a charger to detect charging speed."
        watts == null ->
            "Charging · measuring power…" to
                "The phone's current sensor is not giving a trustworthy " +
                "value right now, so Battery-Rock is measuring the real " +
                "rate from the charge counter. Keep charging for a " +
                "minute; no fake slow/0 W is shown."
        else ->
            "${chargingSpeedType(watts)} · ${"%.1f".format(watts)} W" to
                "Real power now: cell ${snapshot.voltageV?.let { "%.2f V".format(it) } ?: "?"}" +
                (snapshot.packVoltageV?.let { " (pack ${"%.2f".format(it)} V)" } ?: "") +
                " x " +
                "${snapshot.currentMa?.let { "${abs(it)} mA" } ?: "?"} · ${snapshot.powerSourceLabel}. " +
                "10 W+ is fast, 18 W+ very fast, 25 W+ super fast. " +
                (snapshot.taperNote ?: "Power falls near full and when warm.")
    }
    val isFast = charging && watts != null && watts >= 10f
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (isFast) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.BatteryChargingFull, contentDescription = null,
                    tint = if (isFast) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isFast) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isFast) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (charging && watts != null) {
                Spacer(Modifier.height(10.dp))
                val animated by animateFloatAsState(
                    (watts / 45f).coerceIn(0f, 1f),
                    tween(800, easing = FastOutSlowInEasing),
                    label = "fastChargePower"
                )
                LinearProgressIndicator(
                    progress = { animated },
                    color = if (isFast) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.primary,
                    trackColor = if (isFast)
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f)
                        else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0 W", style = MaterialTheme.typography.labelMedium,
                        color = if (isFast) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Fast 10 W · Super 25 W+",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFast) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("45 W", style = MaterialTheme.typography.labelMedium,
                        color = if (isFast) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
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
private fun TopAppsTodayCard(prefs: Prefs, snapshot: BatterySnapshot) {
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
                    Text(
                        appEstimateText(app, drainedTodayPercent(prefs.samples()),
                            estimatedFullMah(snapshot)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { (app.sharePercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)))
                    Spacer(Modifier.height(10.dp))
                }
            }
            if (hasAccess && !apps.isNullOrEmpty()) {
                Text("Estimates above are honest estimates only: Android does not provide " +
                    "exact per-app mAh to normal apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun BatteryRing(
    levelPercent: Int?, style: String = "Ring", charging: Boolean = false
) {
    val ringColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f)
    val context = LocalContext.current
    // Respect reduced motion (animator scale 0) and Battery Saver:
    // no flowing animation, percentage jumps straight to the real value.
    val reducedMotion = remember {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f
            ) == 0f
        }.getOrDefault(false) || DeviceChecks.isPowerSaveMode(context)
    }
    val levelDuration = if (reducedMotion) 0 else 900
    val animatedLevel by animateIntAsState(
        levelPercent ?: 0, tween(levelDuration, easing = FastOutSlowInEasing), label = "level"
    )
    val animatedFraction by animateFloatAsState(
        (levelPercent ?: 0).coerceIn(0, 100) / 100f,
        tween(levelDuration, easing = FastOutSlowInEasing), label = "ring"
    )
    // Flow direction: dots travel clockwise while charging (percentage
    // rising) and anti-clockwise while discharging (percentage falling).
    val flowTransition = rememberInfiniteTransition(label = "flow")
    val flowAngle by flowTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(if (charging) 2600 else 5200, easing = androidx.compose.animation.core.LinearEasing)
        ), label = "flowAngle"
    )
    if (style == "Bar" || style == "Percent" || style == "Bolt") {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (style == "Bolt") {
                    Icon(
                        Icons.Filled.BatteryChargingFull,
                        contentDescription = if (charging) "Charging" else "Battery",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    levelPercent?.let { "$animatedLevel%" } ?: "--%",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            if (style == "Bar") {
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { animatedFraction },
                    modifier = Modifier.fillMaxWidth(0.85f).height(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                )
            }
        }
        return
    }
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
            if (!reducedMotion && fraction > 0f) {
                val radius = (size.minDimension - stroke) / 2f
                val centre = center
                val direction = if (charging) 1f else -1f
                repeat(3) { i ->
                    val angleDeg = -90f + direction * flowAngle + i * 28f * direction
                    val within = ((angleDeg + 90f) % 360f + 360f) % 360f
                    if (within <= 360f * fraction) {
                        val rad = Math.toRadians(angleDeg.toDouble())
                        drawCircle(
                            color = ringColor.copy(alpha = 0.95f - i * 0.28f),
                            radius = stroke * (0.42f - i * 0.09f),
                            center = androidx.compose.ui.geometry.Offset(
                                centre.x + radius * kotlin.math.cos(rad).toFloat(),
                                centre.y + radius * kotlin.math.sin(rad).toFloat()
                            )
                        )
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            levelPercent?.let { "$animatedLevel%" } ?: "--%",
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
        Text(
            if (charging) "▲ charging" else "▼ discharging",
            style = MaterialTheme.typography.labelLarge,
            color = if (charging) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
        )
        }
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
    onReady: (Boolean) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> onReady(granted) }
    return {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onReady(true)
        }
    }
}

/**
 * Live notification status with Allow, Open settings and a real test
 * notification, so "notifications must work" can be proved on the
 * phone instead of assumed.
 */
@Composable
private fun NotificationStatusCard() {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    val allowed = remember(refresh) { MonitorService.notificationsAllowed(context) }
    val launcher = rememberNotificationPermissionLauncher { granted ->
        refresh++
        message = if (granted) {
            MonitorService.sync(context)
            "Notifications allowed. Tap Send test notification to check."
        } else {
            "Notifications are not allowed, so alerts cannot arrive. " +
                "Tap Open notification settings and allow Battery-Rock."
        }
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (allowed)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (allowed) "Notifications: Allowed"
                else "Notifications: Not allowed",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (allowed)
                    "Monitoring, charge alert and temperature alert can notify you."
                else
                    "Alerts cannot arrive until notifications are allowed for Battery-Rock.",
                style = MaterialTheme.typography.bodyMedium
            )
            message?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!allowed) {
                    Button(onClick = { launcher() }, modifier = Modifier.weight(1f)) {
                        Text("Allow")
                    }
                }
                OutlinedButton(
                    onClick = {
                        val sent = MonitorService.sendTestNotification(context)
                        refresh++
                        message = if (sent)
                            "Test notification sent. Check your notification shade."
                        else
                            "Test could not be sent: notifications are not allowed yet."
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Send test notification") }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Open notification settings") }
            TextButton(onClick = { refresh++ }) { Text("Check again") }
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


/** Real charge drained today from recorded samples (percentage points). */
private fun drainedTodayPercent(samples: List<BatterySample>, days: Int = 1): Float {
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(days - 1))
    }.timeInMillis
    var total = 0f
    for (i in 1 until samples.size) {
        val prev = samples[i - 1]; val cur = samples[i]
        if (cur.timeMs < start) continue
        val diff = cur.levelPercent - prev.levelPercent
        if (diff < 0 && !cur.charging) total += -diff
    }
    return total
}

/** Estimated full capacity mAh from live readings, or null. */
private fun estimatedFullMah(snapshot: BatterySnapshot): Int? {
    val counter = snapshot.chargeCounterMah ?: return null
    val level = snapshot.levelPercent ?: return null
    if (level <= 0) return null
    return (counter * 100f / level).roundToInt()
}

/**
 * Honest per-app estimate: Android does not give per-app mAh to
 * normal apps. Estimate = app share of today's foreground time x
 * real charge drained today (from samples). Labelled estimate.
 */
private fun appEstimateText(
    app: AppUsage, drainedToday: Float, fullMah: Int?, periodLabel: String = "today"
): String {
    if (drainedToday < 1f) {
        return "Battery estimate: needs at least 1% recorded drain $periodLabel " +
            "(keep monitoring on)."
    }
    val estPercent = drainedToday * app.sharePercent / 100f
    val mah = fullMah?.let { " · ≈ ${(estPercent * it / 100f).roundToInt()} mAh" } ?: ""
    return "Estimated battery ≈ ${"%.1f".format(estPercent)}%$mah " +
        "(estimate from screen-time share x ${"%.0f".format(drainedToday)}% drained $periodLabel; " +
        "Android gives no exact per-app mAh)"
}

/** Real screen-on time today from UsageEvents, or null. */
private fun screenOnTodayMs(context: Context): Long? {
    val manager = context.getSystemService(UsageStatsManager::class.java)
        ?: return null
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val now = System.currentTimeMillis()
    return runCatching {
        val events = manager.queryEvents(start, now)
        val event = android.app.usage.UsageEvents.Event()
        var onSince: Long? = null
        var total = 0L
        var sawAny = false
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                android.app.usage.UsageEvents.Event.SCREEN_INTERACTIVE -> {
                    sawAny = true
                    if (onSince == null) onSince = event.timeStamp
                }
                android.app.usage.UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                    sawAny = true
                    onSince?.let { total += event.timeStamp - it }
                    onSince = null
                }
            }
        }
        onSince?.let { total += now - it }
        if (sawAny) total else null
    }.getOrNull()
}

private data class AppUsage(
    val packageName: String,
    val label: String,
    val foregroundMs: Long,
    val lastUsedMs: Long,
    val sharePercent: Float
)


@Composable
private fun AppUsageGraphCard(apps: List<AppUsage>, prefs: Prefs, snapshot: BatterySnapshot, periodDays: Int) {
    val context = LocalContext.current
    val top = apps.take(8)
    val maxShare = top.maxOfOrNull { it.sharePercent }?.coerceAtLeast(1f) ?: 1f
    val drained = drainedTodayPercent(prefs.samples(), periodDays)
    val fullMah = estimatedFullMah(snapshot)
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Most used apps — ${if (periodDays == 1) "today" else "last 7 days"}",
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            top.forEach { app ->
                val icon = remember(app.packageName) {
                    runCatching {
                        val drawable = context.packageManager.getApplicationIcon(app.packageName)
                        val bitmap = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bitmap)
                        drawable.setBounds(0, 0, 96, 96); drawable.draw(canvas)
                        bitmap.asImageBitmap()
                    }.getOrNull()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) Image(icon, contentDescription = app.label, modifier = Modifier.size(36.dp))
                    else Icon(Icons.Filled.Apps, contentDescription = app.label, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(app.label, modifier = Modifier.weight(1f), maxLines = 1, fontWeight = FontWeight.Medium)
                            Text("${"%.1f".format(app.sharePercent)}%", fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(4.dp))
                        val animated by animateFloatAsState(app.sharePercent / maxShare,
                            tween(700, easing = FastOutSlowInEasing), label = "appBar")
                        LinearProgressIndicator(progress = { animated.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)))
                        val est = if (drained >= 1f) drained * app.sharePercent / 100f else null
                        Text(formatDuration(app.foregroundMs) + " screen time" +
                            (est?.let { " · estimated battery ≈ ${"%.1f".format(it)}%" +
                                (fullMah?.let { m -> " (≈ ${(it * m / 100f).roundToInt()} mAh)" } ?: "") } ?: " · battery estimate needs recorded drain"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text("Battery % is an estimate from screen-time share × recorded drain; Android gives no exact per-app mAh.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppsScreen(prefs: Prefs, snapshot: BatterySnapshot) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val hasAccess = remember(refresh) { DeviceChecks.hasUsageAccess(context) }
    var apps by remember { mutableStateOf<List<AppUsage>?>(null) }
    var periodDays by remember { mutableIntStateOf(1) }

    LaunchedEffect(hasAccess, refresh, periodDays) {
        if (!hasAccess) {
            apps = null
            return@LaunchedEffect
        }
        apps = withContext(Dispatchers.IO) { loadAppUsage(context, periodDays) }
    }

    LazyColumn(
        contentPadding = screenPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Real foreground time, from Android Usage Stats. " +
                    "Per-app battery % and mAh are honest estimates from " +
                    "screen-time share x real drained charge today; Android " +
                    "does not give exact per-app mAh to normal apps.",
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
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(1 to "Today", 7 to "7 days").forEachIndexed { index, (days, label) ->
                        SegmentedButton(selected = periodDays == days,
                            onClick = { periodDays = days },
                            shape = SegmentedButtonDefaults.itemShape(index, 2)) { Text(label) }
                    }
                }
            }
            val graphApps = apps
            if (!graphApps.isNullOrEmpty()) {
                item { UsageSummaryCard(prefs, graphApps.size, graphApps.firstOrNull()?.label) }
                item { AppUsageGraphCard(graphApps, prefs, snapshot, periodDays) }
            }
            item {
                val drained = drainedTodayPercent(prefs.samples(), periodDays)
                val fullMah = estimatedFullMah(snapshot)
                var screenOn by remember { mutableStateOf<Long?>(null) }
                LaunchedEffect(refresh) {
                    screenOn = withContext(Dispatchers.IO) { screenOnTodayMs(context) }
                }
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Screen-on time today",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            screenOn?.let { formatDuration(it) }
                                ?: "Not provided by Android on this phone",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Drained ${if (periodDays == 1) "today" else "in 7 days"} (recorded): ${"%.0f".format(drained)}%" +
                                (fullMah?.let { " · Estimated full capacity ≈ $it mAh" } ?: "") +
                                ". Screen-on time is from real screen interactive events.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            val currentApps = apps
            when {
                currentApps == null -> item {
                    Text("Loading real usage data…")
                }
                currentApps.isEmpty() -> item {
                    Text(if (periodDays == 1) "No app usage recorded today." else "No app usage recorded in 7 days.")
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
                                        "${formatDuration(app.foregroundMs)} ${if (periodDays == 1) "today" else "in 7 days"} · " +
                                            "${"%.1f".format(app.sharePercent)}% of screen time\n" +
                                            appEstimateText(
                                                app,
                                                drainedTodayPercent(prefs.samples(), periodDays),
                                                estimatedFullMah(snapshot),
                                                if (periodDays == 1) "today" else "in 7 days"
                                            ) + "\nLast used ${formatTime(app.lastUsedMs)}"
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

private fun loadAppUsage(context: Context, days: Int = 1): List<AppUsage> {
    val manager = context.getSystemService(UsageStatsManager::class.java)
        ?: return emptyList()
    val end = System.currentTimeMillis()
    val start = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, -(days - 1))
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
private fun ChargingSessionsCard(samples: List<BatterySample>) {
    val sessions = remember(samples) {
        val result = mutableListOf<List<BatterySample>>()
        var current = mutableListOf<BatterySample>()
        samples.forEach { smp ->
            if (smp.charging) current.add(smp)
            else if (current.isNotEmpty()) { result.add(current); current = mutableListOf() }
        }
        if (current.isNotEmpty()) result.add(current)
        result.reversed().take(20)
    }
    Card(shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Charging sessions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("From real recorded samples only. Watts shown only when the phone provided them; otherwise Unknown.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (sessions.isEmpty()) Text("No charging session recorded yet. Keep monitoring on and charge once.")
            sessions.forEach { session ->
                val first = session.first(); val last = session.last()
                val durationMs = (last.timeMs - first.timeMs).coerceAtLeast(0)
                val gained = last.levelPercent - first.levelPercent
                val speed = if (durationMs > 60_000) gained * 3_600_000f / durationMs else null
                val watts = session.mapNotNull { it.wattage }.takeIf { it.isNotEmpty() }?.average()
                Column {
                    Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        .format(Date(first.timeMs)), fontWeight = FontWeight.SemiBold)
                    Text("${first.levelPercent}% → ${last.levelPercent}% · ${formatDuration(durationMs)} · " +
                        "speed ${speed?.let { "%.1f%%/hour".format(it) } ?: "Unknown"} · " +
                        "power ${watts?.let { "%.1f W avg".format(it) } ?: "Unknown"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(prefs: Prefs, snapshot: BatterySnapshot) {
    var refresh by remember { mutableIntStateOf(0) }
    var confirmClear by remember { mutableStateOf(false) }
    val samples = remember(refresh, snapshot.levelPercent) { prefs.samples() }
    var rangeHours by remember { mutableIntStateOf(24) }
    var showTemperature by remember { mutableStateOf(false) }
    val chartSamples = remember(samples, rangeHours) {
        if (rangeHours == 0) samples
        else samples.filter {
            it.timeMs >= System.currentTimeMillis() - rangeHours * 3_600_000L
        }
    }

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
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            if (showTemperature) "Battery temperature history"
                            else "Battery level history",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tap or drag on the graph to see that moment. " +
                                "Green points were charging.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            listOf("Level %" to false, "Temperature" to true)
                                .forEachIndexed { index, (label, value) ->
                                    SegmentedButton(
                                        selected = showTemperature == value,
                                        onClick = { showTemperature = value },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index, count = 2
                                        )
                                    ) { Text(label) }
                                }
                        }
                        Spacer(Modifier.height(8.dp))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            listOf("24 hours" to 24, "7 days" to 168, "All" to 0)
                                .forEachIndexed { index, (label, value) ->
                                    SegmentedButton(
                                        selected = rangeHours == value,
                                        onClick = { rangeHours = value },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = index, count = 3
                                        )
                                    ) { Text(label) }
                                }
                        }
                        Spacer(Modifier.height(14.dp))
                        if (chartSamples.size >= 2) {
                            LevelChart(chartSamples, showTemperature)
                        } else {
                            Text(
                                "Not enough samples in this range yet. " +
                                    "Choose All, or keep monitoring on.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }
        item { HistoryExtrasCard(prefs, snapshot) }
        item { ChargingProfileCard(prefs, snapshot) }
        item { HealthGraphCard(samples, snapshot) }
        item { ChargingSessionsCard(samples) }
        if (samples.size >= 2) {
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text(
                            if (rangeHours == 24) "Battery usage — last 24 hours"
                            else "Battery usage — last 7 days",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Bars are real charge drained and charged in each " +
                                (if (rangeHours == 24) "hour." else "day.") +
                                " Tap a bar to see its numbers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        UsageChart(samples, hourly = rangeHours == 24)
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
            item { SectionTitle("History by day (${samples.size} samples)") }
            val byDay = samples.groupBy { sample ->
                Calendar.getInstance().apply {
                    timeInMillis = sample.timeMs
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            }.toSortedMap(reverseOrder())
            byDay.forEach { (dayStart, daySamples) ->
                item(key = "day-$dayStart") {
                    var used = 0; var charged = 0
                    for (i in 1 until daySamples.size) {
                        val diff = daySamples[i].levelPercent -
                            daySamples[i - 1].levelPercent
                        if (diff < 0 && !daySamples[i].charging) used += -diff
                        if (diff > 0 && daySamples[i].charging) charged += diff
                    }
                    val todayStart = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val dayLabel = when (dayStart) {
                        todayStart -> "Today"
                        todayStart - 86_400_000L -> "Yesterday"
                        else -> java.text.SimpleDateFormat(
                            "EEEE, d MMMM yyyy", java.util.Locale.getDefault()
                        ).format(Date(dayStart))
                    }
                    val dateText = java.text.SimpleDateFormat(
                        "d MMM yyyy", java.util.Locale.getDefault()
                    ).format(Date(dayStart))
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text("$dayLabel · $dateText",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(
                                "Used $used% · Charged +$charged% · " +
                                    "${daySamples.size} samples · " +
                                    "Lowest ${daySamples.minOf { it.levelPercent }}% · " +
                                    "Highest ${daySamples.maxOf { it.levelPercent }}%",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                items(daySamples.asReversed().take(50),
                    key = { "sample-${it.timeMs}" }) { sample ->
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
                                val time = DateFormat.getTimeInstance(DateFormat.SHORT)
                                    .format(Date(sample.timeMs))
                                Text(
                                    "${if (sample.charging) "Charging" else "Discharging"}$temp · $time"
                                )
                            }
                        )
                    }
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

/**
 * Newest-style interactive graph: smooth curved line, gradient area
 * fill, dashed grid, animated draw-in, charging points in a second
 * colour, and tap/drag scrubbing that shows the exact recorded
 * moment. Real samples only; temperature uses only samples that
 * actually recorded a temperature.
 */
@Composable
private fun LevelChart(samples: List<BatterySample>, showTemperature: Boolean) {
    val points = remember(samples, showTemperature) {
        if (showTemperature) samples.filter { it.temperatureC != null } else samples
    }
    if (points.size < 2) {
        Text(
            "No temperature was recorded in these samples yet.",
            style = MaterialTheme.typography.bodyLarge
        )
        return
    }
    var selected by remember(points, showTemperature) {
        mutableIntStateOf(points.lastIndex)
    }
    val safeSelected = selected.coerceIn(0, points.lastIndex)
    val chosen = points[safeSelected]

    var appeared by remember(points, showTemperature) { mutableStateOf(false) }
    LaunchedEffect(points, showTemperature) { appeared = true }
    val progress by animateFloatAsState(
        if (appeared) 1f else 0f,
        tween(900, easing = FastOutSlowInEasing), label = "chartDraw"
    )

    val lineColor = if (showTemperature) MaterialTheme.colorScheme.tertiary
        else MaterialTheme.colorScheme.primary
    val chargingColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val selectedColor = MaterialTheme.colorScheme.onSurface

    fun valueOf(sample: BatterySample): Float =
        if (showTemperature) sample.temperatureC ?: 0f
        else sample.levelPercent.toFloat()

    val values = points.map(::valueOf)
    val minValue = if (showTemperature) (values.min() - 2f).coerceAtLeast(0f) else 0f
    val maxValue = if (showTemperature) values.max() + 2f else 100f
    val valueSpan = (maxValue - minValue).coerceAtLeast(1f)

    // Selected-moment readout, always visible so the graph is readable
    // without guessing.
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    if (showTemperature)
                        "${"%.1f".format(chosen.temperatureC ?: 0f)} °C"
                    else "${chosen.levelPercent}%",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    if (chosen.charging) "Charging" else "Discharging",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    formatTime(chosen.timeMs),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (!showTemperature) {
                    chosen.temperatureC?.let {
                        Text("${"%.1f".format(it)} °C",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            "Lowest ${if (showTemperature) "%.1f °C".format(values.min())
                else "${values.min().roundToInt()}%"}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Highest ${if (showTemperature) "%.1f °C".format(values.max())
                else "${values.max().roundToInt()}%"}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "${points.size} samples",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    Spacer(Modifier.height(6.dp))

    Box(Modifier.fillMaxWidth().height(210.dp)) {
        // Y-axis labels
        Column(
            Modifier.fillMaxHeight().align(Alignment.CenterStart),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(1f, 0.75f, 0.5f, 0.25f, 0f).forEach { fraction ->
                val labelValue = minValue + valueSpan * fraction
                Text(
                    if (showTemperature) "${labelValue.roundToInt()}°"
                    else "${labelValue.roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(start = 38.dp)
                .pointerInput(points, showTemperature) {
                    fun selectAt(x: Float) {
                        val pad = 10.dp.toPx()
                        val fraction = ((x - pad) / (size.width - pad * 2))
                            .coerceIn(0f, 1f)
                        val minTime = points.first().timeMs.toFloat()
                        val span = (points.last().timeMs - minTime).coerceAtLeast(1f)
                        val targetTime = minTime + fraction * span
                        selected = points.indices.minByOrNull {
                            abs(points[it].timeMs - targetTime)
                        } ?: points.lastIndex
                    }
                    detectTapGestures { offset -> selectAt(offset.x) }
                }
                .pointerInput(points, showTemperature) {
                    fun selectAt(x: Float) {
                        val pad = 10.dp.toPx()
                        val fraction = ((x - pad) / (size.width - pad * 2))
                            .coerceIn(0f, 1f)
                        val minTime = points.first().timeMs.toFloat()
                        val span = (points.last().timeMs - minTime).coerceAtLeast(1f)
                        val targetTime = minTime + fraction * span
                        selected = points.indices.minByOrNull {
                            abs(points[it].timeMs - targetTime)
                        } ?: points.lastIndex
                    }
                    detectHorizontalDragGestures { change, _ ->
                        selectAt(change.position.x)
                        change.consume()
                    }
                }
        ) {
            val padX = 10.dp.toPx()
            val padY = 12.dp.toPx()
            val plotWidth = size.width - padX * 2
            val plotHeight = size.height - padY * 2
            val minTime = points.first().timeMs.toFloat()
            val timeSpan = (points.last().timeMs - minTime).coerceAtLeast(1f)

            fun pointFor(sample: BatterySample): Offset {
                val x = padX + (sample.timeMs - minTime) / timeSpan * plotWidth
                val y = padY + (1f - (valueOf(sample) - minValue) / valueSpan) * plotHeight
                return Offset(x, y)
            }
            val offsets = points.map(::pointFor)

            // Dashed grid
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                val y = padY + plotHeight * (1f - fraction)
                drawLine(
                    color = gridColor,
                    start = Offset(padX, y),
                    end = Offset(size.width - padX, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                )
            }

            // Smooth curved path (Catmull-Rom -> cubic Bezier)
            val linePath = Path().apply {
                moveTo(offsets.first().x, offsets.first().y)
                for (i in 0 until offsets.lastIndex) {
                    val p0 = offsets[(i - 1).coerceAtLeast(0)]
                    val p1 = offsets[i]
                    val p2 = offsets[i + 1]
                    val p3 = offsets[(i + 2).coerceAtMost(offsets.lastIndex)]
                    cubicTo(
                        p1.x + (p2.x - p0.x) / 6f, p1.y + (p2.y - p0.y) / 6f,
                        p2.x - (p3.x - p1.x) / 6f, p2.y - (p3.y - p1.y) / 6f,
                        p2.x, p2.y
                    )
                }
            }
            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(offsets.last().x, size.height - padY)
                lineTo(offsets.first().x, size.height - padY)
                close()
            }

            clipRect(right = size.width * progress) {
                drawPath(
                    areaPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.38f), lineColor.copy(alpha = 0.02f))
                    )
                )
                drawPath(
                    linePath,
                    brush = Brush.horizontalGradient(listOf(lineColor, chargingColor)),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
                // Charging points in green, others in line colour
                points.forEachIndexed { index, sample ->
                    if (points.size <= 60 || index % (points.size / 60 + 1) == 0) {
                        drawCircle(
                            color = if (sample.charging) chargingColor else lineColor,
                            radius = 3.dp.toPx(),
                            center = offsets[index]
                        )
                    }
                }
            }

            // Selected marker
            val chosenOffset = offsets[safeSelected]
            drawLine(
                color = selectedColor.copy(alpha = 0.45f),
                start = Offset(chosenOffset.x, padY),
                end = Offset(chosenOffset.x, size.height - padY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )
            drawCircle(Color.White, radius = 8.dp.toPx(), center = chosenOffset)
            drawCircle(
                if (chosen.charging) chargingColor else lineColor,
                radius = 5.5.dp.toPx(), center = chosenOffset
            )
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 38.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(formatTime(points.first().timeMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(formatTime(points.last().timeMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


/**
 * Battery usage bars for the last 24 hours (hourly) or 7 days
 * (daily), computed only from recorded real samples: each level
 * drop while discharging counts as drained, each rise while
 * charging counts as charged, in the bucket it happened.
 */
@Composable
private fun UsageChart(samples: List<BatterySample>, hourly: Boolean) {
    val bucketCount = if (hourly) 24 else 7
    val bucketMs = if (hourly) 3_600_000L else 86_400_000L
    val now = System.currentTimeMillis()
    val start = now - bucketCount * bucketMs
    val drained = remember(samples, hourly) { FloatArray(bucketCount) }
    val charged = remember(samples, hourly) { FloatArray(bucketCount) }
    remember(samples, hourly) {
        drained.fill(0f); charged.fill(0f)
        for (i in 1 until samples.size) {
            val prev = samples[i - 1]; val cur = samples[i]
            if (cur.timeMs < start) continue
            val index = ((cur.timeMs - start) / bucketMs).toInt()
                .coerceIn(0, bucketCount - 1)
            val diff = cur.levelPercent - prev.levelPercent
            if (diff < 0 && !cur.charging) drained[index] += -diff
            if (diff > 0 && cur.charging) charged[index] += diff
        }
        true
    }
    var selected by remember(samples, hourly) { mutableIntStateOf(bucketCount - 1) }
    val maxValue = maxOf(drained.max(), charged.max(), 1f)
    val totalDrained = drained.sum()
    val totalCharged = charged.sum()

    fun bucketLabel(index: Int): String {
        val time = start + index * bucketMs
        return if (hourly) {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))
        } else {
            java.text.SimpleDateFormat("EEE d MMM", java.util.Locale.getDefault())
                .format(Date(time))
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                bucketLabel(selected),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Used ${"%.0f".format(drained[selected])}% · " +
                    "Charged +${"%.0f".format(charged[selected])}%",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                "Total in period: used ${"%.0f".format(totalDrained)}% · " +
                    "charged +${"%.0f".format(totalCharged)}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
    Spacer(Modifier.height(12.dp))

    var appeared by remember(samples, hourly) { mutableStateOf(false) }
    LaunchedEffect(samples, hourly) { appeared = true }
    val progress by animateFloatAsState(
        if (appeared) 1f else 0f,
        tween(800, easing = FastOutSlowInEasing), label = "usageBars"
    )
    val drainColor = MaterialTheme.colorScheme.primary
    val chargeColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
    val selectedColor = MaterialTheme.colorScheme.onSurface

    Canvas(
        Modifier.fillMaxWidth().height(180.dp)
            .pointerInput(samples, hourly) {
                detectTapGestures { offset ->
                    selected = (offset.x / size.width * bucketCount).toInt()
                        .coerceIn(0, bucketCount - 1)
                }
            }
            .pointerInput(samples, hourly) {
                detectHorizontalDragGestures { change, _ ->
                    selected = (change.position.x / size.width * bucketCount).toInt()
                        .coerceIn(0, bucketCount - 1)
                    change.consume()
                }
            }
    ) {
        val padY = 10.dp.toPx()
        val plotHeight = size.height - padY * 2
        listOf(0f, 0.5f, 1f).forEach { fraction ->
            val y = padY + plotHeight * (1f - fraction)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
        }
        val slot = size.width / bucketCount
        val barWidth = (slot * 0.34f).coerceAtLeast(3.dp.toPx())
        for (i in 0 until bucketCount) {
            val centerX = slot * i + slot / 2f
            if (i == selected) {
                drawLine(selectedColor.copy(alpha = 0.4f),
                    Offset(centerX, padY), Offset(centerX, size.height - padY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
            }
            val drainH = plotHeight * (drained[i] / maxValue) * progress
            val chargeH = plotHeight * (charged[i] / maxValue) * progress
            if (drainH > 0f) {
                drawRoundRect(
                    color = drainColor,
                    topLeft = Offset(centerX - barWidth - 1.dp.toPx(),
                        size.height - padY - drainH),
                    size = androidx.compose.ui.geometry.Size(barWidth, drainH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        barWidth / 2f, barWidth / 2f)
                )
            }
            if (chargeH > 0f) {
                drawRoundRect(
                    color = chargeColor,
                    topLeft = Offset(centerX + 1.dp.toPx(),
                        size.height - padY - chargeH),
                    size = androidx.compose.ui.geometry.Size(barWidth, chargeH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        barWidth / 2f, barWidth / 2f)
                )
            }
            if (drainH == 0f && chargeH == 0f) {
                drawCircle(gridColor, radius = 2.dp.toPx(),
                    center = Offset(centerX, size.height - padY))
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(bucketLabel(0), style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "■ Used   ■ Charged",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("Now", style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (totalDrained == 0f && totalCharged == 0f) {
        Spacer(Modifier.height(6.dp))
        Text(
            "No level change recorded in this period yet. Keep monitoring " +
                "on and use the phone normally; bars will appear from real samples.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


/** Smooth in-app preview of the widget animation style. The placed
 *  widget moves in frames (Android limit); this preview is continuous. */
@Composable
private fun WidgetAnimPreview(style: String) {
    val transition = rememberInfiniteTransition(label = "widgetAnimPreview")
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(2800, easing = androidx.compose.animation.core.LinearEasing),
            RepeatMode.Restart),
        label = "widgetPhase")
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(120.dp)) {
            val cx = size.width / 2; val cy = size.height / 2
            val r = size.minDimension / 2 - 14f
            val level = 72f
            when (style) {
                "Pulse" -> {
                    for (i in 0 until 2) {
                        val p = (phase + i / 2f) % 1f
                        drawCircle(accent.copy(alpha = (1f - p) * 0.6f),
                            radius = r * (0.72f + 0.34f * p),
                            center = Offset(cx, cy),
                            style = Stroke(4f))
                    }
                    drawArc(track, -90f, 360f, false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                        style = Stroke(10f, cap = StrokeCap.Round))
                    drawArc(accent, -90f, level * 3.6f, false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                        style = Stroke(10f, cap = StrokeCap.Round))
                }
                "Wave" -> {
                    drawCircle(track, r + 4f, Offset(cx, cy))
                    val fillTop = cy + r - 2f * r * level / 100f
                    val wave = Path().apply {
                        moveTo(cx - r - 4f, size.height)
                        var x = cx - r - 4f
                        while (x <= cx + r + 4f) {
                            lineTo(x, fillTop + 7f * kotlin.math.sin(
                                x / 22f + phase * 2f * Math.PI.toFloat()))
                            x += 5f
                        }
                        lineTo(cx + r + 4f, size.height); close()
                    }
                    val circle = Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(
                            cx - r - 4f, cy - r - 4f, cx + r + 4f, cy + r + 4f))
                    }
                    clipPath(circle) { drawPath(wave, accent.copy(alpha = 0.85f)) }
                    drawCircle(accent, r + 4f, Offset(cx, cy), style = Stroke(3f))
                }
                "Orbit" -> {
                    drawArc(track, -90f, 360f, false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                        style = Stroke(10f, cap = StrokeCap.Round))
                    drawArc(accent, -90f, level * 3.6f, false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                        style = Stroke(10f, cap = StrokeCap.Round))
                    for (i in 0 until 12) {
                        val a = Math.toRadians(-90.0 + phase * 360f - i * 8f)
                        drawCircle(accent.copy(alpha = 1f - i / 12f),
                            radius = 8f - i * 0.5f,
                            center = Offset(
                                cx + (r * kotlin.math.cos(a)).toFloat(),
                                cy + (r * kotlin.math.sin(a)).toFloat()))
                    }
                }
                else -> { // Glow
                    val glow = 0.35f + 0.3f * kotlin.math.sin(
                        phase * 2f * Math.PI.toFloat())
                    for (i in 3 downTo 1) {
                        drawArc(accent.copy(alpha = glow / (i + 1)), -90f, level * 3.6f, false,
                            topLeft = Offset(cx - r, cy - r),
                            size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                            style = Stroke(10f + i * 8f, cap = StrokeCap.Round))
                    }
                    drawArc(track, -90f, 360f, false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                        style = Stroke(10f, cap = StrokeCap.Round))
                    drawArc(accent, -90f, level * 3.6f, false,
                        topLeft = Offset(cx - r, cy - r),
                        size = androidx.compose.ui.geometry.Size(2 * r, 2 * r),
                        style = Stroke(10f, cap = StrokeCap.Round))
                }
            }
        }
    }
}

/** Built-in preset chips: tap to hear the sound and set it. Selecting a
 *  preset replaces any custom audio for that event. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SoundPresetRow(
    charging: Boolean,
    selectedId: String,
    customActive: Boolean,
    onSelect: (ChargeSound.SoundPreset) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChargeSound.presets.forEach { preset ->
            FilterChip(
                selected = !customActive && preset.id == selectedId,
                onClick = { onSelect(preset) },
                label = { Text(preset.name(charging)) }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChargerSoundCard(prefs: Prefs) {
    val context = LocalContext.current
    var chargeOn by remember { mutableStateOf(prefs.chargeSoundEnabled) }
    var unplugOn by remember { mutableStateOf(prefs.unplugSoundEnabled) }
    var volume by remember { mutableIntStateOf(prefs.soundVolume) }
    var chargeName by remember { mutableStateOf(prefs.chargeSoundName) }
    var unplugName by remember { mutableStateOf(prefs.unplugSoundName) }
    var chargePreset by remember { mutableStateOf(prefs.chargeSoundPreset) }
    var unplugPreset by remember { mutableStateOf(prefs.unplugSoundPreset) }
    fun pickName(uri: android.net.Uri): String {
        var name = "My audio"
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && c.moveToFirst()) name = c.getString(i) ?: name
            }
        }
        return name
    }
    val chargePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            prefs.chargeSoundUri = uri.toString(); chargeName = pickName(uri); prefs.chargeSoundName = chargeName
        }
    }
    val unplugPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            prefs.unplugSoundUri = uri.toString(); unplugName = pickName(uri); prefs.unplugSoundName = unplugName
        }
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Plays on real charger connect / disconnect, even when the app is closed. " +
                "Tap a built-in sound to hear it and set it — charging and unplug are separate.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SwitchRow(
                "Charging sound",
                chargeName ?: "${ChargeSound.preset(chargePreset).name(true)} (built-in)",
                chargeOn
            ) {
                chargeOn = it; prefs.chargeSoundEnabled = it
            }
            SoundPresetRow(charging = true, selectedId = chargePreset, customActive = chargeName != null) { preset ->
                chargePreset = preset.id; prefs.chargeSoundPreset = preset.id
                prefs.chargeSoundUri = null; prefs.chargeSoundName = null; chargeName = null
                ChargeSound.playPreset(context, charging = true, presetId = preset.id)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ChargeSound.play(context, charging = true) }, modifier = Modifier.weight(1f)) { Text("Preview") }
                OutlinedButton(onClick = { chargePicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) { Text("My audio") }
                if (chargeName != null || chargePreset != "aurora") OutlinedButton(onClick = {
                    prefs.chargeSoundUri = null; prefs.chargeSoundName = null; chargeName = null
                    chargePreset = "aurora"; prefs.chargeSoundPreset = "aurora"
                }, modifier = Modifier.weight(1f)) { Text("Default") }
            }
            SwitchRow(
                "Unplug sound",
                unplugName ?: "${ChargeSound.preset(unplugPreset).name(false)} (built-in)",
                unplugOn
            ) {
                unplugOn = it; prefs.unplugSoundEnabled = it
            }
            SoundPresetRow(charging = false, selectedId = unplugPreset, customActive = unplugName != null) { preset ->
                unplugPreset = preset.id; prefs.unplugSoundPreset = preset.id
                prefs.unplugSoundUri = null; prefs.unplugSoundName = null; unplugName = null
                ChargeSound.playPreset(context, charging = false, presetId = preset.id)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ChargeSound.play(context, charging = false) }, modifier = Modifier.weight(1f)) { Text("Preview") }
                OutlinedButton(onClick = { unplugPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) { Text("My audio") }
                if (unplugName != null || unplugPreset != "aurora") OutlinedButton(onClick = {
                    prefs.unplugSoundUri = null; prefs.unplugSoundName = null; unplugName = null
                    unplugPreset = "aurora"; prefs.unplugSoundPreset = "aurora"
                }, modifier = Modifier.weight(1f)) { Text("Default") }
            }
            Text("Volume $volume%", style = MaterialTheme.typography.bodyLarge)
            Slider(value = volume.toFloat(), onValueChange = { volume = it.roundToInt() },
                onValueChangeFinished = {
                    prefs.soundVolume = volume
                    if (volume > 0) ChargeSound.play(context, charging = true)
                },
                valueRange = 0f..100f, steps = 19)
            var voiceOn by remember { mutableStateOf(prefs.voiceAlertEnabled) }
            var voiceLang by remember { mutableStateOf(prefs.voiceAlertLanguage) }
            SwitchRow(
                "Voice alert",
                "Phone speaks on charger connect/unplug and at low/full alerts.",
                voiceOn
            ) {
                voiceOn = it; prefs.voiceAlertEnabled = it
                if (it) VoiceAlert.speakEvent(context, VoiceAlert.Event.TEST)
            }
            if (voiceOn) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceAlert.languages.forEach { language ->
                        FilterChip(
                            selected = voiceLang == language,
                            onClick = {
                                voiceLang = language; prefs.voiceAlertLanguage = language
                                VoiceAlert.speakEvent(context, VoiceAlert.Event.TEST)
                            },
                            label = { Text(language) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { VoiceAlert.speakEvent(context, VoiceAlert.Event.TEST) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Test voice") }
                Text(
                    "Uses your phone's text-to-speech voice. If that language voice is not " +
                        "installed on the phone, the default voice speaks instead.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}


@Composable
private fun LevelAlertCard(prefs: Prefs) {
    val context = LocalContext.current
    var lowOn by remember { mutableStateOf(prefs.lowAlertEnabled) }
    var fullOn by remember { mutableStateOf(prefs.fullAlertEnabled) }
    var lowPercent by remember { mutableIntStateOf(prefs.lowAlertPercent) }
    var fullPercent by remember { mutableIntStateOf(prefs.fullAlertPercent) }
    var lowName by remember { mutableStateOf(prefs.lowSoundName) }
    var fullName by remember { mutableStateOf(prefs.fullSoundName) }
    fun pickName(uri: android.net.Uri): String {
        var name = "My audio"
        runCatching { context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) name = c.getString(i) ?: name } }
        return name
    }
    val lowPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            prefs.lowSoundUri = uri.toString(); lowName = pickName(uri); prefs.lowSoundName = lowName } }
    val fullPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            prefs.fullSoundUri = uri.toString(); fullName = pickName(uri); prefs.fullSoundName = fullName } }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Sound + notification at your levels. Volume follows Charger sounds volume.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SwitchRow("Low battery alert", lowName ?: "Default falling tone", lowOn) {
                lowOn = it; prefs.lowAlertEnabled = it; MonitorService.sync(context) }
            Text("Alert at $lowPercent%", style = MaterialTheme.typography.bodyLarge)
            Slider(value = lowPercent.toFloat(), onValueChange = { lowPercent = it.roundToInt() },
                onValueChangeFinished = { prefs.lowAlertPercent = lowPercent },
                valueRange = 5f..50f, steps = 44)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ChargeSound.playAlert(context, full = false) }, modifier = Modifier.weight(1f)) { Text("Preview") }
                OutlinedButton(onClick = { lowPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) { Text("My audio") }
                if (lowName != null) OutlinedButton(onClick = { prefs.lowSoundUri = null; prefs.lowSoundName = null; lowName = null },
                    modifier = Modifier.weight(1f)) { Text("Default") }
            }
            SwitchRow("Full battery alert", fullName ?: "Default rising tone", fullOn) {
                fullOn = it; prefs.fullAlertEnabled = it; MonitorService.sync(context) }
            Text("Alert at $fullPercent%", style = MaterialTheme.typography.bodyLarge)
            Slider(value = fullPercent.toFloat(), onValueChange = { fullPercent = it.roundToInt() },
                onValueChangeFinished = { prefs.fullAlertPercent = fullPercent },
                valueRange = 50f..100f, steps = 49)
            var nightOn by remember { mutableStateOf(prefs.nightReminderEnabled) }
            var nightPercent by remember { mutableIntStateOf(prefs.nightReminderPercent) }
            var nightStart by remember { mutableIntStateOf(prefs.nightStartHour) }
            var nightEnd by remember { mutableIntStateOf(prefs.nightEndHour) }
            SwitchRow("Night charge-stop reminder",
                "At night, sound + notification at your % so you can unplug (default 80%).",
                nightOn) { nightOn = it; prefs.nightReminderEnabled = it; MonitorService.sync(context) }
            Text("Night reminder at $nightPercent%", style = MaterialTheme.typography.bodyLarge)
            Slider(value = nightPercent.toFloat(), onValueChange = { nightPercent = it.roundToInt() },
                onValueChangeFinished = { prefs.nightReminderPercent = nightPercent },
                valueRange = 50f..100f, steps = 49)
            Text("Night from $nightStart:00 to $nightEnd:00", style = MaterialTheme.typography.bodyLarge)
            Slider(value = nightStart.toFloat(), onValueChange = { nightStart = it.roundToInt() },
                onValueChangeFinished = { prefs.nightStartHour = nightStart },
                valueRange = 18f..23f, steps = 4)
            Slider(value = nightEnd.toFloat(), onValueChange = { nightEnd = it.roundToInt() },
                onValueChangeFinished = { prefs.nightEndHour = nightEnd },
                valueRange = 4f..10f, steps = 5)
            var badChargerOn by remember { mutableStateOf(prefs.badChargerEnabled) }
            SwitchRow("Bad / slow charger warning",
                "Warns with sound + notification if real charging power stays under 5 W (not near full).",
                badChargerOn) { badChargerOn = it; prefs.badChargerEnabled = it; MonitorService.sync(context) }
            Text("High temperature alert is in Monitoring and alerts above (real temperature, default 42°C).",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { ChargeSound.playAlert(context, full = true) }, modifier = Modifier.weight(1f)) { Text("Preview") }
                OutlinedButton(onClick = { fullPicker.launch(arrayOf("audio/*")) }, modifier = Modifier.weight(1f)) { Text("My audio") }
                if (fullName != null) OutlinedButton(onClick = { prefs.fullSoundUri = null; prefs.fullSoundName = null; fullName = null },
                    modifier = Modifier.weight(1f)) { Text("Default") }
            }
        }
    }
}

@Composable
private fun LockScreenCard(prefs: Prefs) {
    val context = LocalContext.current
    var on by remember { mutableStateOf(prefs.lockScreenAnimEnabled) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SwitchRow("Charging screen", "Large animated percentage over the lock screen when plugged in.", on) {
                on = it; prefs.lockScreenAnimEnabled = it }
            var lockStyle by remember { mutableStateOf(prefs.lockStyle) }
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Ring", "Wave", "Minimal").forEachIndexed { index, name ->
                    SegmentedButton(selected = lockStyle == name,
                        onClick = { lockStyle = name; prefs.lockStyle = name },
                        shape = SegmentedButtonDefaults.itemShape(index, 3)
                    ) { Text(name, maxLines = 1) }
                }
            }
            var lockReduced by remember { mutableStateOf(prefs.lockReducedMotion) }
            SwitchRow("Reduced motion", "No count-up animation on the charging screen.",
                lockReduced) { lockReduced = it; prefs.lockReducedMotion = it }
            Text("Honest Android limit: no app can replace the real lock screen. " +
                "Battery-Rock shows its charging screen over it. On Android 14+, " +
                "if it does not appear, allow full-screen notifications for Battery-Rock below.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = {
                runCatching {
                    context.startActivity(Intent(
                        android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                        android.net.Uri.parse("package:" + context.packageName)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }.onFailure {
                    DeviceChecks.openSettings(context, android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Allow full-screen notifications") }
            OutlinedButton(onClick = { ChargingScreen.show(context) },
                modifier = Modifier.fillMaxWidth()) { Text("Preview charging screen") }
        }
    }
}

@Composable
private fun HealthGraphCard(samples: List<BatterySample>, snapshot: BatterySnapshot) {
    val days = (6 downTo 0).map { offset ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -offset)
        }
        val start = cal.timeInMillis; val end = start + 86_400_000L
        val day = samples.filter { it.timeMs in start until end }
        val temps = day.mapNotNull { it.temperatureC }
        val caps = day.mapNotNull { smp ->
            smp.chargeCounterMah?.takeIf { smp.levelPercent > 0 }
                ?.let { it * 100f / smp.levelPercent }
        }
        Triple(
            java.text.SimpleDateFormat("EEE", java.util.Locale.getDefault()).format(Date(start)),
            if (temps.isEmpty()) null else temps.average().toFloat(),
            if (caps.isEmpty()) null else caps.max()
        ) to day.mapNotNull { it.cycleCount }.maxOrNull()
    }
    val maxTemp = days.mapNotNull { it.first.second }.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    val maxCap = days.mapNotNull { it.first.third }.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    Card(shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Battery health — last 7 days", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Real recorded data only. Unknown means Android/your samples did not provide it that day — never invented. " +
                "Capacity is estimated from remaining mAh ÷ level. Charge cycles: " +
                (snapshot.cycleCount?.toString() ?: "Unknown (phone does not provide it)"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            days.forEach { (triple, cycles) ->
                val (label, temp, cap) = triple
                Column {
                    Row {
                        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Text("Temp ${temp?.let { "%.1f°C".format(it) } ?: "Unknown"} · " +
                            "Capacity ${cap?.let { "≈ ${it.roundToInt()} mAh" } ?: "Unknown"} · " +
                            "Cycles ${cycles?.toString() ?: "Unknown"}",
                            style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { ((temp ?: 0f) / maxTemp).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)))
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(progress = { ((cap ?: 0f) / maxCap).coerceIn(0f, 1f) },
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)))
                }
            }
            Text("Top bar each day: average temperature. Bottom bar: estimated full capacity.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Store a sampled copy of a picked widget image. Keeping the original
 *  full-size photo and decoding it for every widget frame caused
 *  background OOM crashes on real phones. */
private fun saveSampledWidgetImage(
    context: Context, uri: Uri, dest: java.io.File, maxDim: Int
): Boolean = runCatching {
    val bounds = android.graphics.BitmapFactory.Options()
        .apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        android.graphics.BitmapFactory.decodeStream(it, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDim ||
        bounds.outHeight / (sample * 2) >= maxDim
    ) sample *= 2
    val bitmap = context.contentResolver.openInputStream(uri)?.use {
        android.graphics.BitmapFactory.decodeStream(
            it, null,
            android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
        )
    } ?: return@runCatching false
    dest.outputStream().use {
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it)
    }
    true
}.getOrDefault(false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    prefs: Prefs,
    themeMode: ThemeMode,
    onThemeMode: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColor: (Boolean) -> Unit,
    onOpenSetup: () -> Unit = {}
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
    var widgetEta by remember { mutableStateOf(prefs.widgetShowEta) }
    var widgetFast by remember { mutableStateOf(prefs.widgetShowFast) }
    var widgetGraph by remember { mutableStateOf(prefs.widgetShowGraph) }
    var widgetAnim by remember { mutableStateOf(prefs.widgetAnimStyle) }
    var widgetAnimSpeed by remember { mutableStateOf(prefs.widgetAnimSpeed) }
    var widgetAnimChargingOnly by remember { mutableStateOf(prefs.widgetAnimChargingOnly) }
    var widgetGradient by remember { mutableStateOf(prefs.widgetGradient) }
    var widgetBgImage by remember { mutableStateOf(prefs.widgetBgImage) }
    var widgetBgRefresh by remember { mutableIntStateOf(0) }
    var widgetBgZoom by remember { mutableIntStateOf(prefs.widgetBgZoom) }
    var widgetBgX by remember { mutableIntStateOf(prefs.widgetBgX) }
    var widgetBgY by remember { mutableIntStateOf(prefs.widgetBgY) }
    var widgetUpdatedAt by remember { mutableStateOf<String?>(null) }
    fun widgetChanged() {
        BatteryWidgetProvider.updateAll(context)
        widgetUpdatedAt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.MEDIUM)
            .format(java.util.Date())
    }
    var widgetPreset by remember { mutableStateOf(prefs.widgetDesignPreset) }
    var widgetFullPreset by remember { mutableStateOf(prefs.widgetFullPreset) }
    var widgetPresetImageAlpha by remember { mutableIntStateOf(prefs.widgetPresetImageAlpha) }
    var widgetVideoOn by remember { mutableStateOf(prefs.widgetVideoEnabled) }
    var widgetVideoLoop by remember { mutableStateOf(prefs.widgetVideoLoop) }
    var widgetVideoSpeed by remember { mutableStateOf(prefs.widgetVideoSpeed) }
    var widgetTrimStart by remember { mutableIntStateOf(0) }
    var widgetTrimEnd by remember { mutableIntStateOf(100) }
    var widgetIconColor by remember { mutableStateOf(prefs.widgetIconColor) }
    var widgetIconSize by remember { mutableIntStateOf(prefs.widgetIconSize) }
    var widgetIconPhoto by remember { mutableStateOf(prefs.widgetIconPhoto) }
    var widgetIconZoom by remember { mutableIntStateOf(prefs.widgetIconZoom) }
    var widgetIconCorner by remember { mutableIntStateOf(prefs.widgetIconCorner) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val widgetVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val retriever = android.media.MediaMetadataRetriever()
                        retriever.setDataSource(context, uri)
                        val durationMs = retriever.extractMetadata(
                            android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                        if (durationMs > 30_000L) { retriever.release(); return@runCatching false }
                        val startMs = durationMs * widgetTrimStart / 100
                        val endMs = (durationMs * widgetTrimEnd / 100).coerceAtLeast(startMs + 500)
                        val dir = java.io.File(context.filesDir, "widget_frames").apply { mkdirs() }
                        dir.listFiles()?.forEach { it.delete() }
                        var count = 0
                        for (i in 0 until 12) {
                            val tMs = startMs + (endMs - startMs) * i / 11
                            val frame = retriever.getFrameAtTime(tMs * 1000,
                                android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: continue
                            val scaled = android.graphics.Bitmap.createScaledBitmap(
                                frame, 600, (600f * frame.height / frame.width).toInt().coerceIn(200, 600), true)
                            java.io.File(dir, "frame_$count.jpg").outputStream().use {
                                scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, it)
                            }
                            count++
                        }
                        retriever.release()
                        if (count == 0) return@runCatching false
                        prefs.widgetVideoFrames = count
                        prefs.widgetVideoFrame = 0
                        true
                    }.getOrDefault(false)
                }
                if (ok) {
                    widgetVideoOn = true; prefs.widgetVideoEnabled = true; widgetChanged()
                    android.widget.Toast.makeText(context,
                        "Widget video frames ready. Animated frames, not smooth video.",
                        android.widget.Toast.LENGTH_LONG).show()
                } else {
                    android.widget.Toast.makeText(context,
                        "Video not added: choose a video up to 30 seconds.",
                        android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }
    val widgetIconLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val copied = saveSampledWidgetImage(
                context, uri, BatteryWidgetProvider.iconPhotoFile(context), 512)
            if (copied) { widgetIconPhoto = true; prefs.widgetIconPhoto = true; widgetChanged() }
        }
    }
    val widgetImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val copied = saveSampledWidgetImage(
                context, uri, BatteryWidgetProvider.bgImageFile(context), 1024)
            if (copied) {
                widgetBgImage = true
                prefs.widgetBgImage = true
                widgetBgRefresh++
                widgetChanged()
            }
        }
    }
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
        item { SectionTitle("Setup") }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Permissions, widget and theme in one screen.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = onOpenSetup, modifier = Modifier.fillMaxWidth()) { Text("Open setup") }
                }
            }
        }

        item { SectionTitle("Permissions check") }
        item {
            var permRefresh by remember { mutableIntStateOf(0) }
            val notifOk = remember(permRefresh) { MonitorService.notificationsAllowed(context) }
            val usageOk = remember(permRefresh) { DeviceChecks.hasUsageAccess(context) }
            val overlayOk = remember(permRefresh) { Settings.canDrawOverlays(context) }
            val battOptOk = remember(permRefresh) {
                DeviceChecks.isIgnoringBatteryOptimizations(context) }
            Card(colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(DeviceChecks.brandFamily() + " · " +
                        Build.MANUFACTURER + " " + Build.MODEL,
                        fontWeight = FontWeight.SemiBold)
                    Text(DeviceChecks.brandGuidance(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Only permissions Battery-Rock actually uses. " +
                        "Photo/video/sound pickers need no storage permission. " +
                        "Alerts are event-driven, so no exact-alarm permission is needed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    @Composable
                    fun PermRow(title: String, ok: Boolean, action: () -> Unit) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(title, fontWeight = FontWeight.SemiBold)
                                Text(if (ok) "Allowed ✓" else "Not allowed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = action) {
                                Text(if (ok) "Open" else "Allow") }
                        }
                    }
                    PermRow("Notifications (alerts + status icon)", notifOk) {
                        if (!notifOk) permissionLauncher()
                        else DeviceChecks.openSettings(context,
                            Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    }
                    PermRow("Usage access (most-used apps)", usageOk) {
                        DeviceChecks.openSettings(context,
                            Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    }
                    PermRow("Display over other apps (overlay pill)", overlayOk) {
                        runCatching { context.startActivity(Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + context.packageName))) }
                    }
                    PermRow("Battery optimisation off (background alerts)", battOptOk) {
                        runCatching { context.startActivity(Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:" + context.packageName))) }
                            .onFailure { DeviceChecks.openSettings(context,
                                Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("realme/OPPO autostart", fontWeight = FontWeight.SemiBold)
                            Text("ColorOS may stop background alerts. Allow autostart " +
                                "for Battery-Rock, and set its battery use to unrestricted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = {
                            val opened = listOf(
                                "com.coloros.safecenter" to
                                    "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                                "com.oplus.safecenter" to
                                    "com.oplus.safecenter.permission.startup.StartupAppListActivity",
                                "com.coloros.safecenter" to
                                    "com.coloros.safecenter.startupapp.StartupAppListActivity"
                            ).any { (pkg, cls) -> runCatching {
                                context.startActivity(Intent().setClassName(pkg, cls)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
                            }.getOrDefault(false) }
                            if (!opened) DeviceChecks.openSettings(context,
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                        }) { Text("Open") }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Home-screen widget", fontWeight = FontWeight.SemiBold)
                            Text("Pin request, or long-press home screen → Widgets.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = {
                            val manager = AppWidgetManager.getInstance(context)
                            val added = runCatching {
                                manager.isRequestPinAppWidgetSupported &&
                                    manager.requestPinAppWidget(ComponentName(
                                        context, BatteryWidgetProvider::class.java),
                                        null, null)
                            }.getOrDefault(false)
                            if (!added) android.widget.Toast.makeText(context,
                                "Long-press your home screen, then Widgets → Battery-Rock",
                                android.widget.Toast.LENGTH_LONG).show()
                        }) { Text("Add") }
                    }
                    TextButton(onClick = { permRefresh++ }) {
                        Text("Check permissions again") }
                }
            }
        }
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

        item { SectionTitle("General") }
        item { GeneralExtrasCard(prefs) }
        item { SectionTitle("Alerts") }
        item { AlertsExtrasCard(prefs) }
        item { SectionTitle("Charging screen design") }
        item { DesignExtrasCard(prefs) }
        item { ChargerDiagnosticsCard(prefs) }
        item { SectionTitle("Monitoring and alerts") }
        item { NotificationStatusCard() }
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

        item { SectionTitle("Charger sounds") }
        item { ChargerSoundCard(prefs) }
        item { SectionTitle("20% / 100% alerts") }
        item { LevelAlertCard(prefs) }
        item { SectionTitle("Charging lock screen") }
        item { LockScreenCard(prefs) }
        item { SectionTitle("Battery icon style") }
        item {
            var iconStyle by remember { mutableStateOf(prefs.batteryIconStyle) }
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Choose how the battery icon looks in Battery-Rock Home " +
                            "and the widget.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Ring", "Bar", "Bolt", "Percent")
                            .forEachIndexed { index, name ->
                                SegmentedButton(
                                    selected = iconStyle == name,
                                    onClick = {
                                        iconStyle = name
                                        prefs.batteryIconStyle = name
                                        prefs.widgetVisual = when (name) {
                                            "Bar" -> "Bar"
                                            "Percent" -> "None"
                                            else -> "Ring"
                                        }
                                        widgetChanged()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index, 4)
                                ) { Text(name, maxLines = 1) }
                            }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Honest limit: without root, Android does not let any " +
                            "app change the system status-bar battery icon. " +
                            "With root/LSPosed a SystemUI hook could, but " +
                            "Use the Status bar battery icon section below for the " +
                            "notification-icon and overlay routes instead.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            DeviceChecks.openSettings(
                                context, Settings.ACTION_BATTERY_SAVER_SETTINGS
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Open system battery settings") }
                }
            }
        }

        item { SectionTitle("Status bar battery icon") }
        item {
            var stStyle by remember { mutableStateOf(prefs.statusStyle) }
            var stColor by remember { mutableStateOf(prefs.statusColor) }
            var stSize by remember { mutableIntStateOf(prefs.statusSize) }
            var stPercent by remember { mutableStateOf(prefs.statusShowPercent) }
            var stAnim by remember { mutableStateOf(prefs.statusChargingAnim) }
            var stNotif by remember { mutableStateOf(prefs.statusNotifIcon) }
            val snap = remember { BatterySnapshot.read(context) }
            fun stChanged() { MonitorService.sync(context) }
            Card(colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Honest limit: without root, Android does not let any app " +
                        "replace or remove the phone's own status-bar battery icon. " +
                        "The overlay pill was removed because on real phones it " +
                        "looked like a grey box beside the system icon instead of " +
                        "replacing it. The notification icon below is OFF by default " +
                        "and is a separate icon beside the system one. A SystemUI/LSPosed hook " +
                        "is not included because it can break calls and notifications " +
                        "on some ROMs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    // Live preview on a fake status bar strip
                    Box(Modifier.fillMaxWidth()
                        .background(androidx.compose.ui.graphics.Color.Black,
                            RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Row(Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("9:41", color = androidx.compose.ui.graphics.Color.White)
                            Image(
                                bitmap = remember(stStyle, stColor, stPercent, stAnim) {
                                    StatusIcon.render(stStyle, stColor,
                                        snap.levelPercent ?: 72, snap.isCharging,
                                        stPercent, stAnim, 1, 288, 96)
                                }.asImageBitmap(),
                                contentDescription = "Battery icon preview",
                                modifier = Modifier.height((28 * stSize / 100).dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Style", style = MaterialTheme.typography.titleMedium)
                    StatusIcon.STYLES.chunked(3).forEach { row ->
                        Spacer(Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { index, name ->
                                SegmentedButton(
                                    selected = stStyle == name,
                                    onClick = { stStyle = name; prefs.statusStyle = name; stChanged() },
                                    shape = SegmentedButtonDefaults.itemShape(index, row.size)
                                ) { Text(name, maxLines = 1) }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Colour", style = MaterialTheme.typography.titleMedium)
                    StatusIcon.COLORS.chunked(4).forEach { row ->
                        Spacer(Modifier.height(6.dp))
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { index, name ->
                                SegmentedButton(
                                    selected = stColor == name,
                                    onClick = { stColor = name; prefs.statusColor = name; stChanged() },
                                    shape = SegmentedButtonDefaults.itemShape(index, row.size)
                                ) { Text(name, maxLines = 1) }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Size $stSize%", style = MaterialTheme.typography.bodyLarge)
                    Slider(value = stSize.toFloat(),
                        onValueChange = { stSize = it.roundToInt() },
                        onValueChangeFinished = { prefs.statusSize = stSize; stChanged() },
                        valueRange = 60f..160f, steps = 9)
                    SwitchRow("Show percentage", "Percentage inside/next to the icon.",
                        stPercent) { stPercent = it; prefs.statusShowPercent = it; stChanged() }
                    SwitchRow("Charging animation", "Bolt/fill animates while charging.",
                        stAnim) { stAnim = it; prefs.statusChargingAnim = it; stChanged() }
                    SwitchRow("Separate icon in status bar (notification icon)",
                        "OFF by default. This is a separate icon beside the system battery icon — it cannot replace it. Needs notifications allowed.",
                        stNotif) {
                        stNotif = it; prefs.statusNotifIcon = it
                        if (it) permissionLauncher() else stChanged()
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Tip: many realme/OPPO/OnePlus phones can hide the system " +
                            "battery percentage or icon in Settings → Notifications & " +
                            "status bar (or Battery). That is the only clean way to " +
                            "hide the system one without root.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = {
                        val candidates = listOf(
                            Intent().setClassName("com.android.settings",
                                "com.android.settings.Settings\$StatusBarSettingsActivity"),
                            Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS),
                            Intent(Settings.ACTION_SETTINGS)
                        )
                        val opened = candidates.any { candidate ->
                            runCatching {
                                candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(candidate); true
                            }.getOrDefault(false)
                        }
                        if (!opened) runCatching {
                            context.startActivity(Intent(Settings.ACTION_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text("Open system status bar / battery settings")
                    }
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
                                        widgetChanged()
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index, 4)
                                ) { Text(style, maxLines = 1) }
                            }
                    }
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("Show status", "Charging or discharging.", widgetStatus) {
                        widgetStatus = it; prefs.widgetShowStatus = it
                        widgetChanged()
                    }
                    SwitchRow("Show temperature", "Real battery temperature.", widgetTemp) {
                        widgetTemp = it; prefs.widgetShowTemp = it
                        widgetChanged()
                    }
                    SwitchRow("Show voltage", "Real battery voltage.", widgetVoltage) {
                        widgetVoltage = it; prefs.widgetShowVoltage = it
                        widgetChanged()
                    }
                    SwitchRow("Show power", "Calculated watts, labelled in the app.", widgetPower) {
                        widgetPower = it; prefs.widgetShowPower = it
                        widgetChanged()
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
                                        widgetChanged()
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
                        showCapacity = widgetCapacity,
                        showEta = widgetEta, showFast = widgetFast,
                        gradient = widgetGradient,
                        bgImage = widgetBgImage, bgRefresh = widgetBgRefresh,
                        bgZoom = widgetBgZoom, bgX = widgetBgX, bgY = widgetBgY,
                        preset = widgetPreset,
                        presetImageAlpha = widgetPresetImageAlpha
                    )
                    Spacer(Modifier.height(8.dp))
                    val placed = BatteryWidgetProvider.placedCount(context)
                    Text(
                        (if (placed == 0)
                            "No widget placed yet — long-press home screen → Widgets → Battery-Rock. Preview above is live. "
                        else "$placed widget(s) on home screen — every change below updates it immediately. ") +
                        (widgetUpdatedAt?.let { "Last updated $it ✓ " } ?: "") +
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
                                        widgetChanged() },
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
                            widgetChanged() },
                        valueRange = 10f..100f, steps = 17)
                    Text("Corner radius: $widgetCorner dp", style = MaterialTheme.typography.bodyLarge)
                    Slider(value = widgetCorner.toFloat(),
                        onValueChange = { widgetCorner = it.roundToInt()
                            prefs.widgetCorner = widgetCorner
                            widgetChanged() },
                        valueRange = 0f..40f, steps = 19)
                    Text("Layout / size style", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("Compact", "Detailed", "Wide").forEachIndexed { index, name ->
                            SegmentedButton(selected = widgetLayout == name,
                                onClick = { widgetLayout = name; prefs.widgetLayout = name
                                    widgetChanged() },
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
                                    widgetChanged() },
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
                                    widgetChanged() },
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
                                    widgetChanged() },
                                shape = SegmentedButtonDefaults.itemShape(index, 2)
                            ) { Text(name, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("Show health", "Real Android health state.", widgetHealth) {
                        widgetHealth = it; prefs.widgetShowHealth = it
                        widgetChanged() }
                    SwitchRow("Show current", "Real mA when provided.", widgetCurrent) {
                        widgetCurrent = it; prefs.widgetShowCurrent = it
                        widgetChanged() }
                    SwitchRow("Show capacity left", "Real mAh remaining when provided.", widgetCapacity) {
                        widgetCapacity = it; prefs.widgetShowCapacity = it
                        widgetChanged() }
                    SwitchRow("Show time to full", "Full in how long, and ready-by time, while charging.", widgetEta) {
                        widgetEta = it; prefs.widgetShowEta = it
                        widgetChanged() }
                    SwitchRow("Show fast charging", "Real watts and fast/super-fast type while charging.", widgetFast) {
                        widgetFast = it; prefs.widgetShowFast = it
                        widgetChanged() }
                    SwitchRow("Live graph in widget",
                        "Last 24 hours battery level from real samples. Green = charging, amber = using. Needs monitoring samples; make the widget tall enough.",
                        widgetGraph) {
                        widgetGraph = it; prefs.widgetShowGraph = it
                        widgetChanged() }
                    Spacer(Modifier.height(8.dp))
                    Text("Widget animation", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Beautiful moving ring on the placed widget. Android widgets cannot " +
                            "animate smoothly like an app, so it moves in gentle frames and " +
                            "pauses when the screen is off or reduced motion is on.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("None", "Pulse", "Wave", "Orbit", "Glow").forEach { style ->
                            FilterChip(
                                selected = widgetAnim == style,
                                onClick = {
                                    widgetAnim = style; prefs.widgetAnimStyle = style
                                    widgetChanged()
                                },
                                label = { Text(style) }
                            )
                        }
                    }
                    if (widgetAnim != "None") {
                        Spacer(Modifier.height(8.dp))
                        WidgetAnimPreview(widgetAnim)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Slow", "Normal", "Fast").forEach { speed ->
                                FilterChip(
                                    selected = widgetAnimSpeed == speed,
                                    onClick = {
                                        widgetAnimSpeed = speed; prefs.widgetAnimSpeed = speed
                                        widgetChanged()
                                    },
                                    label = { Text("$speed speed") }
                                )
                            }
                        }
                        SwitchRow("Animate only while charging",
                            "Saves battery: animation rests when unplugged.",
                            widgetAnimChargingOnly) {
                            widgetAnimChargingOnly = it; prefs.widgetAnimChargingOnly = it
                            widgetChanged() }
                    }
                    SwitchRow("Gradient background", "Two-tone background instead of flat colour.", widgetGradient) {
                        widgetGradient = it; prefs.widgetGradient = it
                        widgetChanged() }
                    Spacer(Modifier.height(12.dp))
                    Text("Background image", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (widgetBgImage)
                            "Your photo is the widget background. Transparency slider controls how see-through it is. Style = Transparent with no photo makes the widget fully transparent."
                        else
                            "Choose a photo for the widget background, or use Style = Transparent above for a fully transparent widget.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { widgetImageLauncher.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (widgetBgImage) "Change image" else "Choose image") }
                        if (widgetBgImage) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        BatteryWidgetProvider.bgImageFile(context).delete()
                                    }
                                    widgetBgImage = false
                                    prefs.widgetBgImage = false
                                    widgetBgRefresh++
                                    widgetChanged()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Remove image") }
                        }
                    }
                    if (widgetBgImage) {
                        Spacer(Modifier.height(8.dp))
                        Text("Photo zoom (crop): $widgetBgZoom%",
                            style = MaterialTheme.typography.bodyLarge)
                        Slider(value = widgetBgZoom.toFloat(),
                            onValueChange = { widgetBgZoom = it.roundToInt()
                                prefs.widgetBgZoom = widgetBgZoom
                                widgetChanged() },
                            valueRange = 100f..300f, steps = 19)
                        Text("Photo left / right: $widgetBgX",
                            style = MaterialTheme.typography.bodyLarge)
                        Slider(value = widgetBgX.toFloat(),
                            onValueChange = { widgetBgX = it.roundToInt()
                                prefs.widgetBgX = widgetBgX
                                widgetChanged() },
                            valueRange = -50f..50f, steps = 19)
                        Text("Photo up / down: $widgetBgY",
                            style = MaterialTheme.typography.bodyLarge)
                        Slider(value = widgetBgY.toFloat(),
                            onValueChange = { widgetBgY = it.roundToInt()
                                prefs.widgetBgY = widgetBgY
                                widgetChanged() },
                            valueRange = -50f..50f, steps = 19)
                        Text(
                            "Corner radius slider above controls how curved " +
                                "the photo corners are. Preview updates live.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { widgetChanged() },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Refresh widget now") }

                    Spacer(Modifier.height(16.dp))
                    Text("Preset widgets (ready-made, one tap)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tap a preset to apply the whole widget design at once. " +
                            "Your own background image is kept and shows inside the preset — " +
                            "change it any time below. Every custom option after that still works " +
                            "and updates the preview and placed widget immediately.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    // name, gradient, layout, visual, anim, graph, corner, opacity, text, iconColour
                    val fullPresets = listOf(
                        listOf("Aurora Ring", "Aurora", "Detailed", "Ring", "Pulse", "graph", "28", "100", "Medium", "Auto"),
                        listOf("Sunset Photo", "Sunset", "Detailed", "Ring", "Glow", "nograph", "32", "100", "Large", "Orange"),
                        listOf("Ocean Graph", "Ocean", "Wide", "Bar", "None", "graph", "24", "100", "Medium", "Teal"),
                        listOf("Neon Bolt", "Neon", "Compact", "Bolt", "Orbit", "nograph", "36", "100", "Large", "Pink"),
                        listOf("Glass Minimal", "Glass", "Compact", "Ring", "None", "nograph", "28", "85", "Medium", "White"),
                        listOf("Mesh Detailed", "Mesh", "Detailed", "Ring", "Wave", "graph", "24", "100", "Medium", "Auto")
                    )
                    fullPresets.chunked(2).forEach { rowPresets ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()) {
                            rowPresets.forEach { preset ->
                                val presetName = preset[0]
                                FilterChip(
                                    selected = widgetFullPreset == presetName,
                                    onClick = {
                                        widgetFullPreset = presetName
                                        prefs.widgetFullPreset = presetName
                                        widgetPreset = preset[1]; prefs.widgetDesignPreset = preset[1]
                                        widgetLayout = preset[2]; prefs.widgetLayout = preset[2]
                                        widgetVisual = preset[3]; prefs.widgetVisual = preset[3]
                                        widgetAnim = preset[4]; prefs.widgetAnimStyle = preset[4]
                                        widgetGraph = preset[5] == "graph"
                                        prefs.widgetShowGraph = widgetGraph
                                        widgetCorner = preset[6].toInt(); prefs.widgetCorner = widgetCorner
                                        widgetOpacity = preset[7].toInt(); prefs.widgetOpacity = widgetOpacity
                                        widgetTextSize = preset[8]; prefs.widgetTextSize = preset[8]
                                        widgetIconColor = preset[9]; prefs.widgetIconColor = preset[9]
                                        widgetStyle = "Colour"; prefs.widgetStyle = "Colour"
                                        widgetGradient = true; prefs.widgetGradient = true
                                        widgetStatus = true; prefs.widgetShowStatus = true
                                        widgetTemp = true; prefs.widgetShowTemp = true
                                        widgetPower = true; prefs.widgetShowPower = true
                                        widgetCurrent = true; prefs.widgetShowCurrent = true
                                        widgetEta = true; prefs.widgetShowEta = true
                                        widgetFast = true; prefs.widgetShowFast = true
                                        // Own image/background is preserved:
                                        // it blends inside this preset.
                                        widgetBgRefresh++
                                        widgetChanged()
                                    },
                                    label = { Text(presetName, maxLines = 1) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text("Design preset background", style = MaterialTheme.typography.titleMedium)
                    listOf(listOf("None", "Aurora", "Sunset", "Ocean"), listOf("Neon", "Glass", "Mesh")).forEach { row ->
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { index, name ->
                                SegmentedButton(selected = widgetPreset == name,
                                    onClick = { widgetPreset = name; prefs.widgetDesignPreset = name
                                        widgetBgRefresh++; widgetChanged() },
                                    shape = SegmentedButtonDefaults.itemShape(index, row.size)) { Text(name, maxLines = 1) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text("Your image inside the preset", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (widgetBgImage)
                            "Your photo is blended inside the preset design. Use the slider for how strongly it shows; zoom/crop sliders above still apply."
                        else
                            "Choose your own image and it will show inside the preset design, not replace it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { widgetImageLauncher.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (widgetBgImage) "Change my image" else "Choose my image") }
                        if (widgetBgImage) {
                            OutlinedButton(
                                onClick = {
                                    runCatching { BatteryWidgetProvider.bgImageFile(context).delete() }
                                    widgetBgImage = false; prefs.widgetBgImage = false
                                    widgetBgRefresh++; widgetChanged()
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Remove image") }
                        }
                    }
                    if (widgetBgImage) {
                        Text("My image strength in preset: $widgetPresetImageAlpha%",
                            style = MaterialTheme.typography.bodyLarge)
                        Slider(value = widgetPresetImageAlpha.toFloat(),
                            onValueChange = { widgetPresetImageAlpha = it.roundToInt()
                                prefs.widgetPresetImageAlpha = widgetPresetImageAlpha
                                widgetBgRefresh++; widgetChanged() },
                            valueRange = 0f..100f, steps = 19)
                    }
                    Text("Widget video (animated frames)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Android widgets cannot play smooth video. Battery-Rock extracts frames from a video up to 30 seconds and animates them like a GIF, using your crop/zoom/position/corner/transparency above. This uses more battery than a photo.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Trim start $widgetTrimStart% · end $widgetTrimEnd%", style = MaterialTheme.typography.bodyLarge)
                    Slider(value = widgetTrimStart.toFloat(), onValueChange = { widgetTrimStart = it.roundToInt().coerceAtMost(widgetTrimEnd - 5) },
                        valueRange = 0f..95f, steps = 18)
                    Slider(value = widgetTrimEnd.toFloat(), onValueChange = { widgetTrimEnd = it.roundToInt().coerceAtLeast(widgetTrimStart + 5) },
                        valueRange = 5f..100f, steps = 18)
                    SwitchRow("Video frames on widget", "Animated background frames.", widgetVideoOn) {
                        widgetVideoOn = it; prefs.widgetVideoEnabled = it; widgetChanged() }
                    SwitchRow("Loop video", "Repeat frames.", widgetVideoLoop) {
                        widgetVideoLoop = it; prefs.widgetVideoLoop = it; widgetChanged() }
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf("0.5x", "1x", "2x").forEachIndexed { index, name ->
                            SegmentedButton(selected = widgetVideoSpeed == name,
                                onClick = { widgetVideoSpeed = name; prefs.widgetVideoSpeed = name; widgetChanged() },
                                shape = SegmentedButtonDefaults.itemShape(index, 3)) { Text(name) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { widgetVideoLauncher.launch(arrayOf("video/*")) },
                        modifier = Modifier.fillMaxWidth()) { Text("Choose video (up to 30 seconds)") }
                    Spacer(Modifier.height(16.dp))
                    Text("Widget battery icon", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Style Ring/Bar/Bolt is in Ring or bar above. App icon does not change.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(listOf("Auto", "Green", "Blue", "Purple"), listOf("Orange", "Pink", "Teal", "White")).forEach { row ->
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                            row.forEachIndexed { index, name ->
                                SegmentedButton(selected = widgetIconColor == name,
                                    onClick = { widgetIconColor = name; prefs.widgetIconColor = name; widgetChanged() },
                                    shape = SegmentedButtonDefaults.itemShape(index, row.size)) { Text(name, maxLines = 1) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Text("Icon size $widgetIconSize dp", style = MaterialTheme.typography.bodyLarge)
                    Slider(value = widgetIconSize.toFloat(),
                        onValueChange = { widgetIconSize = it.roundToInt(); prefs.widgetIconSize = widgetIconSize; widgetChanged() },
                        valueRange = 32f..96f, steps = 31)
                    SwitchRow("Own photo as widget icon", "Photo replaces ring/bolt icon.", widgetIconPhoto) {
                        widgetIconPhoto = it; prefs.widgetIconPhoto = it; widgetChanged() }
                    OutlinedButton(onClick = { widgetIconLauncher.launch(arrayOf("image/*")) },
                        modifier = Modifier.fillMaxWidth()) { Text("Choose icon photo") }
                    Text("Icon photo zoom $widgetIconZoom% · corner $widgetIconCorner%",
                        style = MaterialTheme.typography.bodyLarge)
                    Slider(value = widgetIconZoom.toFloat(),
                        onValueChange = { widgetIconZoom = it.roundToInt(); prefs.widgetIconZoom = widgetIconZoom; widgetChanged() },
                        valueRange = 100f..300f, steps = 19)
                    Slider(value = widgetIconCorner.toFloat(),
                        onValueChange = { widgetIconCorner = it.roundToInt(); prefs.widgetIconCorner = widgetIconCorner; widgetChanged() },
                        valueRange = 0f..50f, steps = 9)
                    Spacer(Modifier.height(12.dp))
                    Text("Live preview (same as above)", style = MaterialTheme.typography.titleMedium,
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
                        showCapacity = widgetCapacity,
                        showEta = widgetEta, showFast = widgetFast,
                        gradient = widgetGradient,
                        bgImage = widgetBgImage, bgRefresh = widgetBgRefresh,
                        bgZoom = widgetBgZoom, bgX = widgetBgX, bgY = widgetBgY,
                        preset = widgetPreset,
                        presetImageAlpha = widgetPresetImageAlpha
                    )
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
    showCapacity: Boolean, showEta: Boolean = true,
    showFast: Boolean = true, gradient: Boolean = true,
    bgImage: Boolean = false, bgRefresh: Int = 0,
    bgZoom: Int = 100, bgX: Int = 0, bgY: Int = 0,
    preset: String = "None", presetImageAlpha: Int = 75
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
    val bg = if (style == "Transparent" && !bgImage) base
        else base.copy(alpha = opacity / 100f)
    // Exact same rendered bitmap as the placed widget (crop/zoom/
    // position/radius/transparency), refreshed on every change.
    var previewTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(800)
            val p = Prefs(context)
            if (p.widgetVideoEnabled && p.widgetVideoFrames > 1) {
                val next = p.widgetVideoFrame + 1
                p.widgetVideoFrame = if (next >= p.widgetVideoFrames) {
                    if (p.widgetVideoLoop) 0 else p.widgetVideoFrames - 1
                } else next
                previewTick++
            }
        }
    }
    val bgBitmap = remember(style, colorName, opacity, corner, gradient,
        bgImage, bgRefresh, bgZoom, bgX, bgY, previewTick,
        preset, presetImageAlpha) {
        runCatching { BatteryWidgetProvider.previewBgBitmap(context).asImageBitmap() }
            .getOrNull()
    }
    val fg = if (style == "Light" || (style == "Colour" && colorName == "White"))
        Color(0xFF171D17) else Color.White
    val scale = when (textSize) {
        "Small" -> 0.8f; "Large" -> 1.25f; "Extra large" -> 1.5f; else -> 1f
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 130.dp)
            .clip(RoundedCornerShape(corner.dp))
            .background(
                if (gradient && style != "Transparent")
                    Brush.linearGradient(listOf(bg, bg.copy(alpha = bg.alpha * 0.55f)))
                else Brush.linearGradient(listOf(bg, bg))
            )
    ) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap, contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )
        }
        Column(Modifier.padding(16.dp)) {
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
            val etaLine = listOfNotNull(
                if (showEta && snapshot.isCharging)
                    snapshot.chargeTimeRemainingMs?.let { ms ->
                        val mins = (ms / 60_000L).toInt()
                        "Full in ${mins / 60} h ${mins % 60} min"
                    } else null,
                if (showFast && snapshot.isCharging)
                    snapshot.wattage?.let { watts ->
                        when {
                            watts >= 25f -> "Super fast ${"%.1f".format(watts)} W"
                            watts >= 18f -> "Very fast ${"%.1f".format(watts)} W"
                            watts >= 10f -> "Fast charging ${"%.1f".format(watts)} W"
                            watts >= 5f -> "Normal charging ${"%.1f".format(watts)} W"
                            else -> "Slow charging ${"%.1f".format(watts)} W"
                        }
                    } else null
            ).joinToString(" · ")
            if (etaLine.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(etaLine, color = fg, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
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
