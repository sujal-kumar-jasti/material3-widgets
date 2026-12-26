package com.example.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity as glanceStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.MaterialWidgetsApp
import com.example.R
import com.example.connectors.WeatherDetailSnapshot
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.PixelPalettes
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun routeIntent(context: Context, route: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        putExtra("open_route", route)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

object PresetWidgetBitmaps {
    private fun outfit(context: Context): Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.outfit) }.getOrNull() ?: Typeface.DEFAULT_BOLD

    fun wavyScrubber(
        palette: PixelPalette,
        progress: Float,
        width: Int = 520,
        height: Int = 44,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val midY = height / 2f
        val splitX = width * progress.coerceIn(0.05f, 0.98f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            alpha = 60
            style = Paint.Style.STROKE
            strokeWidth = 6f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(splitX, midY, width - 10f, midY, trackPaint)

        val wave = Path().apply {
            moveTo(10f, midY)
            var x = 10f
            while (x <= splitX) {
                val y = midY + sin((x / 22f) * PI).toFloat() * 9f
                lineTo(x, y)
                x += 4f
            }
        }
        c.drawPath(
            wave,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
            },
        )
        c.drawCircle(splitX, midY, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() })
        return bmp
    }

    fun uvDial(context: Context, palette: PixelPalette, uv: Double, shapeId: String, drawCardBg: Boolean = true): Bitmap {
        val size = 360
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val safe = OrganicShapePaths.safeAreaFor(shapeId)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, size.toFloat(), size.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }
        val tf = outfit(context)
        val levelLabel = when {
            uv < 3 -> "Low"
            uv < 6 -> "Moderate"
            uv < 8 -> "High"
            uv < 11 -> "Very High"
            else -> "Extreme"
        }
        c.drawText("UV index", cx, cy - 52f * safe.safeContentScale, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb(); textSize = 24f * safe.safeContentScale + 4f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        c.drawText(String.format(Locale.US, "%.0f", uv), cx, cy + 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); textSize = 96f * safe.safeContentScale + 12f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        c.drawText(levelLabel, cx, cy + 68f * safe.safeContentScale + 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb(); textSize = 26f * safe.safeContentScale + 4f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        // Scale dots
        val activeDots = (uv / 2.2).toInt().coerceIn(0, 5)
        val dotY = cy + 102f * safe.safeContentScale + 8f
        for (i in 0..4) {
            val dx = cx + (i - 2) * 28f
            c.drawCircle(dx, dotY, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i <= activeDots && uv > 0.2) palette.accent.toArgb() else palette.ink.toArgb()
                alpha = if (i <= activeDots && uv > 0.2) 255 else 48
            })
        }
        return bmp
    }

    fun sunArc(context: Context, palette: PixelPalette, sunrise: String, sunset: String, isDay: Boolean, drawCardBg: Boolean = true): Bitmap {
        val w = 540
        val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (drawCardBg) {
            c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 80f, 80f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surface.toArgb()
            })
        }
        val tf = outfit(context)
        val oval = RectF(100f, 28f, w - 100f, h + 96f)
        c.drawArc(oval, 190f, 160f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); alpha = 45; style = Paint.Style.STROKE; strokeWidth = 8f; strokeCap = Paint.Cap.ROUND
        })
        val progress = if (isDay) 0.56f else 0.96f
        c.drawArc(oval, 190f, 160f * progress, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.sunColor.toArgb(); style = Paint.Style.STROKE; strokeWidth = 9f; strokeCap = Paint.Cap.ROUND
        })
        val angleRad = Math.toRadians(190.0 + 160.0 * progress)
        val rx = oval.width() / 2f
        val ry = oval.height() / 2f
        val sx = oval.centerX() + rx * cos(angleRad).toFloat()
        val sy = oval.centerY() + ry * sin(angleRad).toFloat()
        c.drawCircle(sx, sy, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.sunColor.toArgb() })

        c.drawText("↑ $sunrise", 36f, h / 2f + 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); textSize = 24f; typeface = tf
        })
        c.drawText("↓ $sunset", w - 36f, h / 2f + 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); textSize = 24f; typeface = tf; textAlign = Paint.Align.RIGHT
        })
        return bmp
    }

    fun deviceRingsPanel(
        context: Context,
        palette: PixelPalette,
        phonePct: Int,
        budsPct: Int?,
        budsLabel: String,
        storagePct: Int,
        storageLabel: String,
        ramPct: Int,
        ramLabel: String,
        drawCardBg: Boolean = true,
    ): Bitmap {
        val w = 680
        val h = 240
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (drawCardBg) {
            c.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 52f, 52f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surface.toArgb()
            })
        }
        val tf = outfit(context)
        val items = listOf(
            Triple(phonePct.toFloat() / 100f, "$phonePct%", "Phone"),
            Triple((budsPct ?: 0).toFloat() / 100f, budsPct?.let { "$it%" } ?: "—", budsLabel.take(8)),
            Triple(storagePct.toFloat() / 100f, storageLabel, "Storage"),
            Triple(ramPct.toFloat() / 100f, ramLabel, "Memory"),
        )
        val slotW = w / 4f
        items.forEachIndexed { idx, (ratio, value, label) ->
            val cx = slotW * idx + slotW / 2f
            val cy = 104f
            val r = 56f
            val oval = RectF(cx - r, cy - r, cx + r, cy + r)
            c.drawArc(oval, 135f, 270f, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb(); alpha = 35; style = Paint.Style.STROKE; strokeWidth = 14f; strokeCap = Paint.Cap.ROUND
            })
            c.drawArc(oval, 135f, 270f * ratio.coerceIn(0.05f, 1f), false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (idx % 2 == 0) palette.accent.toArgb() else palette.accentSecondary.toArgb()
                style = Paint.Style.STROKE; strokeWidth = 14f; strokeCap = Paint.Cap.ROUND
            })
            c.drawText(value, cx, cy + 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb(); textSize = 24f; typeface = tf; textAlign = Paint.Align.CENTER
            })
            c.drawText(label, cx, cy + 82f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.inkMuted.toArgb(); textSize = 20f; typeface = tf; textAlign = Paint.Align.CENTER
            })
        }
        return bmp
    }

    fun batteryBlocks(context: Context, palette: PixelPalette, pct: Int, isCharging: Boolean, shapeId: String, drawCardBg: Boolean = true): Bitmap {
        val size = 360
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, size / 2f, size / 2f, size.toFloat(), size.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }
        val tf = outfit(context)
        val blocks = 8
        val lit = ((pct / 100f) * blocks).toInt().coerceIn(0, blocks)
        val startX = 72f
        val startY = 82f
        val bw = 46f
        val bh = 46f
        val gap = 12f
        for (i in 0 until blocks) {
            val row = i / 4
            val col = i % 4
            val left = startX + col * (bw + gap)
            val top = startY + row * (bh + gap)
            val isOn = i < lit
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    !isOn -> palette.surfaceAlt.toArgb()
                    i % 2 == 0 -> palette.accent.toArgb()
                    else -> palette.accentSecondary.toArgb()
                }
            }
            if (i % 3 == 0) c.drawCircle(left + bw / 2f, top + bh / 2f, bw / 2f, paint)
            else c.drawRoundRect(RectF(left, top, left + bw, top + bh), 14f, 14f, paint)
        }
        c.drawText(if (isCharging) "CHARGING" else "BATTERY", size / 2f, 236f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb(); textSize = 18f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        c.drawText("$pct%", size / 2f, 294f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); textSize = 56f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        return bmp
    }

    fun tearOffDay(context: Context, palette: PixelPalette, date: LocalDate, shapeId: String, drawCardBg: Boolean = true): Bitmap {
        val size = 360
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, size / 2f, size / 2f, size.toFloat(), size.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }
        val tf = outfit(context)
        val month = date.month.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).uppercase()
        c.drawText(month, size / 2f, 128f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb(); textSize = 38f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        c.drawText(date.dayOfMonth.toString(), size / 2f, 250f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); textSize = 128f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        val dow = date.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault())
        c.drawText(dow, size / 2f, 296f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb(); textSize = 24f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        return bmp
    }

    fun photoFrame(
        context: Context,
        palette: PixelPalette,
        uriString: String?,
        shapeId: String,
        drawPlaceholderBg: Boolean = true,
    ): Bitmap {
        val size = 360
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val shapePath = OrganicShapePaths.buildAndroidPath(shapeId, size / 2f, size / 2f, size.toFloat(), size.toFloat())
        val loaded = uriString?.let { raw ->
            runCatching {
                context.contentResolver.openInputStream(Uri.parse(raw))?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
        if (loaded != null) {
            c.save()
            c.clipPath(shapePath)
            val srcRatio = loaded.width.toFloat() / loaded.height.coerceAtLeast(1)
            val dstRect = Rect(0, 0, size, size)
            val srcRect = if (srcRatio > 1f) {
                val cropW = loaded.height
                val left = (loaded.width - cropW) / 2
                Rect(left, 0, left + cropW, loaded.height)
            } else {
                val cropH = loaded.width
                val top = (loaded.height - cropH) / 2
                Rect(0, top, loaded.width, top + cropH)
            }
            c.drawBitmap(loaded, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG))
            c.restore()
            // Subtle inner ring border
            c.drawPath(shapePath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surface.toArgb(); style = Paint.Style.STROKE; strokeWidth = 10f
            })
        } else {
            if (drawPlaceholderBg) {
                c.drawPath(shapePath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() })
            }
            val tf = outfit(context)
            c.drawText("PHOTO FRAME", size / 2f, size / 2f - 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb(); textSize = 24f; typeface = tf; textAlign = Paint.Align.CENTER
            })
            c.drawText("Tap to pick photo", size / 2f, size / 2f + 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.inkMuted.toArgb(); textSize = 20f; typeface = tf; textAlign = Paint.Align.CENTER
            })
        }
        return out
    }
}

// 16. Wide Multi-Metric Weather Strip (4x2)
class WideWeatherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("wide_weather"), context)
        val snap = WeatherDetailSnapshot.fromJsonString(settings?.weatherDetailJson.orEmpty())
        val city = if (settings?.hasRawCoordsCityName == true) "Updating…" else (settings?.weatherCityName ?: "Local").substringBefore(',')
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(26.dp).background(colors.surface)
                    .clickable(glanceStartActivity(routeIntent(context, "weather"))).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(city, maxLines = 1, style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        Text(snap?.conditionLabel ?: settings?.weatherConditionLabel ?: "Clear", maxLines = 1, style = TextStyle(color = colors.inkMuted, fontSize = 11.sp))
                    }
                    Text("${snap?.tempC ?: "—"}°", style = TextStyle(color = colors.ink, fontSize = 34.sp, fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    StatMini("H/L", "${snap?.highC ?: "—"}/${snap?.lowC ?: "—"}°", colors, GlanceModifier.defaultWeight())
                    StatMini("Feels", "${snap?.feelsLikeC ?: "—"}°", colors, GlanceModifier.defaultWeight())
                    StatMini("Wind", "${snap?.windKmh ?: "—"} km/h", colors, GlanceModifier.defaultWeight())
                    StatMini("Hum", "${snap?.humidityPct ?: "—"}%", colors, GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun StatMini(label: String, value: String, colors: GlanceThemeTokens, modifier: GlanceModifier) {
    Column(modifier = modifier) {
        Text(label, style = TextStyle(color = colors.inkMuted, fontSize = 9.sp))
        Text(value, maxLines = 1, style = TextStyle(color = colors.ink, fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
}

// 17. UV Index Scalloped Dial (2x2)
class UvDialWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("uv_dial")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("uv_dial") ?: "scallop"
        val snap = WeatherDetailSnapshot.fromJsonString(settings?.weatherDetailJson.orEmpty())
        val bmp = PresetWidgetBitmaps.uvDial(context, palette, snap?.uvIndex ?: 0.0, shapeId, drawCardBg = !colors.isSystem)
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "weather"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(ImageProvider(bmp), contentDescription = "UV Index", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 18. Sunrise / Sunset Arc Pill (3x1)
class SunArcWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("sun_arc")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val snap = WeatherDetailSnapshot.fromJsonString(settings?.weatherDetailJson.orEmpty())
        val bmp = PresetWidgetBitmaps.sunArc(context, palette, snap?.sunrise ?: "06:30", snap?.sunset ?: "18:30", snap?.isDay ?: true, drawCardBg = !colors.isSystem)
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "weather"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes("stadium", isWide = true)), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
                }
                Image(ImageProvider(bmp), contentDescription = "Sunrise and Sunset", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 19. 4-Ring Device Stats Panel: Phone, Buds, Storage & RAM (4x2)
class DeviceRingsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("device_rings")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val tel = app?.container?.deviceConnector?.readTelemetry()
        val gear = app?.container?.bluetoothConnector?.readConnectedGear()?.firstOrNull()
        val bmp = PresetWidgetBitmaps.deviceRingsPanel(
            context = context,
            palette = palette,
            phonePct = tel?.batteryPct ?: 0,
            budsPct = gear?.batteryPct,
            budsLabel = gear?.name ?: "Buds",
            storagePct = tel?.storageUsedPct ?: 0,
            storageLabel = "${String.format(Locale.US, "%.0f", tel?.storageFreeGb ?: 0.0)}G",
            ramPct = tel?.ramUsedPct ?: 0,
            ramLabel = "${String.format(Locale.US, "%.1f", tel?.ramUsedGb ?: 0.0)}G",
            drawCardBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "focus_battery"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes("squircle", isWide = true)), contentDescription = null, contentScale = ContentScale.FillBounds, modifier = GlanceModifier.fillMaxSize())
                }
                Image(ImageProvider(bmp), contentDescription = "Device Stats Rings", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 20. Horizontal Battery Pill (2x1)
class BatteryPillWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("battery_pill"), context)
        val tel = app?.container?.deviceConnector?.readTelemetry()
        val pct = tel?.batteryPct ?: 0
        provideContent {
            Row(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(40.dp).background(colors.surface)
                    .clickable(glanceStartActivity(routeIntent(context, "focus_battery"))).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(if (tel?.isCharging == true) "⚡" else "🔋", style = TextStyle(fontSize = 18.sp))
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text("$pct%", style = TextStyle(color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(if (tel?.isCharging == true) "Charging" else "${String.format(Locale.US, "%.0f", tel?.tempC ?: 0.0)}°C", style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

// 21. Geometric Battery Blocks (2x2)
class BatteryBlocksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("battery_blocks")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("battery_blocks") ?: "cutout"
        val tel = app?.container?.deviceConnector?.readTelemetry()
        val bmp = PresetWidgetBitmaps.batteryBlocks(
            context, palette, tel?.batteryPct ?: 0, tel?.isCharging ?: false,
            shapeId, drawCardBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "focus_battery"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(ImageProvider(bmp), contentDescription = "Battery Blocks", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 22. Single-Contact Widget (2x2)
class SingleContactWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("single_contact"), context)
        val name = settings?.pinnedContactName.orEmpty()
        val phone = settings?.pinnedContactPhone.orEmpty()
        val initials = settings?.pinnedContactInitials.orEmpty().ifBlank { "?" }
        val hasPerson = name.isNotBlank() && phone.isNotBlank()

        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(36.dp).background(colors.surface).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = GlanceModifier.size(52.dp).cornerRadius(26.dp).background(colors.accent)
                        .clickable(
                            if (hasPerson) glanceStartActivity(app!!.container.contactsConnector.dialIntent(phone))
                            else glanceStartActivity(routeIntent(context, "widgets"))
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(initials, style = TextStyle(color = colors.surface, fontSize = 19.sp, fontWeight = FontWeight.Bold))
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = if (hasPerson) name.substringBefore(' ') else "Pick Person",
                    maxLines = 1,
                    style = TextStyle(color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                if (hasPerson) {
                    Row(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = GlanceModifier.cornerRadius(12.dp).background(colors.surfaceAlt)
                                .clickable(glanceStartActivity(app!!.container.contactsConnector.dialIntent(phone)))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("Call", style = TextStyle(color = colors.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)) }
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Box(
                            modifier = GlanceModifier.cornerRadius(12.dp).background(colors.surfaceAlt)
                                .clickable(glanceStartActivity(app!!.container.contactsConnector.smsIntent(phone)))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) { Text("SMS", style = TextStyle(color = colors.ink, fontSize = 10.sp, fontWeight = FontWeight.Bold)) }
                    }
                } else {
                    Text("Tap to choose", style = TextStyle(color = colors.inkMuted, fontSize = 10.sp))
                }
            }
        }
    }
}

// 23. Tear-Off Day Pill (2x2)
class CalendarTearOffWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("calendar_tearoff")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("calendar_tearoff") ?: "dome"
        val bmp = PresetWidgetBitmaps.tearOffDay(context, palette, LocalDate.now(), shapeId, drawCardBg = !colors.isSystem)
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "calendar"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(ImageProvider(bmp), contentDescription = "Today's Date", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 24. 3-Day Horizontal Calendar Strip (4x1)
class CalendarThreeDayWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("calendar_three_day"), context)
        val today = LocalDate.now()
        val days = (0..2).map { today.plusDays(it.toLong()) }
        val counts = days.map { d -> runCatching { app?.container?.calendarConnector?.readEventsForDay(d)?.size ?: 0 }.getOrDefault(0) }
        provideContent {
            Row(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(36.dp).background(colors.surface)
                    .clickable(glanceStartActivity(routeIntent(context, "calendar"))).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                days.forEachIndexed { idx, d ->
                    val isToday = idx == 0
                    Column(
                        modifier = GlanceModifier.defaultWeight().cornerRadius(22.dp)
                            .background(if (isToday) colors.accent else colors.surfaceAlt)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            d.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()),
                            style = TextStyle(color = if (isToday) colors.surface else colors.inkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            d.dayOfMonth.toString(),
                            style = TextStyle(color = if (isToday) colors.surface else colors.ink, fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            if (counts[idx] == 0) "Free" else "${counts[idx]} ev",
                            style = TextStyle(color = if (isToday) colors.surface else colors.accent, fontSize = 9.sp),
                        )
                    }
                    if (idx < 2) Spacer(modifier = GlanceModifier.width(6.dp))
                }
            }
        }
    }
}

// 25. Reminders Checklist Widget (2x2)
private val KEY_REMINDER_ID = ActionParameters.Key<String>("reminder_id")

class RemindersListWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("reminders_list"), context)
        val items = settings?.reminders.orEmpty().take(3)
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(26.dp).background(colors.surface).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("REMINDERS", style = TextStyle(color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = GlanceModifier.height(6.dp))
                items.forEach { item ->
                    Row(
                        modifier = GlanceModifier.fillMaxWidth().cornerRadius(12.dp).background(colors.surfaceAlt)
                            .clickable(actionRunCallback<ToggleReminderAction>(actionParametersOf(KEY_REMINDER_ID to item.id)))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (item.done) "✓" else "○", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            item.text,
                            maxLines = 1,
                            style = TextStyle(
                                color = if (item.done) colors.inkMuted else colors.ink,
                                fontSize = 11.sp,
                            ),
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(4.dp))
                }
            }
        }
    }
}

class ToggleReminderAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[KEY_REMINDER_ID] ?: return
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.preferences.toggleReminder(id)
        RemindersListWidget().updateAll(context)
    }
}

// 26. Daily Note Widget (2x2)
class DailyNoteWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("daily_note"), context)
        val note = settings?.dailyNoteText ?: "Tap to write a note"
        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(26.dp).background(colors.surface)
                    .clickable(glanceStartActivity(routeIntent(context, "home"))).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("DAILY NOTE", style = TextStyle(color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(note, maxLines = 4, style = TextStyle(color = colors.ink, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            }
        }
    }
}

// 27. Quick Toggles Strip (4x1)
class QuickTogglesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val palette = PixelPalettes.resolve(settings?.colorForWidget("quick_toggles"), context)
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("quick_toggles"), context)
        val torchOn = settings?.torchEnabled ?: false
        val dndIntent = Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val soundIntent = Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        provideContent {
            Row(
                modifier = GlanceModifier.fillMaxSize().cornerRadius(40.dp).background(colors.surface).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TogglePill(if (torchOn) "Torch On" else "Torch", if (torchOn) ColorProvider(palette.sunColor) else colors.surfaceAlt, colors.ink, actionRunCallback<ToggleTorchAction>(), GlanceModifier.defaultWeight())
                Spacer(modifier = GlanceModifier.width(6.dp))
                TogglePill("DND", colors.surfaceAlt, colors.ink, glanceStartActivity(dndIntent), GlanceModifier.defaultWeight())
                Spacer(modifier = GlanceModifier.width(6.dp))
                TogglePill("Sound", colors.surfaceAlt, colors.ink, glanceStartActivity(soundIntent), GlanceModifier.defaultWeight())
                Spacer(modifier = GlanceModifier.width(6.dp))
                TogglePill("Alarm", colors.accent, colors.surface, glanceStartActivity(alarmIntent), GlanceModifier.defaultWeight())
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun TogglePill(
    label: String,
    bg: androidx.glance.unit.ColorProvider,
    fg: androidx.glance.unit.ColorProvider,
    action: androidx.glance.action.Action,
    modifier: GlanceModifier,
) {
    Box(
        modifier = modifier.cornerRadius(20.dp).background(bg).clickable(action).padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, maxLines = 1, style = TextStyle(color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
}

// 28. Organic Photo Frame Widget (2x2)
class PhotoFrameWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("photo_frame")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("photo_frame") ?: "gem"
        val photoUri = settings?.photoFrameUri
        val bmp = PresetWidgetBitmaps.photoFrame(
            context, palette, photoUri, shapeId, drawPlaceholderBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "widgets"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem && photoUri.isNullOrBlank()) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(ImageProvider(bmp), contentDescription = "Photo Frame", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

class WideWeatherWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class UvDialWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class SunArcWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class DeviceRingsWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class BatteryPillWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class BatteryBlocksWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class SingleContactWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class CalendarTearOffWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class CalendarThreeDayWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class RemindersListWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class DailyNoteWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class QuickTogglesWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class PhotoFrameWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
