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
import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.ImageView

/**
 * Optional monitoring. Event-driven only: it wakes on battery-change
 * broadcasts, records a real sample, updates its notification and checks
 * the user's charge/temperature alerts. No polling loop, so the monitor
 * itself does not drain the battery it is watching.
 */
class MonitorService : Service() {

    private lateinit var prefs: Prefs
    private var receiverRegistered = false
    private var overlayView: ImageView? = null
    private var animFrame = 0
    private val animHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val animRunnable = object : Runnable {
        override fun run() {
            animFrame++
            updateOverlay(BatterySnapshot.read(this@MonitorService))
            val snap = BatterySnapshot.read(this@MonitorService)
            if (prefs.statusOverlay && prefs.statusChargingAnim && snap.isCharging) {
                animHandler.postDelayed(this, 700)
            }
        }
    }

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
        return if (prefs.monitoring || prefs.statusNotifIcon || prefs.statusOverlay || prefs.chargeAlertEnabled || prefs.tempAlertEnabled || prefs.lowAlertEnabled || prefs.fullAlertEnabled || prefs.badChargerEnabled || prefs.nightReminderEnabled) {
            START_STICKY
        } else {
            stopSelf()
            START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        animHandler.removeCallbacks(animRunnable)
        removeOverlay()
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
        updateOverlay(snapshot)
        animHandler.removeCallbacks(animRunnable)
        if (prefs.statusOverlay && prefs.statusChargingAnim && snapshot.isCharging) {
            animHandler.postDelayed(animRunnable, 700)
        }
    }

    /**
     * Optional pill drawn over the top-right status bar area. This is an
     * overlay, not a replacement of the system icon: without root Android
     * does not allow replacing that icon. Needs "display over other apps".
     */
    private fun updateOverlay(snapshot: BatterySnapshot) {
        if (!prefs.statusOverlay || !Settings.canDrawOverlays(this)) {
            removeOverlay(); return
        }
        val wm = getSystemService(WindowManager::class.java) ?: return
        val density = resources.displayMetrics.density
        val scale = prefs.statusSize / 100f
        val wPx = (76 * density * scale).toInt().coerceAtLeast(40)
        val hPx = (26 * density * scale).toInt().coerceAtLeast(16)
        val bmp = StatusIcon.render(
            prefs.statusStyle, prefs.statusColor, snapshot.levelPercent,
            snapshot.isCharging, prefs.statusShowPercent,
            prefs.statusChargingAnim, animFrame, wPx * 2, hPx * 2
        )
        runCatching {
            val existing = overlayView
            if (existing == null) {
                val view = ImageView(this).apply {
                    setImageBitmap(bmp)
                    setBackgroundColor(android.graphics.Color.argb(160, 0, 0, 0))
                    setPadding(6, 2, 6, 2)
                }
                val params = WindowManager.LayoutParams(
                    wPx, hPx,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.END
                    x = (8 * density).toInt(); y = (2 * density).toInt()
                }
                wm.addView(view, params)
                overlayView = view
            } else {
                existing.setImageBitmap(bmp)
                val params = existing.layoutParams as WindowManager.LayoutParams
                if (params.width != wPx || params.height != hPx) {
                    params.width = wPx; params.height = hPx
                    wm.updateViewLayout(existing, params)
                }
            }
        }.onFailure { overlayView = null }
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            runCatching {
                getSystemService(WindowManager::class.java)?.removeView(view)
            }
        }
        overlayView = null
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

        // Low (default 20%) and full (default 100%) alerts: sound + notification.
        if (level != null) {
            if (prefs.lowAlertEnabled && !snapshot.isCharging &&
                level <= prefs.lowAlertPercent && prefs.lastLowAlertLevel > prefs.lowAlertPercent
            ) {
                notifyAlert(ALERT_LOW_ID, "Battery low: $level%",
                    "Battery reached your ${prefs.lowAlertPercent}% alert. Please charge.")
                ChargeSound.playAlert(this, full = false)
                prefs.lastLowAlertLevel = level
            }
            if (level > prefs.lowAlertPercent + 2) prefs.lastLowAlertLevel = level
            if (prefs.fullAlertEnabled && snapshot.isCharging &&
                level >= prefs.fullAlertPercent && prefs.lastFullAlertLevel < prefs.fullAlertPercent
            ) {
                notifyAlert(ALERT_FULL_ID, "Battery full: $level%",
                    "Battery reached your ${prefs.fullAlertPercent}% alert. You can unplug.")
                ChargeSound.playAlert(this, full = true)
                prefs.lastFullAlertLevel = level
            }
            if (level < prefs.fullAlertPercent - 2 || !snapshot.isCharging) {
                if (level < prefs.fullAlertPercent - 2) prefs.lastFullAlertLevel = level
            }
        }

        // Bad/slow charger warning from real calculated watts only.
        val watts = snapshot.wattage
        if (prefs.badChargerEnabled && snapshot.isCharging && watts != null &&
            watts > 0.1f && watts < 5f && (level ?: 0) < 90 &&
            !prefs.lastBadChargerWarned
        ) {
            notifyAlert(ALERT_CHARGER_ID, "Slow charger: ${"%.1f".format(watts)} W",
                "Charging power is very low. Check the charger and cable. " +
                    "Near full battery this can be normal.")
            ChargeSound.playAlert(this, full = false)
            prefs.lastBadChargerWarned = true
        }
        if (!snapshot.isCharging) prefs.lastBadChargerWarned = false

        // Night charge-stop reminder (default 80%, 22:00-07:00), once per night.
        if (prefs.nightReminderEnabled && snapshot.isCharging && level != null &&
            level >= prefs.nightReminderPercent
        ) {
            val cal = java.util.Calendar.getInstance()
            val hour = cal.get(java.util.Calendar.HOUR_OF_DAY)
            val startH = prefs.nightStartHour; val endH = prefs.nightEndHour
            val inNight = if (startH <= endH) hour in startH until endH
                else hour >= startH || hour < endH
            val dayKey = cal.get(java.util.Calendar.YEAR) * 1000 +
                cal.get(java.util.Calendar.DAY_OF_YEAR)
            if (inNight && prefs.lastNightReminderDay != dayKey) {
                notifyAlert(ALERT_NIGHT_ID, "Night charge $level%",
                    "Battery reached your night ${prefs.nightReminderPercent}% reminder. " +
                        "Unplug to protect battery health, or keep charging if you need full.")
                ChargeSound.playAlert(this, full = true)
                prefs.lastNightReminderDay = dayKey
            }
        }

        val temp = snapshot.temperatureC
        if (prefs.tempAlertEnabled && temp != null) {
            val limit = prefs.tempAlertC
            if (temp >= limit && prefs.lastTempAlertLevel < limit) {
                ChargeSound.playAlert(this, full = false)
                notifyAlert(
                    ALERT_TEMP_ID,
                    "Battery is warm: " + formatTemp(prefs, temp),
                    "Your temperature alert was set to " + formatTemp(prefs, limit.toFloat()) + "."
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
        val tempText = snapshot.temperatureC?.let { " · " + formatTemp(prefs, it) } ?: ""
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val eta = snapshot.chargeTimeRemainingMs?.takeIf { snapshot.isCharging }?.let {
            val mins = (it / 60_000L).toInt()
            " · Full in about ${mins / 60} h ${mins % 60} min"
        } ?: ""
        val watts = snapshot.wattage?.takeIf { snapshot.isCharging }?.let {
            " · ${"%.1f".format(it)} W" + if (it >= 10f) " fast charging" else ""
        } ?: ""
        val builder = NotificationCompat.Builder(this, CHANNEL_MONITOR)
        if (prefs.statusNotifIcon) {
            // Custom icon shown by Android in the status bar as this
            // notification's icon. It sits beside, not instead of, the
            // system battery icon.
            builder.setSmallIcon(IconCompat.createWithBitmap(
                StatusIcon.render(
                    prefs.statusStyle, prefs.statusColor,
                    snapshot.levelPercent, snapshot.isCharging,
                    prefs.statusShowPercent, prefs.statusChargingAnim,
                    animFrame, 144, 72
                )
            ))
        } else {
            builder.setSmallIcon(android.R.drawable.ic_lock_idle_charging)
        }
        val body = when (prefs.notifFormat) {
            "Compact" -> "${snapshot.statusLabel}$watts"
            "Percent" -> levelText
            else -> "${snapshot.powerSourceLabel}$tempText$eta$watts"
        }
        return builder
            .setContentTitle("Battery $levelText · ${snapshot.statusLabel}")
            .setContentText(body)
            .setVisibility(if (prefs.showOnLockScreen)
                NotificationCompat.VISIBILITY_PUBLIC else NotificationCompat.VISIBILITY_SECRET)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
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
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 250, 150, 250))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        getSystemService(NotificationManager::class.java)?.notify(id, notification)
    }

    private fun createChannels() = ensureChannels(this)

    companion object {
        private const val CHANNEL_MONITOR = "battery_monitor_v2"
        private const val CHANNEL_ALERTS = "battery_alerts_v2"
        private const val NOTIFICATION_ID = 1001
        private const val ALERT_CHARGE_ID = 1002
        private const val ALERT_TEMP_ID = 1003
        private const val TEST_ID = 1004
        private const val ALERT_LOW_ID = 1005
        private const val ALERT_FULL_ID = 1006
        private const val ALERT_CHARGER_ID = 1007
        private const val ALERT_NIGHT_ID = 1008

        fun notificationsAllowed(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) return false
            val manager = context.getSystemService(NotificationManager::class.java)
                ?: return false
            if (!manager.areNotificationsEnabled()) return false
            val channel = manager.getNotificationChannel(CHANNEL_ALERTS)
            return channel == null ||
                channel.importance != NotificationManager.IMPORTANCE_NONE
        }

        fun ensureChannels(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
                ?: return
            // Old channels could be stuck silent (Android locks channel
            // sound/importance after creation); remove them, use v2 ids.
            runCatching { manager.deleteNotificationChannel("battery_alerts") }
            runCatching { manager.deleteNotificationChannel("battery_monitor") }
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_MONITOR, "Battery monitoring",
                    NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Live battery level while monitoring is on"
                    setShowBadge(false)
                }
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, "Battery alerts (sound)",
                    NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Charge, temperature and test alerts with sound"
                    setSound(sound, audioAttrs)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 250, 150, 250)
                    enableLights(true)
                }
            )
        }

        /** Posts a real test alert so the user can prove notifications work. */
        fun sendTestNotification(context: Context): Boolean {
            ensureChannels(context)
            if (!notificationsAllowed(context)) return false
            val snapshot = BatterySnapshot.read(context)
            val openIntent = PendingIntent.getActivity(
                context, TEST_ID, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("Battery-Rock notifications work")
                .setContentText(
                    "Battery ${snapshot.levelPercent?.let { "$it%" } ?: "unknown"} · " +
                        "${snapshot.statusLabel}. Charge and temperature alerts will arrive here."
                )
                .setStyle(NotificationCompat.BigTextStyle().bigText(
                    "Battery ${snapshot.levelPercent?.let { "$it%" } ?: "unknown"} · " +
                        "${snapshot.statusLabel}. Charge and temperature alerts will arrive here."
                ))
                .setContentIntent(openIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
            .setVibrate(longArrayOf(0, 250, 150, 250))
                .build()
            context.getSystemService(NotificationManager::class.java)
                ?.notify(TEST_ID, notification)
            return true
        }

        /** Starts or stops the service to match the user's switches. */
        fun sync(context: Context): Boolean {
            val prefs = Prefs(context)
            val shouldRun = prefs.monitoring || prefs.statusNotifIcon || prefs.statusOverlay || prefs.chargeAlertEnabled || prefs.tempAlertEnabled || prefs.lowAlertEnabled || prefs.fullAlertEnabled || prefs.badChargerEnabled || prefs.nightReminderEnabled
            val intent = Intent(context, MonitorService::class.java)
            return runCatching {
                if (shouldRun) context.startForegroundService(intent)
                else context.stopService(intent)
                true
            }.getOrDefault(false)
        }
    }
}
