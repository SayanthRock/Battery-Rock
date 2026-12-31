package dev.sayanthrock.batteryrock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import java.io.File
import java.text.DateFormat
import java.util.Date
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
    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        // Resized on the home screen: redraw at the new size.
        updateWidget(context, manager, id)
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

        fun bgImageFile(context: Context): File =
            File(context.filesDir, "widget_background.jpg")

        private fun darken(color: Int, factor: Float): Int {
            return Color.rgb(
                (Color.red(color) * factor).toInt().coerceIn(0, 255),
                (Color.green(color) * factor).toInt().coerceIn(0, 255),
                (Color.blue(color) * factor).toInt().coerceIn(0, 255)
            )
        }

        private fun bgBitmap(
            color: Int, opacity: Int, cornerDp: Int, ctx: Context,
            gradient: Boolean, useImage: Boolean,
            zoomPercent: Int = 100, offsetXPercent: Int = 0, offsetYPercent: Int = 0
        ): Bitmap {
            val w = 600; val h = 400
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val r = cornerDp * ctx.resources.displayMetrics.density * 2f
            val alpha = opacity.coerceIn(0, 100) * 255 / 100
            val image = if (useImage) {
                runCatching {
                    val file = bgImageFile(ctx)
                    if (file.exists()) BitmapFactory.decodeFile(file.absolutePath)
                    else null
                }.getOrNull()
            } else null
            if (image != null) {
                // Centre-crop the user's photo, rounded corners, chosen opacity.
                val scale = maxOf(w.toFloat() / image.width, h.toFloat() / image.height) *
                    (zoomPercent.coerceIn(100, 300) / 100f)
                val dw = image.width * scale; val dh = image.height * scale
                // Crop position: -50..50 moves the photo inside the
                // rounded (curved-corner) widget frame.
                val cx = w / 2f + offsetXPercent.coerceIn(-50, 50) / 100f * w
                val cy = h / 2f + offsetYPercent.coerceIn(-50, 50) / 100f * h
                val dest = RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f)
                val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, clipPaint)
                clipPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                clipPaint.alpha = alpha
                canvas.drawBitmap(image, null, dest, clipPaint)
                // Soft dark overlay so white text stays readable on photos.
                val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.BLACK; this.alpha = 70
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, overlay)
            } else {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.alpha = alpha
                    if (gradient) {
                        shader = LinearGradient(
                            0f, 0f, w.toFloat(), h.toFloat(),
                            color, darken(color, 0.55f), Shader.TileMode.CLAMP
                        )
                    } else {
                        this.color = color
                    }
                }
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, paint)
            }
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
            // Size adjusts accordingly: read the real placed size and
            // scale text/ring and how much detail fits.
            val options = manager.getAppWidgetOptions(id)
            val widthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
            val heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
            val sizeScale = when {
                widthDp >= 320 || heightDp >= 180 -> 1.25f
                widthDp <= 150 || heightDp <= 80 -> 0.8f
                else -> 1f
            }
            val autoCompact = widthDp < 170 || heightDp < 95
            val autoWide = widthDp >= 300
            val baseColor = when (prefs.widgetStyle) {
                "Light" -> 0xFFF2F7F2.toInt(); "Transparent" -> 0xFF000000.toInt()
                "Dark" -> 0xFF14201A.toInt(); else -> colorFor(prefs.widgetColor)
            }
            val useImage = prefs.widgetBgImage && bgImageFile(context).exists()
            val opacity = if (prefs.widgetStyle == "Transparent" && !useImage) 0
                else prefs.widgetOpacity
            views.setImageViewBitmap(R.id.widget_bg_image,
                bgBitmap(baseColor, opacity, prefs.widgetCorner, context,
                    prefs.widgetGradient, useImage,
                    prefs.widgetBgZoom, prefs.widgetBgX, prefs.widgetBgY))
            val lightBg = prefs.widgetStyle == "Light" ||
                (prefs.widgetStyle == "Colour" && prefs.widgetColor == "White")
            val fg = if (lightBg) 0xFF171D17.toInt() else 0xFFFFFFFF.toInt()
            val scale = when (prefs.widgetTextSize) {
                "Small" -> 0.8f; "Large" -> 1.25f; "Extra large" -> 1.5f; else -> 1f
            } * sizeScale
            views.setTextColor(R.id.widget_level, fg)
            views.setTextColor(R.id.widget_status, fg)
            views.setTextColor(R.id.widget_detail, fg)
            views.setTextColor(R.id.widget_refresh, fg)
            views.setTextViewTextSize(R.id.widget_level, TypedValue.COMPLEX_UNIT_SP, 30f * scale)
            views.setTextViewTextSize(R.id.widget_status, TypedValue.COMPLEX_UNIT_SP, 14f * scale)
            views.setTextViewTextSize(R.id.widget_detail, TypedValue.COMPLEX_UNIT_SP, 13f * scale)
            views.setTextViewText(R.id.widget_level,
                snapshot.levelPercent?.let { "$it%" } ?: "--%")

            val compact = prefs.widgetLayout == "Compact" || autoCompact
            val wide = prefs.widgetLayout == "Wide" || autoWide
            views.setViewVisibility(R.id.widget_ring,
                if (prefs.widgetVisual == "Ring" && !compact) View.VISIBLE else View.GONE)
            if (prefs.widgetVisual == "Ring") {
                val level = snapshot.levelPercent ?: 0
                val ringColor = when {
                    snapshot.isCharging -> 0xFF2ECC71.toInt()
                    level <= 20 -> 0xFFE53935.toInt()
                    level <= 50 -> 0xFFFF9800.toInt()
                    else -> fg
                }
                views.setImageViewBitmap(R.id.widget_ring,
                    ringBitmap(level, ringColor))
            }
            if (Build.VERSION.SDK_INT >= 31) {
                val ringDp = when {
                    autoCompact -> 38f
                    autoWide || heightDp >= 180 -> 76f
                    else -> 54f
                }
                views.setViewLayoutWidth(R.id.widget_ring, ringDp,
                    TypedValue.COMPLEX_UNIT_DIP)
                views.setViewLayoutHeight(R.id.widget_ring, ringDp,
                    TypedValue.COMPLEX_UNIT_DIP)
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
            val etaParts = mutableListOf<String>()
            if (prefs.widgetShowEta && snapshot.isCharging) {
                snapshot.chargeTimeRemainingMs?.let { ms ->
                    val mins = (ms / 60_000L).toInt()
                    val ready = DateFormat.getTimeInstance(DateFormat.SHORT)
                        .format(Date(System.currentTimeMillis() + ms))
                    etaParts += "Full in ${mins / 60} h ${mins % 60} min · by $ready"
                }
            }
            if (prefs.widgetShowFast && snapshot.isCharging) {
                snapshot.wattage?.let { watts ->
                    etaParts += when {
                        watts >= 25f -> "Super fast ${"%.1f".format(watts)} W"
                        watts >= 18f -> "Very fast ${"%.1f".format(watts)} W"
                        watts >= 10f -> "Fast charging ${"%.1f".format(watts)} W"
                        watts >= 5f -> "Normal charging ${"%.1f".format(watts)} W"
                        else -> "Slow charging ${"%.1f".format(watts)} W"
                    }
                }
            }
            views.setTextColor(R.id.widget_eta, fg)
            views.setTextViewTextSize(R.id.widget_eta,
                TypedValue.COMPLEX_UNIT_SP, 14f * scale)
            views.setTextViewText(R.id.widget_eta, etaParts.joinToString(" · "))
            views.setViewVisibility(R.id.widget_eta,
                if (etaParts.isEmpty()) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.widget_refresh,
                "Refresh ⟳ · " + DateFormat.getTimeInstance(DateFormat.SHORT)
                    .format(Date()))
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
