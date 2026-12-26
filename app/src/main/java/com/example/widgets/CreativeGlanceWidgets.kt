package com.example.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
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
import com.example.MaterialWidgetsApp
import com.example.R
import com.example.connectors.CompassTorchManager
import com.example.connectors.DailyQuotesDeck
import com.example.connectors.MediaAndAlertsListenerService
import com.example.core.model.DataAvailability
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.PixelPalettes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object ExtraWidgetBitmaps {
    private const val SIZE = 360

    private fun outfit(context: Context): Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.outfit) }.getOrNull() ?: Typeface.DEFAULT_BOLD

    /** Fits text smoothly inside a max pixel width so titles never clip inside pinched shapes. */
    private fun fitTextSize(text: String, baseSize: Float, minSize: Float, maxWidth: Float, paint: Paint): Float {
        var s = baseSize
        paint.textSize = s
        while (s > minSize && paint.measureText(text) > maxWidth) {
            s -= 2f
            paint.textSize = s
        }
        return s
    }

    fun orbitalRingCard(
        context: Context,
        palette: PixelPalette,
        topLabel: String,
        bigValue: String,
        bottomLabel: String,
        progress: Float,
        shapeId: String,
        openArc: Boolean = false,
        drawCardBg: Boolean = true,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE / 2f
        val safe = OrganicShapePaths.safeAreaFor(shapeId)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, SIZE.toFloat(), SIZE.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }

        val r = SIZE * safe.dialRadiusRatio
        val oval = RectF(cx - r, cy - r, cx + r, cy + r)
        val startAngle = if (openArc) 135f else -90f
        val sweepMax = if (openArc) 270f else 360f
        val stroke = (22f * safe.safeContentScale + 4f)
        c.drawArc(oval, startAngle, sweepMax, false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            alpha = 34
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        })
        c.drawArc(oval, startAngle, (progress.coerceIn(0.03f, 1f) * sweepMax), false, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        })

        val tf = outfit(context)
        val maxTextW = r * 1.62f
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb(); typeface = tf; textAlign = Paint.Align.CENTER
        }
        topPaint.textSize = fitTextSize(topLabel.uppercase(), 18f, 12f, maxTextW, topPaint)
        c.drawText(topLabel.uppercase(), cx, cy - r * 0.34f, topPaint)

        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); typeface = tf; textAlign = Paint.Align.CENTER
        }
        val cleanBig = if (bigValue.length > 14) bigValue.take(13) + "…" else bigValue
        bigPaint.textSize = fitTextSize(cleanBig, 50f * safe.safeContentScale + 8f, 20f, maxTextW, bigPaint)
        c.drawText(cleanBig, cx, cy + 12f, bigPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb(); typeface = tf; textAlign = Paint.Align.CENTER
        }
        val cleanSub = if (bottomLabel.length > 22) bottomLabel.take(21) + "…" else bottomLabel
        subPaint.textSize = fitTextSize(cleanSub, 18f, 12f, maxTextW, subPaint)
        c.drawText(cleanSub, cx, cy + r * 0.42f, subPaint)
        return bmp
    }

    fun liquidBubbleCard(
        context: Context,
        palette: PixelPalette,
        topLabel: String,
        bigValue: String,
        subLabel: String,
        fillRatio: Float,
        shapeId: String,
        drawCardBg: Boolean = true,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE / 2f
        val safe = OrganicShapePaths.safeAreaFor(shapeId)
        val clipPath = OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, SIZE.toFloat(), SIZE.toFloat())
        c.save()
        c.clipPath(clipPath)
        if (drawCardBg) {
            c.drawColor(palette.surface.toArgb())
        }

        val levelY = SIZE * (1f - fillRatio.coerceIn(0.10f, 0.90f))
        val wave = Path().apply {
            moveTo(0f, SIZE.toFloat())
            lineTo(0f, levelY)
            for (x in 0..SIZE step 18) {
                val y = levelY + sin((x / 52f) * PI).toFloat() * 14f
                lineTo(x.toFloat(), y)
            }
            lineTo(SIZE.toFloat(), SIZE.toFloat())
            close()
        }
        c.drawPath(wave, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb(); alpha = 105 })
        val wave2 = Path().apply {
            moveTo(0f, SIZE.toFloat())
            lineTo(0f, levelY + 12f)
            for (x in 0..SIZE step 18) {
                val y = levelY + 12f + cos((x / 60f) * PI).toFloat() * 11f
                lineTo(x.toFloat(), y)
            }
            lineTo(SIZE.toFloat(), SIZE.toFloat())
            close()
        }
        c.drawPath(wave2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentSecondary.toArgb(); alpha = 150 })
        c.restore()

        val tf = outfit(context)
        val maxW = SIZE * safe.safeContentScale * 0.85f
        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb(); textSize = 18f; typeface = tf; textAlign = Paint.Align.CENTER
        }
        c.drawText(topLabel.uppercase().take(14), cx, cy - 42f * safe.safeContentScale - 4f, topPaint)

        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); typeface = tf; textAlign = Paint.Align.CENTER
        }
        bigPaint.textSize = fitTextSize(bigValue, 62f * safe.safeContentScale + 6f, 28f, maxW, bigPaint)
        c.drawText(bigValue.take(10), cx, cy + 16f, bigPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); typeface = tf; textAlign = Paint.Align.CENTER
        }
        subPaint.textSize = fitTextSize(subLabel, 20f, 13f, maxW, subPaint)
        c.drawText(subLabel.take(20), cx, cy + 56f * safe.safeContentScale + 4f, subPaint)
        return bmp
    }

    /** Sleek dark-bezel compass dial with tick marks and bright North pointer. */
    fun compassDialCard(
        context: Context,
        palette: PixelPalette,
        degrees: Float,
        torchOn: Boolean,
        shapeId: String,
        drawCardBg: Boolean = true,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE / 2f
        val safe = OrganicShapePaths.safeAreaFor(shapeId)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, SIZE.toFloat(), SIZE.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink.toArgb() },
            )
        }

        val tf = outfit(context)
        val outerR = SIZE * safe.dialRadiusRatio + 10f
        // Degree ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.surface.toArgb(); strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 24) {
            val a = Math.toRadians(i * 15.0)
            val isMajor = i % 6 == 0
            val rIn = outerR - if (isMajor) 18f else 10f
            tickPaint.strokeWidth = if (isMajor) 4f else 2.2f
            tickPaint.alpha = if (isMajor) 220 else 95
            c.drawLine(
                cx + rIn * cos(a).toFloat(),
                cy + rIn * sin(a).toFloat(),
                cx + outerR * cos(a).toFloat(),
                cy + outerR * sin(a).toFloat(),
                tickPaint,
            )
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.surface.toArgb(); alpha = 200; textSize = 22f; typeface = tf; textAlign = Paint.Align.CENTER
        }
        val labelR = outerR - 36f
        c.drawText("N", cx, cy - labelR + 8f, Paint(labelPaint).apply { color = palette.accentSecondary.toArgb(); alpha = 255 })
        c.drawText("S", cx, cy + labelR + 8f, labelPaint)
        c.drawText("E", cx + labelR, cy + 8f, labelPaint)
        c.drawText("W", cx - labelR, cy + 8f, labelPaint)

        // Needle rotated by -degrees so N points accurately
        val rad = Math.toRadians((-degrees - 90f).toDouble())
        val tipR = labelR - 12f
        val tailR = labelR * 0.42f
        val nx = cx + tipR * cos(rad).toFloat()
        val ny = cy + tipR * sin(rad).toFloat()
        val sx = cx - tailR * cos(rad).toFloat()
        val sy = cy - tailR * sin(rad).toFloat()
        c.drawLine(cx, cy, sx, sy, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.surface.toArgb(); alpha = 150; strokeWidth = 10f; strokeCap = Paint.Cap.ROUND
        })
        c.drawLine(cx, cy, nx, ny, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb(); strokeWidth = 14f; strokeCap = Paint.Cap.ROUND
        })
        c.drawCircle(cx, cy, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (torchOn) palette.sunColor.toArgb() else palette.surface.toArgb()
        })
        c.drawText("${degrees.toInt()}° ${CompassTorchManager.cardinalDirection(degrees)}", cx, cy + 54f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.surface.toArgb(); textSize = 22f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        return bmp
    }

    fun quoteCard(
        context: Context,
        palette: PixelPalette,
        quote: String,
        author: String,
        shapeId: String,
        drawCardBg: Boolean = true,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val safe = OrganicShapePaths.safeAreaFor(shapeId)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, SIZE / 2f, SIZE / 2f, SIZE.toFloat(), SIZE.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }
        val tf = outfit(context)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb(); textSize = 24f * safe.safeContentScale + 4f; typeface = tf; textAlign = Paint.Align.CENTER
        }
        val charsPerLine = if (safe.isCompactContent) 16 else 21
        val words = quote.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (w in words) {
            val test = if (current.isEmpty()) w else "$current $w"
            if (test.length > charsPerLine && current.isNotEmpty()) {
                lines.add(current)
                current = w
            } else {
                current = test
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        val startY = SIZE * 0.44f - (lines.size - 1) * 15f
        lines.take(4).forEachIndexed { idx, line ->
            c.drawText(line, SIZE / 2f, startY + idx * 32f, textPaint)
        }
        c.drawText("— $author", SIZE / 2f, SIZE * 0.77f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb(); textSize = 18f; typeface = tf; textAlign = Paint.Align.CENTER
        })
        return bmp
    }
}

// 9. Upgraded Wavy Now Playing & Media Controller (4x2)
class NowPlayingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("now_playing")
        val palette = PixelPalettes.resolve(paletteId, context)
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("now_playing") ?: "squircle"
        val cornerDp = when (shapeId) {
            "pill", "stadium" -> 40.dp
            "circle", "scallop", "cookie", "clover", "burst", "cloud" -> 34.dp
            "squircle", "arch", "dome", "cutout" -> 28.dp
            else -> 22.dp
        }
        val enabled = MediaAndAlertsListenerService.isEnabled(context)
        if (enabled) MediaAndAlertsListenerService.refreshSnapshot(context)
        val snap = MediaAndAlertsListenerService.nowPlaying.value
        val waveBmp = PresetWidgetBitmaps.wavyScrubber(palette, if (snap.hasSession) snap.progressRatio else 0.12f)

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(cornerDp)
                    .background(colors.surface)
                    .clickable(glanceStartActivity(routeIntent(context, "media_hub")))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (snap.albumArt != null) {
                        Image(
                            provider = ImageProvider(snap.albumArt),
                            contentDescription = "Album art",
                            contentScale = ContentScale.Crop,
                            modifier = GlanceModifier.size(48.dp).cornerRadius(16.dp),
                        )
                    } else {
                        Box(
                            modifier = GlanceModifier.size(48.dp).cornerRadius(16.dp).background(colors.accentSecondary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("♪", style = TextStyle(color = colors.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (enabled) snap.title else "Enable Media Access",
                            maxLines = 1,
                            style = TextStyle(color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (enabled) snap.artist else "Tap to open Media Hub",
                            maxLines = 1,
                            style = TextStyle(color = colors.inkMuted, fontSize = 11.sp),
                        )
                    }
                    if (snap.durationMs > 0L) {
                        Text(
                            text = "${snap.positionLabel()} / ${snap.durationLabel()}",
                            style = TextStyle(color = colors.inkMuted, fontSize = 9.sp),
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Image(
                    provider = ImageProvider(waveBmp),
                    contentDescription = "Playback progress",
                    contentScale = ContentScale.FillBounds,
                    modifier = GlanceModifier.fillMaxWidth().height(16.dp),
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MediaPill("Prev", colors.surfaceAlt, colors.ink, actionRunCallback<MediaPrevAction>())
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    MediaPill(if (snap.isPlaying) "Pause" else "Play", colors.accent, colors.surface, actionRunCallback<MediaToggleAction>())
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    MediaPill("Next", colors.surfaceAlt, colors.ink, actionRunCallback<MediaNextAction>())
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun MediaPill(
    label: String,
    bg: androidx.glance.unit.ColorProvider,
    fg: androidx.glance.unit.ColorProvider,
    action: androidx.glance.action.Action,
) {
    Box(
        modifier = GlanceModifier
            .cornerRadius(16.dp)
            .background(bg)
            .clickable(action)
            .padding(horizontal = 13.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = label, style = TextStyle(color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold))
    }
}

class MediaToggleAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MediaAndAlertsListenerService.sendTransportAction(context, "toggle")
        NowPlayingWidget().updateAll(context)
    }
}
class MediaNextAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MediaAndAlertsListenerService.sendTransportAction(context, "next")
        NowPlayingWidget().updateAll(context)
    }
}
class MediaPrevAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        MediaAndAlertsListenerService.sendTransportAction(context, "prev")
        NowPlayingWidget().updateAll(context)
    }
}

// 10. Health & Steps Open-Arc Orbital Ring (2x2)
class StepsRingWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val paletteId = settings?.colorForWidget("steps_ring")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("steps_ring") ?: "circle"
        val steps = bindings["health.steps"]?.numericValue?.toInt() ?: 0
        val goal = (settings?.stepsGoal ?: 8000).coerceAtLeast(1)
        val sleep = bindings["health.sleep"]?.displayValue ?: "Goal $goal"
        val bmp = ExtraWidgetBitmaps.orbitalRingCard(
            context = context,
            palette = palette,
            topLabel = "STEPS",
            bigValue = if (steps > 0) String.format(java.util.Locale.US, "%,d", steps) else "0",
            bottomLabel = sleep,
            progress = steps.toFloat() / goal.toFloat(),
            shapeId = shapeId,
            openArc = true,
            drawCardBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "steps"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(provider = ImageProvider(bmp), contentDescription = "Steps Ring", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 11. Calendar Countdown (2x2) — FIXED: Shows real event title, never truncated "All day "!
class CalendarCountdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val paletteId = settings?.colorForWidget("calendar_countdown")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("calendar_countdown") ?: "arch"
        val next = bindings["calendar.next_event"]
        val realTitle = next?.displayValue?.takeIf { it.isNotBlank() && it != "Locked" } ?: "Free"
        val sub = next?.secondaryText?.takeIf { it.isNotBlank() } ?: (settings?.countdownTitle ?: "No events")
        val bmp = ExtraWidgetBitmaps.orbitalRingCard(
            context = context,
            palette = palette,
            topLabel = "NEXT UP",
            bigValue = realTitle,
            bottomLabel = sub,
            progress = if (next != null && next.availability == DataAvailability.READY && realTitle != "No upcoming events") 0.72f else 0.14f,
            shapeId = shapeId,
            drawCardBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "calendar"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(provider = ImageProvider(bmp), contentDescription = "Calendar Countdown", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 12. Screen Time Liquid Bubble (2x2) — FIXED binding key "usage.screen_time"
class ScreenBubbleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val paletteId = settings?.colorForWidget("screen_bubble")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("screen_bubble") ?: "teardrop"
        val liveScreen = runCatching {
            app?.container?.usageConnector?.readAll()?.firstOrNull { it.bind == "usage.screen_time" }
        }.getOrNull()
        val screen = liveScreen ?: bindings["usage.screen_time"]
        val mins = screen?.numericValue?.toFloat() ?: 0f
        val bmp = ExtraWidgetBitmaps.liquidBubbleCard(
            context = context,
            palette = palette,
            topLabel = "SCREEN TIME",
            bigValue = screen?.displayValue?.takeIf { it != "Locked" } ?: "—",
            subLabel = if (screen?.availability == DataAvailability.READY) "Today · excl. launcher" else "Allow Usage",
            fillRatio = (mins / 240f).coerceIn(0.12f, 0.9f),
            shapeId = shapeId,
            drawCardBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "usage"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(provider = ImageProvider(bmp), contentDescription = "Screen Time Bubble", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 13. Battery & Connected Gear Liquid Bubble (2x2) — live telemetry!
class BatteryBubbleWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("battery_bubble")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("battery_bubble") ?: "cookie"
        val tel = app?.container?.deviceConnector?.readTelemetry()
        val batt = tel?.batteryPct ?: 0
        val bt = app?.container?.bluetoothConnector?.readConnectedGear()?.firstOrNull()
        val sub = when {
            tel?.isCharging == true -> "Charging ⚡"
            bt != null -> "${bt.name.take(10)} ${bt.batteryPct?.let { "$it%" } ?: ""}"
            else -> "Phone battery"
        }
        val bmp = ExtraWidgetBitmaps.liquidBubbleCard(
            context = context,
            palette = palette,
            topLabel = "BATTERY",
            bigValue = "$batt%",
            subLabel = sub,
            fillRatio = batt / 100f,
            shapeId = shapeId,
            drawCardBg = !colors.isSystem,
        )
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "focus_battery"))),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(provider = ImageProvider(bmp), contentDescription = "Battery Liquid Bubble", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

// 14. Daily Quote & Affirmation (3x2)
class DailyQuoteWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("daily_quote")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("daily_quote") ?: "pill"
        val q = DailyQuotesDeck.at(settings?.quoteIndex ?: 0)
        val bmp = ExtraWidgetBitmaps.quoteCard(context, palette, q.text, q.author, shapeId, drawCardBg = !colors.isSystem)
        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(actionRunCallback<ShuffleQuoteAction>()),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(ImageProvider(shapeDrawableRes(shapeId)), contentDescription = null, contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
                }
                Image(provider = ImageProvider(bmp), contentDescription = "Daily Quote — tap to shuffle", contentScale = ContentScale.Fit, modifier = GlanceModifier.fillMaxSize())
            }
        }
    }
}

class ShuffleQuoteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.preferences.nextQuote(DailyQuotesDeck.all.size)
        DailyQuoteWidget().updateAll(context)
    }
}

// 15. Dark-Bezel Compass & Quick Torch Tools (2x2) — live heading, zero manual refresh button
class CompassToolsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("compass_tools")
        val palette = PixelPalettes.resolve(paletteId, context)
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("compass_tools") ?: "burst"
        val torchOn = settings?.torchEnabled ?: false
        val liveHeading = runCatching { CompassTorchManager.readOneShotHeading(context) }.getOrNull()
        val heading = if (liveHeading != null) {
            app?.container?.preferences?.setCompassHeading(liveHeading)
            liveHeading
        } else {
            settings?.compassHeadingDeg ?: 0f
        }
        val bmp = ExtraWidgetBitmaps.compassDialCard(context, palette, heading, torchOn, shapeId, drawCardBg = !colors.isSystem)
        provideContent {
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (colors.isSystem) {
                    Image(
                        provider = ImageProvider(shapeDrawableRes(shapeId)),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(colors.ink),
                        modifier = GlanceModifier.fillMaxSize(),
                    )
                }
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Compass & Torch — tap for live compass",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(routeIntent(context, "compass"))),
                )
                Row(
                    modifier = GlanceModifier.fillMaxSize().padding(bottom = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MediaPill(
                        label = if (torchOn) "On" else "Torch",
                        bg = if (torchOn) ColorProvider(palette.sunColor) else colors.surfaceAlt,
                        fg = colors.ink,
                        action = actionRunCallback<ToggleTorchAction>(),
                    )
                }
            }
        }
    }
}

class ToggleTorchAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.toolsConnector.act("toggle_torch", emptyMap())
        CompassToolsWidget().updateAll(context)
        QuickTogglesWidget().updateAll(context)
    }
}

class NowPlayingWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class StepsRingWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class CalendarCountdownWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class ScreenBubbleWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class BatteryBubbleWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class DailyQuoteWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class CompassToolsWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
