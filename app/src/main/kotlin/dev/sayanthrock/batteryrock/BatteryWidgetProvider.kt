package dev.sayanthrock.batteryrock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            ids.forEach { id -> updateWidget(context, manager, id) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val snapshot = BatterySnapshot.read(context)
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            views.setTextViewText(
                R.id.widget_level,
                snapshot.levelPercent?.let { "$it%" } ?: "--%"
            )
            val temp = snapshot.temperatureC?.let { " · ${"%.1f".format(it)}°C" } ?: ""
            views.setTextViewText(
                R.id.widget_status,
                "${snapshot.statusLabel}$temp"
            )
            val openIntent = PendingIntent.getActivity(
                context,
                id,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openIntent)
            manager.updateAppWidget(id, views)
        }
    }
}
