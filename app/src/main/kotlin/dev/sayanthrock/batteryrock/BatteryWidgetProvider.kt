package dev.sayanthrock.batteryrock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews

/** Home-screen widget showing the real battery level and status. */
class BatteryWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) updateAll(context)
    }

    companion object {
        const val ACTION_REFRESH = "dev.sayanthrock.batteryrock.WIDGET_REFRESH"
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val snapshot = BatterySnapshot.read(context)
            val prefs = Prefs(context)
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val light = prefs.widgetStyle == "Light"
            views.setInt(
                R.id.widget_root, "setBackgroundResource",
                when (prefs.widgetStyle) {
                    "Light" -> R.drawable.widget_bg_light
                    "Green" -> R.drawable.widget_bg_green
                    "Transparent" -> R.drawable.widget_bg_transparent
                    else -> R.drawable.widget_background
                }
            )
            views.setTextColor(R.id.widget_level, if (light) 0xFF171D17.toInt() else 0xFFE6F2E8.toInt())
            views.setTextColor(R.id.widget_status, if (light) 0xFF414B42.toInt() else 0xFFB9CCBC.toInt())
            views.setTextColor(R.id.widget_detail, if (light) 0xFF414B42.toInt() else 0xFFB9CCBC.toInt())
            views.setTextViewText(
                R.id.widget_level,
                snapshot.levelPercent?.let { "$it%" } ?: "--%"
            )
            val temp = if (prefs.widgetShowTemp) {
                snapshot.temperatureC?.let { " · ${"%.1f".format(it)}°C" } ?: ""
            } else ""
            views.setViewVisibility(
                R.id.widget_status,
                if (prefs.widgetShowStatus || temp.isNotEmpty()) View.VISIBLE else View.GONE
            )
            views.setTextViewText(
                R.id.widget_status,
                (if (prefs.widgetShowStatus) snapshot.statusLabel else "") + temp
            )
            val details = mutableListOf<String>()
            if (prefs.widgetShowVoltage) {
                details += snapshot.voltageV?.let { "${"%.2f".format(it)} V" } ?: "Voltage unknown"
            }
            if (prefs.widgetShowPower) {
                details += snapshot.wattage?.let { "${"%.1f".format(it)} W" } ?: "Power unknown"
            }
            views.setViewVisibility(
                R.id.widget_detail, if (details.isEmpty()) View.GONE else View.VISIBLE
            )
            views.setTextViewText(R.id.widget_detail, details.joinToString(" · "))
            val tapIntent = when (prefs.widgetTapAction) {
                "Battery settings" -> PendingIntent.getActivity(
                    context, id * 10 + 1,
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                "Refresh" -> refreshPendingIntent(context, id)
                else -> PendingIntent.getActivity(
                    context, id,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            }
            views.setOnClickPendingIntent(R.id.widget_root, tapIntent)
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent(context, id))
            manager.updateAppWidget(id, views)
        }

        private fun refreshPendingIntent(context: Context, id: Int): PendingIntent =
            PendingIntent.getBroadcast(
                context, id * 10 + 2,
                Intent(context, BatteryWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
    }
}
