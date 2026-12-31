package dev.sayanthrock.batteryrock

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat

/**
 * Optional charging screen shown over the lock screen when the charger
 * is plugged in. Honest Android limit: apps cannot replace the real
 * lock screen; this is a full-screen activity over it, and Android 14+
 * may need the user to allow full-screen notifications for Battery-Rock.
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
                Surface(Modifier.fillMaxSize(), color = Color.Black) {
                    Column(
                        Modifier.fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFF062B16), Color.Black)))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(snapshot.levelPercent?.let { "$it%" } ?: "--%",
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(Modifier.height(10.dp))
                        Text("▲ Charging · ${snapshot.powerSourceLabel}",
                            style = MaterialTheme.typography.titleLarge, color = Color(0xFF97F5AB))
                        snapshot.chargeTimeRemainingMs?.let {
                            Spacer(Modifier.height(8.dp))
                            Text("Full in about ${it / 60_000} min",
                                style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        }
                        Spacer(Modifier.height(36.dp))
                        Button(onClick = { finish() }) { Text("Close") }
                    }
                }
            }
        }
    }
}

object ChargingScreen {
    private const val CHANNEL = "battery_charging_screen"
    fun show(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Charging screen",
                NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Large charging percentage over the lock screen"
                setSound(null, null); enableVibration(false)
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
            .setFullScreenIntent(pending, true)
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(2001, notification) }
        // Also try direct start (works on some phones / when unlocked).
        runCatching { context.startActivity(intent) }
    }
}
