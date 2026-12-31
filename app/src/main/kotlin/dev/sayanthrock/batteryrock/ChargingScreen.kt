package dev.sayanthrock.batteryrock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Optional charging screen over the lock screen. Honest Android limit:
 * apps cannot replace the real lock screen / true AOD; this is a
 * full-screen activity over it while charging.
 */
class ChargingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val context = LocalContext.current
                var snapshot by remember { mutableStateOf(BatterySnapshot.read(context)) }
                var tick by remember { mutableIntStateOf(0) }
                var dimmed by remember { mutableStateOf(false) }
                var showMore by remember { mutableStateOf(false) }
                var torchOn by remember { mutableStateOf(false) }
                DisposableEffect(context) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(c: Context, intent: Intent) {
                            if (intent.action == Intent.ACTION_POWER_DISCONNECTED) finish()
                            snapshot = BatterySnapshot.read(c)
                        }
                    }
                    val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
                        addAction(Intent.ACTION_POWER_DISCONNECTED)
                    }
                    context.registerReceiver(receiver, filter)
                    onDispose { runCatching { context.unregisterReceiver(receiver) } }
                }
                val prefs = remember { Prefs(context) }
                // Clock + OLED shift tick.
                LaunchedEffect(Unit) {
                    while (true) { delay(20_000); tick++ }
                }
                fun afterMs(label: String): Long? = when (label) {
                    "30s" -> 30_000L; "1m" -> 60_000L; "5m" -> 300_000L
                    "15m" -> 900_000L; else -> null
                }
                LaunchedEffect(tick) {
                    // tick resets on tap via dimmed=false below; simple timers:
                }
                LaunchedEffect(Unit) {
                    val dimMs = afterMs(prefs.dimAfter)
                        ?: if (prefs.powerSavingScreen) 30_000L else null
                    if (dimMs != null) { delay(dimMs); dimmed = true }
                }
                LaunchedEffect(Unit) {
                    afterMs(prefs.hideAfter)?.let { delay(it); finish() }
                }
                val reduced = prefs.lockReducedMotion
                val level = snapshot.levelPercent ?: 0
                val animated by animateFloatAsState(
                    targetValue = level.toFloat(),
                    animationSpec = tween(if (reduced) 0 else 900),
                    label = "lockLevel")
                val accent = when (prefs.speedoColor) {
                    "Pink" -> Color(0xFFFF4D7E); "Purple" -> Color(0xFFB388FF)
                    "Blue" -> Color(0xFF64B5F6); else -> Color(0xFF2ECC71)
                }.copy(alpha = prefs.speedoBrightness.coerceIn(30, 100) / 100f)
                val shift = if (prefs.oledShift) (tick % 5 - 2) * 3 else 0
                val now = remember(tick) { Date() }
                Surface(Modifier.fillMaxSize(), color = Color.Black) {
                    Column(
                        Modifier.fillMaxSize()
                            .background(Brush.verticalGradient(
                                listOf(Color(0xFF062B16), Color.Black)))
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onTap = { dimmed = false },
                                    onDoubleTap = { if (prefs.doubleTapExit) finish() }
                                )
                            }
                            .alpha(if (dimmed) 0.35f else 1f)
                            .offset(x = shift.dp, y = shift.dp)
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (prefs.clockStyle != "Off") {
                            Text(SimpleDateFormat(
                                if (prefs.use24Hour) "HH:mm" else "h:mm", Locale.getDefault())
                                .format(now),
                                fontSize = if (prefs.clockStyle == "Bold") 64.sp else 48.sp,
                                fontWeight = if (prefs.clockStyle == "Bold")
                                    FontWeight.ExtraBold else FontWeight.Light,
                                color = Color.White)
                            Text(SimpleDateFormat(prefs.dateFormatStyle, Locale.getDefault())
                                .format(now).uppercase(),
                                color = Color(0xFFB9CCBC), fontSize = 14.sp)
                            Spacer(Modifier.height(20.dp))
                        }
                        val primaryText = if (prefs.percentPrimary)
                            "${animated.toInt()}%"
                        else snapshot.wattage?.let { "%.1f W".format(it) }
                            ?: snapshot.currentMa?.let { "${abs(it)} mA" } ?: "${animated.toInt()}%"
                        val secondaryText = if (prefs.percentPrimary)
                            if (prefs.showWatts)
                                snapshot.wattage?.let { "%.1f W".format(it) } ?: "Watts unknown"
                            else snapshot.currentMa?.let { "${abs(it)} mA" } ?: "Current unknown"
                        else "${animated.toInt()}%"
                        when (prefs.speedoStyle) {
                            "Bar" -> {
                                Text(primaryText, fontSize = 72.sp,
                                    fontWeight = FontWeight.Bold, color = Color.White)
                                Spacer(Modifier.height(12.dp))
                                Canvas(Modifier.size(width = 280.dp, height = 20.dp)) {
                                    drawRoundRect(Color(0xFF1E4630),
                                        cornerRadius = CornerRadius(20f, 20f))
                                    drawRoundRect(accent,
                                        size = Size(size.width * animated / 100f, size.height),
                                        cornerRadius = CornerRadius(20f, 20f))
                                }
                            }
                            "Dots" -> {
                                Box(contentAlignment = Alignment.Center) {
                                    Canvas(Modifier.size(260.dp)) {
                                        val cx = size.width / 2; val cy = size.height / 2
                                        val r = size.minDimension / 2 - 16f
                                        for (i in 0 until 40) {
                                            val a = Math.toRadians(-90.0 + i * 9.0)
                                            val on = i * 100f / 40f <= animated
                                            drawCircle(
                                                if (on) accent else Color(0xFF1E4630),
                                                radius = if (on) 9f else 6f,
                                                center = androidx.compose.ui.geometry.Offset(
                                                    cx + (r * cos(a)).toFloat(),
                                                    cy + (r * sin(a)).toFloat()))
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(primaryText, fontSize = 56.sp,
                                            fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(secondaryText, color = accent, fontSize = 18.sp)
                                    }
                                }
                            }
                            "Arc" -> {
                                Box(contentAlignment = Alignment.Center) {
                                    Canvas(Modifier.size(280.dp, 200.dp)) {
                                        drawArc(Color(0xFF1E4630), 150f, 240f, false,
                                            style = Stroke(22f, cap = StrokeCap.Round))
                                        drawArc(accent, 150f, animated * 2.4f, false,
                                            style = Stroke(22f, cap = StrokeCap.Round))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(primaryText, fontSize = 56.sp,
                                            fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(secondaryText, color = accent, fontSize = 18.sp)
                                    }
                                }
                            }
                            else -> { // Ring
                                Box(contentAlignment = Alignment.Center) {
                                    Canvas(Modifier.size(260.dp)) {
                                        drawArc(Color(0xFF1E4630), -90f, 360f, false,
                                            style = Stroke(18f, cap = StrokeCap.Round))
                                        drawArc(accent, -90f, animated * 3.6f, false,
                                            style = Stroke(18f, cap = StrokeCap.Round))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(primaryText, fontSize = 60.sp,
                                            fontWeight = FontWeight.Bold, color = Color.White)
                                        Text(secondaryText, color = accent, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("▲ ${snapshot.chargerLabel}",
                            style = MaterialTheme.typography.titleLarge, color = accent)
                        val detailItems = listOfNotNull(
                            formatTemp(prefs, snapshot.temperatureC),
                            snapshot.voltageV?.let { "%.2f V".format(it) },
                            snapshot.chargeTimeRemainingMs?.let { "Full in ${it / 60_000} min" },
                            if (prefs.showWatts) snapshot.wattage?.let { "%.1f W".format(it) }
                            else snapshot.currentMa?.let { "${abs(it)} mA" }
                        )
                        when (prefs.detailsStyle) {
                            "Chips" -> {
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    detailItems.forEach { item ->
                                        Box(Modifier.background(Color(0xFF14241A),
                                            RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Text(item, color = Color.White, fontSize = 14.sp)
                                        }
                                    }
                                }
                            }
                            "List" -> {
                                Spacer(Modifier.height(10.dp))
                                detailItems.forEach {
                                    Text(it, color = Color.White,
                                        style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                        if (prefs.moreInfoButton) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = { showMore = !showMore }) {
                                Text(if (showMore) "Less info" else "More info")
                            }
                            if (showMore) {
                                Text("Level ${snapshot.levelPercent?.toString() ?: "?"}% · " +
                                    "${snapshot.statusLabel} · ${snapshot.powerSourceLabel}\n" +
                                    "Health ${snapshot.healthLabel} · Cycles " +
                                    "${snapshot.cycleCount?.toString() ?: "Unknown"} · " +
                                    "Remaining ${snapshot.chargeCounterMah?.let { "$it mAh" } ?: "Unknown"}",
                                    color = Color.White)
                            }
                        }
                        if (prefs.mediaControls) {
                            Spacer(Modifier.height(12.dp))
                            MediaControlsRow()
                        }
                        if (prefs.aodNotifications) {
                            Spacer(Modifier.height(8.dp))
                            Text("Notifications show here only after notification access is allowed in Settings.",
                                color = Color(0xFFB9CCBC), fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (prefs.torchHold) {
                                Box(Modifier.background(Color(0xFF14241A), RoundedCornerShape(16.dp))
                                    .pointerInput(Unit) {
                                        detectTapGestures(onLongPress = {
                                            torchOn = !torchOn
                                            runCatching {
                                                val cm = context.getSystemService(CameraManager::class.java)
                                                val id = cm?.cameraIdList?.firstOrNull()
                                                if (id != null) cm.setTorchMode(id, torchOn)
                                            }
                                        })
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(if (torchOn) "Torch on (hold)" else "Torch (hold)",
                                        color = Color.White)
                                }
                            }
                            if (prefs.cameraHold) {
                                Box(Modifier.background(Color(0xFF14241A), RoundedCornerShape(16.dp))
                                    .pointerInput(Unit) {
                                        detectTapGestures(onLongPress = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            }
                                        })
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text("Camera (hold)", color = Color.White)
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        Button(onClick = { finish() }) { Text("Close") }
                        if (prefs.doubleTapExit) Text("Double tap to exit",
                            color = Color(0xFF8AA892), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun MediaControlsRow() {
    val context = LocalContext.current
    var title by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(false) }
    var controller by remember {
        mutableStateOf<android.media.session.MediaController?>(null)
    }
    LaunchedEffect(Unit) {
        runCatching {
            val manager = context.getSystemService(MediaSessionManager::class.java)
            val sessions = manager?.getActiveSessions(
                ComponentName(context, ChargingActivity::class.java)) ?: emptyList()
            controller = sessions.firstOrNull()
            title = controller?.metadata?.getString(
                android.media.MediaMetadata.METADATA_KEY_TITLE)
            playing = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
        }
    }
    if (controller == null) {
        Text("Media controls: allow notification access in Settings to use them.",
            color = Color(0xFFB9CCBC), fontSize = 13.sp)
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title ?: "Media", color = Color.White, maxLines = 1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { controller?.transportControls?.skipToPrevious() }) {
                    Text("⏮")
                }
                OutlinedButton(onClick = {
                    if (playing) controller?.transportControls?.pause()
                    else controller?.transportControls?.play()
                    playing = !playing
                }) { Text(if (playing) "⏸" else "▶") }
                OutlinedButton(onClick = { controller?.transportControls?.skipToNext() }) {
                    Text("⏭")
                }
            }
        }
    }
}

object ChargingScreen {
    private const val CHANNEL = "battery_charging_screen"
    fun show(context: Context, force: Boolean = false) {
        val prefs = Prefs(context)
        if (!force) {
            if (prefs.aodActivation == "Off") return
            val snapshot = BatterySnapshot.read(context)
            if (prefs.aodActivation == "AC only" &&
                snapshot.plugged != android.os.BatteryManager.BATTERY_PLUGGED_AC) return
            if (prefs.hideSchedule) {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val from = prefs.hideFromHour; val until = prefs.hideUntilHour
                val hidden = if (from <= until) hour in from until until
                    else hour >= from || hour < until
                if (hidden) return
            }
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Charging screen",
                NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Large charging percentage over the lock screen"
                setSound(null, null); enableVibration(false)
                lockscreenVisibility = if (prefs.showOnLockScreen)
                    android.app.Notification.VISIBILITY_PUBLIC
                else android.app.Notification.VISIBILITY_SECRET
            }
        )
        val intent = Intent(context, ChargingActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending = PendingIntent.getActivity(
            context, 2001, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Charging")
            .setContentText("Battery-Rock charging screen")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(if (prefs.showOnLockScreen)
                NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_SECRET)
            .setFullScreenIntent(pending, true)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(2001, notification) }
        runCatching { context.startActivity(intent) }
    }
}
