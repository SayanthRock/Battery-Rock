package dev.sayanthrock.batteryrock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat

/**
 * Optional monitoring. Event-driven only: it wakes on battery-change
 * broadcasts, records a real sample, updates its notification and checks
 * the user's charge/temperature alerts. No polling loop, so the monitor
 * itself does not drain the battery it is watching.
 */
class MonitorService : Service() {

    private lateinit var prefs: Prefs
    private var receiverRegistered = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            onBatteryChanged()
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        createChannels()
        val notification = buildNotification(BatterySnapshot.read(this))
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        receiverRegistered = true
        onBatteryChanged()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // If the system kills us, only restart when the user left
        // monitoring (or an alert) switched on.
        return if (prefs.monitoring || prefs.chargeAlertEnabled || prefs.tempAlertEnabled) {
            START_STICKY
        } else {
            stopSelf()
            START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun onBatteryChanged() {
        val snapshot = BatterySnapshot.read(this)
        prefs.recordSample(snapshot)
        checkAlerts(snapshot)

        val manager = getSystemService(NotificationManager::class.java)
        manager?.notify(NOTIFICATION_ID, buildNotification(snapshot))
        BatteryWidgetProvider.updateAll(this)
    }

    private fun checkAlerts(snapshot: BatterySnapshot) {
        val level = snapshot.levelPercent

        if (prefs.chargeAlertEnabled && level != null && snapshot.isCharging) {
            val target = prefs.chargeAlertPercent
            if (level >= target && prefs.lastChargeAlertLevel < target) {
                notifyAlert(
                    ALERT_CHARGE_ID,
                    "Battery reached $level%",
                    "Your charge alert was set to $target%. You can unplug now."
                )
                prefs.lastChargeAlertLevel = level
            }
        }
        if (level != null && !snapshot.isCharging) {
            // Re-arm the charge alert for the next charging session.
            prefs.lastChargeAlertLevel = -1
        }

        val temp = snapshot.temperatureC
        if (prefs.tempAlertEnabled && temp != null) {
            val limit = prefs.tempAlertC
            if (temp >= limit && prefs.lastTempAlertLevel < limit) {
                notifyAlert(
                    ALERT_TEMP_ID,
                    "Battery is warm: ${"%.1f".format(temp)}°C",
                    "Your temperature alert was set to $limit°C."
                )
                prefs.lastTempAlertLevel = temp.toInt()
            }
            if (temp < limit - 2) {
                prefs.lastTempAlertLevel = -1
            }
        }
    }

    private fun buildNotification(snapshot: BatterySnapshot): Notification {
        val levelText = snapshot.levelPercent?.let { "$it%" } ?: "Unknown level"
        val tempText = snapshot.temperatureC?.let { " · ${"%.1f".format(it)}°C" } ?: ""
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("Battery $levelText · ${snapshot.statusLabel}")
            .setContentText("${snapshot.powerSourceLabel}$tempText")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun notifyAlert(id: Int, title: String, text: String) {
        val openIntent = PendingIntent.getActivity(
            this,
            id,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        getSystemService(NotificationManager::class.java)?.notify(id, notification)
    }

    private fun createChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MONITOR,
                "Battery monitoring",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Live battery level while monitoring is on" }
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ALERTS,
                "Battery alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Charge and temperature alerts you set" }
        )
    }

    companion object {
        private const val CHANNEL_MONITOR = "battery_monitor"
        private const val CHANNEL_ALERTS = "battery_alerts"
        private const val NOTIFICATION_ID = 1001
        private const val ALERT_CHARGE_ID = 1002
        private const val ALERT_TEMP_ID = 1003

        /** Starts or stops the service to match the user's switches. */
        fun sync(context: Context) {
            val prefs = Prefs(context)
            val shouldRun = prefs.monitoring || prefs.chargeAlertEnabled || prefs.tempAlertEnabled
            val intent = Intent(context, MonitorService::class.java)
            if (shouldRun) {
                context.startForegroundService(intent)
            } else {
                context.stopService(intent)
            }
        }
    }
}
