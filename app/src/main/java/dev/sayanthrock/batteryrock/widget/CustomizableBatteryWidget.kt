package dev.sayanthrock.batteryrock.widget
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF


import android.content.Context
import dev.sayanthrock.batteryrock.BatterySnapshot
import dev.sayanthrock.batteryrock.readBatterySnapshot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.text.Text
import androidx.glance.LocalSize
import androidx.glance.GlanceModifier
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.padding
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Spacer
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.ImageProvider
import androidx.glance.Image
import androidx.glance.layout.size
import androidx.glance.text.FontWeight

class CustomizableBatteryWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = (id as? androidx.glance.appwidget.AppWidgetId)?.appWidgetId ?: 0
        val config = WidgetConfigStore.getConfig(context, appWidgetId)
        val battery = readBatterySnapshot(context)

        provideContent {
            val size = LocalSize.current

            WidgetCard {
                Box(
                    modifier = GlanceModifier.fillMaxSize().padding(config.internalPaddingDp.dp),
                    contentAlignment = getAlignment(config)
                ) {
                    when (config.preset) {
                        LayoutPreset.COMPACT -> CompactLayout(config, size, battery)
                        LayoutPreset.CLOCK_BATTERY -> ClockBatteryLayout(config, size, battery)
                        LayoutPreset.LARGE_CIRCULAR -> LargeCircularLayout(config, size, battery)
                        LayoutPreset.WIDE -> WideLayout(config, size, battery)
                        LayoutPreset.MINIMAL -> MinimalLayout(config, size, battery)
                        LayoutPreset.CHARGING_DASHBOARD -> ChargingDashboardLayout(config, size, battery)
                    }
                }
            }
        }
    }

    private fun getAlignment(config: WidgetConfig): Alignment {
        val horizontal = when (config.horizontalAlignment) {
            0 -> Alignment.Horizontal.Start
            2 -> Alignment.Horizontal.End
            else -> Alignment.Horizontal.CenterHorizontally
        }
        val vertical = when (config.verticalAlignment) {
            0 -> Alignment.Vertical.Top
            2 -> Alignment.Vertical.Bottom
            else -> Alignment.Vertical.CenterVertically
        }
        return Alignment(horizontal, vertical)
    }
}






@androidx.compose.runtime.Composable
fun CompactLayout(config: WidgetConfig, size: DpSize, battery: BatterySnapshot) {
    val bitmap = BatteryRingGenerator.generateRingBitmap(config, battery.percentage ?: 0)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (config.ringEnabled) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Battery Ring",
                modifier = GlanceModifier.size(config.ringSizeDp.dp)
            )
            Spacer(modifier = GlanceModifier.height(config.elementSpacingDp.dp))
        }
        if (config.showPercentage) {
            Text(
                text = battery.percentageText,
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                    fontSize = config.percentageSizeSp.sp,
                    fontWeight = if (config.fontWeightBold) FontWeight.Bold else FontWeight.Normal
                )
            )
        }
        if (config.showTemperature) {
            Text(
                text = battery.temperatureText,
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.7f), night = Color(config.textColor).copy(alpha = 0.7f)),
                    fontSize = config.temperatureSizeSp.sp
                )
            )
        }
    }
}

@androidx.compose.runtime.Composable
fun ClockBatteryLayout(config: WidgetConfig, size: DpSize, battery: BatterySnapshot) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column {
            Text(
                text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()),
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                    fontSize = config.clockSizeSp.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = SimpleDateFormat("EEE, MMMM d", Locale.getDefault()).format(Date()),
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.7f), night = Color(config.textColor).copy(alpha = 0.7f)),
                    fontSize = config.dateSizeSp.sp
                )
            )
        }
        Spacer(modifier = GlanceModifier.width(16.dp))

        val bitmap = BatteryRingGenerator.generateRingBitmap(config, battery.percentage ?: 0)
        Box(contentAlignment = Alignment.Center) {
            if (config.ringEnabled) {
                Image(
                    provider = ImageProvider(bitmap),
                    contentDescription = "Battery Ring",
                    modifier = GlanceModifier.size(config.ringSizeDp.dp)
                )
            }
            if (config.showPercentage) {
                Text(
                    text = battery.percentageText,
                    style = TextStyle(
                        color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                        fontSize = config.percentageSizeSp.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun LargeCircularLayout(config: WidgetConfig, size: DpSize, battery: BatterySnapshot) {
    val bitmap = BatteryRingGenerator.generateRingBitmap(config, battery.percentage ?: 0)
    Box(contentAlignment = Alignment.Center) {
        if (config.ringEnabled) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Battery Ring",
                modifier = GlanceModifier.size((config.ringSizeDp * 2).dp)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (config.showPercentage) {
                Text(
                    text = battery.percentageText,
                    style = TextStyle(
                        color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                        fontSize = (config.percentageSizeSp * 1.5f).sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            if (config.showTemperature) {
                Text(
                    text = battery.temperatureText,
                    style = TextStyle(
                        color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.7f), night = Color(config.textColor).copy(alpha = 0.7f)),
                        fontSize = config.temperatureSizeSp.sp
                    )
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun WideLayout(config: WidgetConfig, size: DpSize, battery: BatterySnapshot) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val bitmap = BatteryRingGenerator.generateRingBitmap(config, battery.percentage ?: 0)
        if (config.ringEnabled) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Battery Ring",
                modifier = GlanceModifier.size(config.ringSizeDp.dp)
            )
            Spacer(modifier = GlanceModifier.width(config.elementSpacingDp.dp))
        }
        Column {
            if (config.showPercentage) {
                Text(
                    text = battery.percentageText,
                    style = TextStyle(
                        color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                        fontSize = config.percentageSizeSp.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            if (config.showTemperature) {
                Text(
                    text = battery.temperatureText,
                    style = TextStyle(
                        color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.7f), night = Color(config.textColor).copy(alpha = 0.7f)),
                        fontSize = config.temperatureSizeSp.sp
                    )
                )
            }
        }
    }
}

@androidx.compose.runtime.Composable
fun MinimalLayout(config: WidgetConfig, size: DpSize, battery: BatterySnapshot) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (config.showPercentage) {
            Text(
                text = battery.percentageText,
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                    fontSize = config.percentageSizeSp.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        if (config.showPercentage && config.showTemperature) {
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(text = "•", style = TextStyle(color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.5f), night = Color(config.textColor).copy(alpha = 0.5f))))
            Spacer(modifier = GlanceModifier.width(8.dp))
        }
        if (config.showTemperature) {
            Text(
                text = battery.temperatureText,
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.7f), night = Color(config.textColor).copy(alpha = 0.7f)),
                    fontSize = config.temperatureSizeSp.sp
                )
            )
        }
    }
}

@androidx.compose.runtime.Composable
fun ChargingDashboardLayout(config: WidgetConfig, size: DpSize, battery: BatterySnapshot) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = battery.percentageText,
                style = TextStyle(
                    color = ColorProvider(day = Color(config.textColor), night = Color(config.textColor)),
                    fontSize = config.percentageSizeSp.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(16.dp))
            Text(
                text = battery.statusText,
                style = TextStyle(
                    color = ColorProvider(day = Color(config.chargingColor), night = Color(config.chargingColor)),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        Text(
            text = battery.chargingLine,
            style = TextStyle(
                color = ColorProvider(day = Color(config.textColor).copy(alpha = 0.7f), night = Color(config.textColor).copy(alpha = 0.7f)),
                fontSize = 14.sp
            )
        )
    }
}
