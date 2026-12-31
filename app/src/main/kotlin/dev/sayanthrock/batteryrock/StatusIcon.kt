package dev.sayanthrock.batteryrock

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.max

/**
 * Draws the user's chosen battery icon. Used for the live preview, the
 * ongoing notification small icon (shown in the status bar by Android)
 * and the optional overlay pill. Android does not let a normal app
 * replace the system status-bar battery icon itself; see Settings text.
 */
object StatusIcon {
    val STYLES = listOf("iPhone pill", "Android", "Ring", "Bar", "Bolt", "Percent")
    val COLORS = listOf("Auto", "Green", "Blue", "Orange", "Pink", "White", "Black")

    fun colorFor(name: String, level: Int, charging: Boolean): Int = when (name) {
        "Green" -> Color.rgb(46, 204, 113)
        "Blue" -> Color.rgb(52, 152, 219)
        "Orange" -> Color.rgb(243, 156, 18)
        "Pink" -> Color.rgb(236, 64, 160)
        "White" -> Color.WHITE
        "Black" -> Color.BLACK
        else -> when {
            charging -> Color.rgb(46, 204, 113)
            level <= 15 -> Color.rgb(231, 76, 60)
            level <= 30 -> Color.rgb(243, 156, 18)
            else -> Color.rgb(46, 204, 113)
        }
    }

    /** frame 0..2 animates the charging bolt/fill when enabled. */
    fun render(
        styleName: String, colorName: String, levelIn: Int?, charging: Boolean,
        showPercent: Boolean, animate: Boolean, frame: Int = 0,
        widthPx: Int = 192, heightPx: Int = 96
    ): Bitmap {
        val level = (levelIn ?: 0).coerceIn(0, 100)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val iconColor = colorFor(colorName, level, charging)
        val dim = Color.argb(70, Color.red(iconColor), Color.green(iconColor), Color.blue(iconColor))
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = iconColor }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = dim }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = iconColor; style = Paint.Style.STROKE
            strokeWidth = max(3f, heightPx * 0.06f)
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = iconColor; textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val w = widthPx.toFloat(); val h = heightPx.toFloat()
        val pulse = if (charging && animate) (frame % 3) * 0.08f else 0f
        val shown = (level + pulse * 100).coerceAtMost(100f)

        fun bolt(cx: Float, cy: Float, s: Float, paint: Paint) {
            val p = Path().apply {
                moveTo(cx + s * 0.15f, cy - s)
                lineTo(cx - s * 0.55f, cy + s * 0.15f)
                lineTo(cx - s * 0.05f, cy + s * 0.15f)
                lineTo(cx - s * 0.15f, cy + s)
                lineTo(cx + s * 0.55f, cy - s * 0.15f)
                lineTo(cx + s * 0.05f, cy - s * 0.15f)
                close()
            }
            c.drawPath(p, paint)
        }
        fun percentText(cx: Float, cy: Float, size: Float, paint: Paint = text) {
            if (!showPercent && styleName != "Percent") return
            paint.textSize = size
            c.drawText("$level%", cx, cy + size * 0.35f, paint)
        }

        when (styleName) {
            "Percent" -> percentText(w / 2, h / 2, h * 0.62f)
            "Ring" -> {
                val r = h * 0.40f; val cx = h * 0.5f; val cy = h / 2
                c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 0f, 360f, false,
                    Paint(stroke).apply { color = dim })
                c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), -90f,
                    shown * 3.6f, false, stroke)
                if (charging) bolt(cx, cy, h * 0.22f, fill)
                percentText(w * 0.72f, cy, h * 0.5f)
            }
            "Bar" -> {
                val rect = RectF(w * 0.04f, h * 0.30f, w * 0.96f, h * 0.70f)
                c.drawRoundRect(rect, h * 0.2f, h * 0.2f, dimPaint)
                c.drawRoundRect(
                    RectF(rect.left, rect.top,
                        rect.left + rect.width() * shown / 100f, rect.bottom),
                    h * 0.2f, h * 0.2f, fill)
                if (charging) bolt(w * 0.5f, h / 2, h * 0.2f,
                    Paint(fill).apply { color = Color.WHITE })
                percentText(w / 2, h * 0.16f, h * 0.3f)
            }
            "Bolt" -> {
                bolt(w * 0.28f, h / 2, h * 0.42f, fill)
                percentText(w * 0.68f, h / 2, h * 0.52f)
            }
            "Android" -> {
                // Vertical battery with cap, like stock Android.
                val bw = h * 0.42f; val cx = if (showPercent) w * 0.30f else w / 2
                val rect = RectF(cx - bw / 2, h * 0.16f, cx + bw / 2, h * 0.92f)
                c.drawRoundRect(RectF(cx - bw * 0.22f, h * 0.05f,
                    cx + bw * 0.22f, h * 0.16f), 4f, 4f, fill)
                c.drawRoundRect(rect, h * 0.1f, h * 0.1f, stroke)
                val innerH = rect.height() * shown / 100f
                c.drawRoundRect(RectF(rect.left + 4, rect.bottom - innerH,
                    rect.right - 4, rect.bottom - 4), h * 0.07f, h * 0.07f, fill)
                if (charging) bolt(cx, h * 0.52f, h * 0.2f,
                    Paint(fill).apply { color = Color.WHITE })
                percentText(w * 0.72f, h / 2, h * 0.5f)
            }
            else -> { // iPhone pill: horizontal rounded pill + nub
                val rect = RectF(w * 0.03f, h * 0.22f, w * 0.88f, h * 0.78f)
                c.drawRoundRect(RectF(w * 0.90f, h * 0.38f, w * 0.97f, h * 0.62f),
                    h * 0.1f, h * 0.1f, dimPaint)
                c.drawRoundRect(rect, h * 0.28f, h * 0.28f, stroke)
                val inner = RectF(rect.left + 5, rect.top + 5,
                    rect.left + 5 + (rect.width() - 10) * shown / 100f,
                    rect.bottom - 5)
                c.drawRoundRect(inner, h * 0.22f, h * 0.22f, fill)
                if (charging) bolt(rect.centerX(), h / 2, h * 0.2f,
                    Paint(fill).apply { color = Color.WHITE })
                if (showPercent) {
                    val tp = Paint(text).apply {
                        color = if (level > 45) Color.WHITE else iconColor
                    }
                    percentText(rect.centerX(), h / 2, h * 0.42f, tp)
                }
            }
        }
        return bmp
    }
}
