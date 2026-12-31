package dev.sayanthrock.batteryrock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.provider.Settings
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

/** Fully customisable home-screen widget. Background and ring are drawn as
 *  bitmaps so colour, transparency and corner radius visibly change. */
class BatteryWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateWidget(context, m, it) }
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) updateAll(context)
    }
    companion object {
        const val ACTION_REFRESH = "dev.sayanthrock.batteryrock.WIDGET_REFRESH"

        fun colorFor(name: String): Int = when (name) {
            "Blue" -> 0xFF1565C0.toInt(); "Purple" -> 0xFF6A1B9A.toInt()
            "Orange" -> 0xFFE65100.toInt(); "Pink" -> 0xFFAD1457.toInt()
            "Black" -> 0xFF111111.toInt(); "White" -> 0xFFFFFFFF.toInt()
            "Teal" -> 0xFF00695C.toInt(); else -> 0xFF1B6B3A.toInt()
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            ).forEach { updateWidget(context, manager, it) }
        }

        private fun bgBitmap(color: Int, opacity: Int, cornerDp: Int, ctx: Context): Bitmap {
            val w = 600; val h = 400
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                alpha = (opacity.coerceIn(0, 100) * 255 / 100)
            }
            val r = cornerDp * ctx.resources.displayMetrics.density * 2f
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, paint)
            return bmp
        }

        private fun ringBitmap(level: Int, fg: Int): Bitmap {
            val size = 216
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val stroke = 26f
            val rect = RectF(stroke / 2, stroke / 2, size - stroke / 2, size - stroke / 2)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg; alpha = 60; style = Paint.Style.STROKE
                strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
            }
            val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg; style = Paint.Style.STROKE
                strokeWidth = stroke; strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, -90f, 360f, false, track)
            canvas.drawArc(rect, -90f, 360f * level.coerceIn(0, 100) / 100f, false, arc)
            return bmp
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val snapshot = BatterySnapshot.read(context)
            val prefs = Prefs(context)
            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            val baseColor = when (prefs.widgetStyle) {
                "Light" -> 0xFFF2F7F2.toInt(); "Transparent" -> 0xFF000000.toInt()
                "Dark" -> 0xFF14201A.toInt(); else -> colorFor(prefs.widgetColor)
            }
            val opacity = if (prefs.widgetStyle == "Transparent") 0 else prefs.widgetOpacity
            views.setImageViewBitmap(R.id.widget_bg_image,
                bgBitmap(baseColor, opacity, prefs.widgetCorner, context))
            val lightBg = prefs.widgetStyle == "Light" ||
                (prefs.widgetStyle == "Colour" && prefs.widgetColor == "White")
            val fg = if (lightBg) 0xFF171D17.toInt() else 0xFFFFFFFF.toInt()
            val scale = when (prefs.widgetTextSize) {
                "Small" -> 0.8f; "Large" -> 1.25f; "Extra large" -> 1.5f; else -> 1f
            }
            views.setTextColor(R.id.widget_level, fg)
            views.setTextColor(R.id.widget_status, fg)
            views.setTextColor(R.id.widget_detail, fg)
            views.setTextColor(R.id.widget_refresh, fg)
            views.setTextViewTextSize(R.id.widget_level, TypedValue.COMPLEX_UNIT_SP, 30f * scale)
            views.setTextViewTextSize(R.id.widget_status, TypedValue.COMPLEX_UNIT_SP, 14f * scale)
            views.setTextViewTextSize(R.id.widget_detail, TypedValue.COMPLEX_UNIT_SP, 13f * scale)
            views.setTextViewText(R.id.widget_level,
                snapshot.levelPercent?.let { "$it%" } ?: "--%")

            val compact = prefs.widgetLayout == "Compact"
            val wide = prefs.widgetLayout == "Wide"
            views.setViewVisibility(R.id.widget_ring,
                if (prefs.widgetVisual == "Ring" && !compact) View.VISIBLE else View.GONE)
            if (prefs.widgetVisual == "Ring") {
                views.setImageViewBitmap(R.id.widget_ring,
                    ringBitmap(snapshot.levelPercent ?: 0, fg))
            }
            views.setViewVisibility(R.id.widget_bar,
                if (prefs.widgetVisual == "Bar") View.VISIBLE else View.GONE)
            views.setProgressBar(R.id.widget_bar, 100, snapshot.levelPercent ?: 0, false)

            val statusParts = mutableListOf<String>()
            if (prefs.widgetShowStatus) statusParts += snapshot.statusLabel
            if (prefs.widgetShowTemp) snapshot.temperatureC?.let {
                statusParts += "${"%.1f".format(it)}°C" }
            val detailParts = mutableListOf<String>()
            if (!compact) {
                if (prefs.widgetShowVoltage) detailParts +=
                    snapshot.voltageV?.let { "${"%.2f".format(it)} V" } ?: "Voltage unknown"
                if (prefs.widgetShowPower) detailParts +=
                    snapshot.wattage?.let { "${"%.1f".format(it)} W" } ?: "Power unknown"
                if (prefs.widgetShowCurrent) detailParts +=
                    snapshot.currentMa?.let { "$it mA" } ?: "Current unknown"
                if (prefs.widgetShowHealth) detailParts += "Health ${snapshot.healthLabel}"
                if (prefs.widgetShowCapacity) detailParts +=
                    snapshot.chargeCounterMah?.let { "$it mAh left" } ?: "Capacity unknown"
                if (wide) detailParts += snapshot.powerSourceLabel
            }
            val first = if (prefs.widgetOrder == "Details first") detailParts else statusParts
            val second = if (prefs.widgetOrder == "Details first") statusParts else detailParts
            views.setTextViewText(R.id.widget_status, first.joinToString(" · "))
            views.setViewVisibility(R.id.widget_status,
                if (first.isEmpty()) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.widget_detail, second.joinToString(" · "))
            views.setViewVisibility(R.id.widget_detail,
                if (second.isEmpty()) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widget_refresh,
                if (compact) View.GONE else View.VISIBLE)

            val tapIntent = when (prefs.widgetTapAction) {
                "Battery settings" -> PendingIntent.getActivity(context, id * 10 + 1,
                    Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                "Refresh" -> refreshPendingIntent(context, id)
                else -> PendingIntent.getActivity(context, id,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            views.setOnClickPendingIntent(R.id.widget_root, tapIntent)
            views.setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent(context, id))
            manager.updateAppWidget(id, views)
        }

        private fun refreshPendingIntent(context: Context, id: Int): PendingIntent =
            PendingIntent.getBroadcast(context, id * 10 + 2,
                Intent(context, BatteryWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
