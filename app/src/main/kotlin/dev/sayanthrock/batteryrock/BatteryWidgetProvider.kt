package dev.sayanthrock.batteryrock

import android.app.AlarmManager
import android.app.PendingIntent
import android.os.SystemClock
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
        val pending = goAsync()
        updateAll(context, pending)
    }
    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        // Resized on the home screen: redraw at the new size.
        val pending = goAsync()
        updateAll(context, pending)
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) updateAll(context, goAsync())
        if (intent.action == ACTION_FRAME) {
            val prefs = Prefs(context)
            val count = prefs.widgetVideoFrames
            if (prefs.widgetVideoEnabled && count > 0) {
                val next = prefs.widgetVideoFrame + 1
                prefs.widgetVideoFrame = if (next >= count) {
                    if (prefs.widgetVideoLoop) 0 else count - 1
                } else next
            }
            if ((prefs.widgetVideoEnabled && count > 0) ||
                prefs.widgetAnimStyle != "None"
            ) {
                updateAll(context, goAsync())
            }
        }
    }
    companion object {
        const val ACTION_REFRESH = "dev.sayanthrock.batteryrock.WIDGET_REFRESH"
        const val ACTION_FRAME = "dev.sayanthrock.batteryrock.WIDGET_FRAME"

        fun frameFile(context: Context, index: Int): File =
            File(File(context.filesDir, "widget_frames"), "frame_$index.jpg")
        fun iconPhotoFile(context: Context): File =
            File(context.filesDir, "widget_icon.jpg")

        fun presetColors(name: String): IntArray? = when (name) {
            "Aurora" -> intArrayOf(0xFF0F2027.toInt(), 0xFF2C5364.toInt(), 0xFF43CEA2.toInt())
            "Sunset" -> intArrayOf(0xFF41295A.toInt(), 0xFFFF6A5E.toInt(), 0xFFFFC371.toInt())
            "Ocean" -> intArrayOf(0xFF0F4C81.toInt(), 0xFF1B9AAA.toInt(), 0xFFA8E063.toInt())
            "Neon" -> intArrayOf(0xFF0D0221.toInt(), 0xFF7B2FF7.toInt(), 0xFFF107A3.toInt())
            "Glass" -> intArrayOf(0xFF232526.toInt(), 0xFF414345.toInt(), 0xFF8E9EAB.toInt())
            "Mesh" -> intArrayOf(0xFF1A2A6C.toInt(), 0xFFB21F1F.toInt(), 0xFFFDBB2D.toInt())
            else -> null
        }

        fun colorFor(name: String): Int = when (name) {
            "Blue" -> 0xFF1565C0.toInt(); "Purple" -> 0xFF6A1B9A.toInt()
            "Orange" -> 0xFFE65100.toInt(); "Pink" -> 0xFFAD1457.toInt()
            "Black" -> 0xFF111111.toInt(); "White" -> 0xFFFFFFFF.toInt()
            "Teal" -> 0xFF00695C.toInt(); else -> 0xFF1B6B3A.toInt()
        }

        fun placedCount(context: Context): Int = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            ).size
        }.getOrDefault(0)

        private val updateExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor { r ->
                Thread(r, "battery-widget-update").apply { isDaemon = true }
            }
        private val updateRunning = java.util.concurrent.atomic.AtomicBoolean(false)
        private val updateAgain = java.util.concurrent.atomic.AtomicBoolean(false)

        /**
         * Coalesced background update. The old code decoded the user's
         * original full-size photo and built up to 1200x900 bitmaps on
         * the main thread for every animation frame, then broadcast an
         * extra APPWIDGET_UPDATE that repeated the same work. On a
         * real phone that is an OOM / binder-too-large / ANR crash in
         * the background ("keeps stopping"). Now: one worker, sampled
         * decode, capped bitmaps, no duplicate broadcast.
         */
        fun updateAll(
            context: Context,
            pending: android.content.BroadcastReceiver.PendingResult? = null
        ) {
            val appContext = context.applicationContext
            if (!updateRunning.compareAndSet(false, true)) {
                updateAgain.set(true)
                runCatching { pending?.finish() }
                return
            }
            updateExecutor.execute {
                try {
                    do {
                        updateAgain.set(false)
                        CrashLog.guard(appContext, "widget.updateAll") {
                            updateAllNow(appContext)
                        }
                    } while (updateAgain.get())
                } finally {
                    updateRunning.set(false)
                    runCatching { pending?.finish() }
                }
            }
        }

        private fun updateAllNow(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, BatteryWidgetProvider::class.java)
            )
            ids.forEach { id ->
                CrashLog.guard(context, "widget.updateWidget") {
                    updateWidget(context, manager, id)
                }
            }
            val prefs = Prefs(context)
            val animating = ids.isNotEmpty() && prefs.widgetAnimStyle != "None" &&
                !prefs.lockReducedMotion && animatorScaleOn(context) &&
                screenOn(context) &&
                (!prefs.widgetAnimChargingOnly || BatterySnapshot.read(context).isCharging)
            if (animating ||
                (prefs.widgetVideoEnabled && prefs.widgetVideoFrames > 1 &&
                    (prefs.widgetVideoLoop || prefs.widgetVideoFrame < prefs.widgetVideoFrames - 1))
            ) {
                val interval = if (animating) when (prefs.widgetAnimSpeed) {
                    "Slow" -> 1200L; "Fast" -> 700L; else -> 900L
                } else when (prefs.widgetVideoSpeed) {
                    "0.5x" -> 1600L; "2x" -> 700L; else -> 1000L
                }
                runCatching {
                    val alarm = context.getSystemService(AlarmManager::class.java)
                    val pending = PendingIntent.getBroadcast(
                        context, 3001,
                        Intent(context, BatteryWidgetProvider::class.java).setAction(ACTION_FRAME),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    alarm?.set(AlarmManager.ELAPSED_REALTIME,
                        SystemClock.elapsedRealtime() + interval, pending)
                }
            }
        }

        /** Decode only as many pixels as the widget can show. */
        private fun decodeSampled(file: File, maxDim: Int): Bitmap? {
            if (!file.exists() || file.length() == 0L) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxDim &&
                bounds.outHeight / (sample * 2) >= maxDim / 2
            ) sample *= 2
            while (bounds.outWidth / sample > maxDim * 2 ||
                bounds.outHeight / sample > maxDim * 2
            ) sample *= 2
            return BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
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

        /** Same bitmap the placed widget gets — preview is exact. */
        fun previewBgBitmap(context: Context): Bitmap {
            val prefs = Prefs(context)
            val baseColor = when (prefs.widgetStyle) {
                "Light" -> 0xFFF2F7F2.toInt(); "Transparent" -> 0xFF000000.toInt()
                "Dark" -> 0xFF14201A.toInt(); else -> colorFor(prefs.widgetColor)
            }
            val useImage = (prefs.widgetBgImage && bgImageFile(context).exists()) || (prefs.widgetVideoEnabled && prefs.widgetVideoFrames > 0)
            val opacity = if (prefs.widgetStyle == "Transparent" && !useImage) 0
                else prefs.widgetOpacity
            return bgBitmap(baseColor, opacity, prefs.widgetCorner, context,
                prefs.widgetGradient, useImage,
                prefs.widgetBgZoom, prefs.widgetBgX, prefs.widgetBgY)
        }

        private fun bgBitmap(
            color: Int, opacity: Int, cornerDp: Int, ctx: Context,
            gradient: Boolean, useImage: Boolean,
            zoomPercent: Int = 100, offsetXPercent: Int = 0, offsetYPercent: Int = 0,
            outW: Int = 600, outH: Int = 400
        ): Bitmap {
            val w = outW.coerceIn(200, 640); val h = outH.coerceIn(150, 480)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val r = cornerDp * ctx.resources.displayMetrics.density * 2f
            val alpha = opacity.coerceIn(0, 100) * 255 / 100
            val prefs2 = Prefs(ctx)
            val image = if (useImage) {
                runCatching {
                    val file = if (prefs2.widgetVideoEnabled && prefs2.widgetVideoFrames > 0)
                        frameFile(ctx, prefs2.widgetVideoFrame.coerceIn(0, prefs2.widgetVideoFrames - 1))
                    else bgImageFile(ctx)
                    decodeSampled(file, 800)
                }.getOrNull()
            } else null
            val preset = presetColors(prefs2.widgetDesignPreset)
            if (image != null && preset != null) {
                // Own image INSIDE the preset: preset gradient first,
                // user's photo over it at the chosen strength, then a
                // soft preset tint so the design still reads as preset.
                val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.alpha = alpha
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                        preset, null, Shader.TileMode.CLAMP)
                }
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, gradPaint)
                val scale = maxOf(w.toFloat() / image.width, h.toFloat() / image.height) *
                    (zoomPercent.coerceIn(100, 300) / 100f)
                val dw = image.width * scale; val dh = image.height * scale
                val cx = w / 2f + offsetXPercent.coerceIn(-50, 50) / 100f * w
                val cy = h / 2f + offsetYPercent.coerceIn(-50, 50) / 100f * h
                val dest = RectF(cx - dw / 2f, cy - dh / 2f, cx + dw / 2f, cy + dh / 2f)
                val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, clipPaint)
                clipPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                clipPaint.alpha = (alpha * prefs2.widgetPresetImageAlpha.coerceIn(0, 100) / 100)
                canvas.drawBitmap(image, null, dest, clipPaint)
                val tint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
                        preset, null, Shader.TileMode.CLAMP)
                    this.alpha = 70
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, tint)
                val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.BLACK; this.alpha = 55
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
                canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), r, r, overlay)
            } else if (image != null) {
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
                    if (preset != null) {
                        shader = LinearGradient(
                            0f, 0f, w.toFloat(), h.toFloat(),
                            preset, null, Shader.TileMode.CLAMP
                        )
                    } else if (gradient) {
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
            val size = 192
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

        private fun iconBitmap(context: Context, level: Int, fg: Int, prefs: Prefs): Bitmap {
            if (prefs.widgetIconPhoto && iconPhotoFile(context).exists()) {
                val size = 192
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val img = decodeSampled(iconPhotoFile(context), 256)
                if (img != null) {
                    val scale = maxOf(size.toFloat() / img.width, size.toFloat() / img.height) *
                        (prefs.widgetIconZoom.coerceIn(100, 300) / 100f)
                    val dw = img.width * scale; val dh = img.height * scale
                    val dest = RectF((size - dw) / 2f, (size - dh) / 2f, (size + dw) / 2f, (size + dh) / 2f)
                    val r = prefs.widgetIconCorner.coerceIn(0, 50) / 100f * size
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                    canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), r, r, paint)
                    paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                    canvas.drawBitmap(img, null, dest, paint)
                    return bmp
                }
            }
            if (prefs.widgetVisual == "Bolt" || prefs.batteryIconStyle == "Bolt") {
                val size = 192
                val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg }
                val path = android.graphics.Path().apply {
                    moveTo(size * 0.58f, size * 0.05f); lineTo(size * 0.25f, size * 0.55f)
                    lineTo(size * 0.45f, size * 0.55f); lineTo(size * 0.38f, size * 0.95f)
                    lineTo(size * 0.78f, size * 0.42f); lineTo(size * 0.55f, size * 0.42f)
                    close()
                }
                canvas.drawPath(path, paint)
                return bmp
            }
            return ringBitmap(level, fg)
        }

        private fun screenOn(context: Context): Boolean = runCatching {
            context.getSystemService(android.os.PowerManager::class.java)?.isInteractive ?: true
        }.getOrDefault(true)

        private fun animatorScaleOn(context: Context): Boolean = runCatching {
            Settings.Global.getFloat(context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
        }.getOrDefault(true)

        /** One animation frame. Phase comes from the clock, so every
         *  placed widget stays in sync. Styles: Pulse/Wave/Orbit/Glow. */
        fun animIconBitmap(level: Int, fg: Int, style: String, phase: Float): Bitmap {
            val size = 192
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val cx = size / 2f; val cy = size / 2f
            val r = size / 2f - 26f
            val rect = RectF(cx - r, cy - r, cx + r, cy + r)
            val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg; alpha = 55; this.style = Paint.Style.STROKE
                strokeWidth = 17f; strokeCap = Paint.Cap.ROUND
            }
            val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg; this.style = Paint.Style.STROKE
                strokeWidth = 17f; strokeCap = Paint.Cap.ROUND
            }
            when (style) {
                "Pulse" -> {
                    for (i in 0 until 2) {
                        val p = (phase + i / 2f) % 1f
                        canvas.drawCircle(cx, cy, r * (0.72f + 0.34f * p),
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = fg; alpha = ((1f - p) * 150).toInt()
                                this.style = Paint.Style.STROKE; strokeWidth = 7f
                            })
                    }
                    canvas.drawArc(rect, -90f, 360f, false, track)
                    canvas.drawArc(rect, -90f, 360f * level.coerceIn(0, 100) / 100f, false, arc)
                }
                "Wave" -> {
                    canvas.drawCircle(cx, cy, r + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = fg; alpha = 40
                    })
                    val fillTop = cy + r - 2f * r * level.coerceIn(0, 100) / 100f
                    val wave = android.graphics.Path().apply {
                        moveTo(cx - r - 8f, size.toFloat())
                        var x = cx - r - 8f
                        while (x <= cx + r + 8f) {
                            lineTo(x, fillTop + 11f * kotlin.math.sin(
                                x / 34f + phase * 2f * Math.PI.toFloat()))
                            x += 6f
                        }
                        lineTo(cx + r + 8f, size.toFloat()); close()
                    }
                    canvas.save()
                    val clip = android.graphics.Path().apply {
                        addCircle(cx, cy, r + 8f, android.graphics.Path.Direction.CW)
                    }
                    canvas.clipPath(clip)
                    canvas.drawPath(wave, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = fg; alpha = 215
                    })
                    canvas.restore()
                    canvas.drawCircle(cx, cy, r + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = fg; this.style = Paint.Style.STROKE; strokeWidth = 5f
                    })
                }
                "Orbit" -> {
                    canvas.drawArc(rect, -90f, 360f, false, track)
                    canvas.drawArc(rect, -90f, 360f * level.coerceIn(0, 100) / 100f, false, arc)
                    for (i in 0 until 12) {
                        val a = Math.toRadians(-90.0 + phase * 360f - i * 8f)
                        canvas.drawCircle(
                            cx + (r * kotlin.math.cos(a)).toFloat(),
                            cy + (r * kotlin.math.sin(a)).toFloat(),
                            12f - i * 0.75f,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = fg; alpha = ((1f - i / 12f) * 255).toInt()
                            })
                    }
                }
                else -> { // Glow
                    val glowAlpha = (90 + 80 * kotlin.math.sin(
                        phase * 2f * Math.PI.toFloat())).toInt().coerceIn(20, 200)
                    for (i in 3 downTo 1) {
                        canvas.drawArc(rect, -90f, 360f * level.coerceIn(0, 100) / 100f, false,
                            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = fg; alpha = glowAlpha / (i + 1)
                                this.style = Paint.Style.STROKE
                                strokeWidth = 17f + i * 11f; strokeCap = Paint.Cap.ROUND
                            })
                    }
                    canvas.drawArc(rect, -90f, 360f, false, track)
                    canvas.drawArc(rect, -90f, 360f * level.coerceIn(0, 100) / 100f, false, arc)
                }
            }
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
            val useImage = (prefs.widgetBgImage && bgImageFile(context).exists()) || (prefs.widgetVideoEnabled && prefs.widgetVideoFrames > 0)
            val opacity = if (prefs.widgetStyle == "Transparent" && !useImage) 0
                else prefs.widgetOpacity
            views.setImageViewBitmap(R.id.widget_bg_image,
                bgBitmap(baseColor, opacity, prefs.widgetCorner, context,
                    prefs.widgetGradient, useImage,
                    prefs.widgetBgZoom, prefs.widgetBgX, prefs.widgetBgY,
                    outW = (widthDp * 2).coerceIn(200, 640),
                    outH = (heightDp * 2).coerceIn(150, 480)))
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
                snapshot.precisePercent?.let { "%.2f%%".format(it) }
                    ?: snapshot.levelPercent?.let { "$it%" } ?: "--%")

            val compact = prefs.widgetLayout == "Compact" || autoCompact
            val wide = prefs.widgetLayout == "Wide" || autoWide
            views.setViewVisibility(R.id.widget_ring,
                if (prefs.widgetVisual != "Bar" && prefs.widgetVisual != "None" && !compact)
                    View.VISIBLE else View.GONE)
            if (prefs.widgetVisual != "Bar" && prefs.widgetVisual != "None") {
                val level = snapshot.levelPercent ?: 0
                val ringColor = if (prefs.widgetIconColor != "Auto")
                    colorFor(prefs.widgetIconColor) else when {
                    snapshot.isCharging -> 0xFF2ECC71.toInt()
                    level <= 20 -> 0xFFE53935.toInt()
                    level <= 50 -> 0xFFFF9800.toInt()
                    else -> fg
                }
                val animStyle = prefs.widgetAnimStyle
                val photoIcon = prefs.widgetIconPhoto && iconPhotoFile(context).exists()
                views.setImageViewBitmap(R.id.widget_ring,
                    if (animStyle != "None" && !photoIcon && !prefs.lockReducedMotion) {
                        val periodMs = when (prefs.widgetAnimSpeed) {
                            "Slow" -> 4200L; "Fast" -> 1800L; else -> 2800L
                        }
                        val phase = (SystemClock.elapsedRealtime() % periodMs)
                            .toFloat() / periodMs
                        animIconBitmap(level, ringColor, animStyle, phase)
                    } else iconBitmap(context, level, ringColor, prefs))
            }
            if (Build.VERSION.SDK_INT >= 31) {
                val ringDp = prefs.widgetIconSize.toFloat().coerceIn(32f, 96f)
                views.setViewLayoutWidth(R.id.widget_ring, ringDp,
                    TypedValue.COMPLEX_UNIT_DIP)
                views.setViewLayoutHeight(R.id.widget_ring, ringDp,
                    TypedValue.COMPLEX_UNIT_DIP)
            }
            views.setViewVisibility(R.id.widget_bar,
                if (prefs.widgetVisual == "Bar") View.VISIBLE else View.GONE)
            views.setProgressBar(R.id.widget_bar, 100, snapshot.levelPercent ?: 0, false)
            // Live graph: real recorded level samples from the last 24 h,
            // redrawn on every widget update.
            val showGraph = prefs.widgetShowGraph && !compact
            views.setViewVisibility(R.id.widget_graph,
                if (showGraph) View.VISIBLE else View.GONE)
            if (showGraph) {
                views.setImageViewBitmap(R.id.widget_graph,
                    graphBitmap(context, fg, snapshot.isCharging))
            }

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

        /** 24-hour battery level graph from real recorded samples.
         *  Charging stretches are green, discharging stretches amber.
         *  With fewer than two samples it honestly says it is collecting. */
        fun graphBitmap(context: Context, fg: Int, chargingNow: Boolean): Bitmap {
            val w = 480; val h = 120
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val now = System.currentTimeMillis()
            val dayMs = 24L * 60 * 60 * 1000
            val samples = Prefs(context).samples()
                .filter { it.timeMs >= now - dayMs }
                .sortedBy { it.timeMs }
            val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg; alpha = 60; strokeWidth = 1.5f
            }
            listOf(0.25f, 0.5f, 0.75f).forEach { f ->
                canvas.drawLine(8f, h * f, w - 8f, h * f, grid)
            }
            val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg; alpha = 200; textSize = 26f
            }
            if (samples.size < 2) {
                canvas.drawText("Graph collecting real samples…", 14f, h / 2f + 9f, label)
                return bmp
            }
            fun x(timeMs: Long) = 10f + (w - 20f) * (timeMs - (now - dayMs)).toFloat() / dayMs
            fun y(level: Int) = 12f + (h - 34f) * (1f - level.coerceIn(0, 100) / 100f)
            // Area fill under the line.
            val area = android.graphics.Path()
            area.moveTo(x(samples.first().timeMs), h - 8f)
            samples.forEach { area.lineTo(x(it.timeMs), y(it.levelPercent)) }
            area.lineTo(x(samples.last().timeMs), h - 8f)
            area.close()
            canvas.drawPath(area, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (chargingNow) 0xFF2ECC71.toInt() else 0xFFFF9800.toInt()
                alpha = 55; style = Paint.Style.FILL
            })
            // Line segments coloured by charging state at that sample.
            val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeWidth = 5f; style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
            }
            for (i in 1 until samples.size) {
                val a = samples[i - 1]; val b = samples[i]
                line.color = if (b.charging) 0xFF2ECC71.toInt() else 0xFFFF9800.toInt()
                canvas.drawLine(x(a.timeMs), y(a.levelPercent),
                    x(b.timeMs), y(b.levelPercent), line)
            }
            val last = samples.last()
            canvas.drawCircle(x(last.timeMs), y(last.levelPercent), 8f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg })
            canvas.drawText("24h · ${samples.size} samples", 14f, 30f, label)
            return bmp
        }

        private fun refreshPendingIntent(context: Context, id: Int): PendingIntent =
            PendingIntent.getBroadcast(context, id * 10 + 2,
                Intent(context, BatteryWidgetProvider::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
