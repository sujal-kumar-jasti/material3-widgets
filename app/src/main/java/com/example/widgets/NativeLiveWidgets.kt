package com.example.widgets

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
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.MaterialWidgetsApp
import com.example.R
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.PixelPalettes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private fun openRoutePendingIntent(context: Context, route: String, reqCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        putExtra("open_route", route)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    return PendingIntent.getActivity(
        context,
        reqCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

@DrawableRes
internal fun shapeDrawableRes(shapeId: String, isWide: Boolean = false): Int {
    if (isWide) {
        return when (shapeId.lowercase(Locale.ROOT)) {
            "pill", "stadium" -> R.drawable.shape_bg_wide_stadium
            "capsule" -> R.drawable.shape_bg_wide_capsule
            "rounded" -> R.drawable.shape_bg_wide_rounded
            else -> R.drawable.shape_bg_wide_squircle
        }
    }
    return when (shapeId.lowercase(Locale.ROOT)) {
        "scallop" -> R.drawable.shape_bg_scallop
        "cloud" -> R.drawable.shape_bg_cloud
        "pebble" -> R.drawable.shape_bg_pebble
        "clover" -> R.drawable.shape_bg_clover
        "cookie" -> R.drawable.shape_bg_cookie
        "burst" -> R.drawable.shape_bg_burst
        "arch" -> R.drawable.shape_bg_arch
        "dome" -> R.drawable.shape_bg_dome
        "squircle" -> R.drawable.shape_bg_squircle
        "pill" -> R.drawable.shape_bg_pill
        "stadium" -> R.drawable.shape_bg_stadium
        "capsule" -> R.drawable.shape_bg_capsule
        "circle" -> R.drawable.shape_bg_circle
        "gem" -> R.drawable.shape_bg_gem
        "slanted" -> R.drawable.shape_bg_slanted
        "teardrop" -> R.drawable.shape_bg_teardrop
        "triangle" -> R.drawable.shape_bg_triangle
        "hexagon" -> R.drawable.shape_bg_hexagon
        "cutout" -> R.drawable.shape_bg_cutout
        else -> R.drawable.shape_bg_rounded
    }
}

@DrawableRes
internal fun weatherIconDrawableRes(weatherCode: Int, isDay: Boolean): Int = when (weatherCode) {
    0, 1 -> if (isDay) R.drawable.ic_wx_sun else R.drawable.ic_wx_moon
    2 -> if (isDay) R.drawable.ic_wx_partly_day else R.drawable.ic_wx_partly_night
    3, 45, 48 -> R.drawable.ic_wx_cloudy
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> R.drawable.ic_wx_rain
    71, 73, 75, 77, 85, 86 -> R.drawable.ic_wx_snow
    95, 96, 99 -> R.drawable.ic_wx_storm
    else -> if (isDay) R.drawable.ic_wx_partly_day else R.drawable.ic_wx_partly_night
}

private fun isSystemPalette(paletteId: String?): Boolean =
    paletteId.isNullOrBlank() || paletteId == "system"

private fun applyShapeBg(
    views: RemoteViews,
    bgViewId: Int,
    paletteId: String,
    palette: PixelPalette,
    shapeId: String,
    isWide: Boolean = false,
) {
    views.setImageViewResource(bgViewId, shapeDrawableRes(shapeId, isWide))
    // In "system" mode, shape drawables already bind @color/widget_sys_surface directly in XML
    // (0 ms wallpaper re-tinting and zero cross-process reflection risk).
    if (!isSystemPalette(paletteId)) {
        views.setInt(bgViewId, "setColorFilter", palette.surface.toArgb())
    }
}

private fun applyTextColor(
    views: RemoteViews,
    viewId: Int,
    paletteId: String,
    @Suppress("UNUSED_PARAMETER") @ColorRes sysColorRes: Int,
    customColor: Color,
) {
    // In "system" mode, layout XML already declares @color/widget_sys_* so launchers re-tint natively.
    if (!isSystemPalette(paletteId)) {
        views.setTextColor(viewId, customColor.toArgb())
    }
}

private fun createPillHandBitmap(colorArgb: Int, topY: Float, bottomY: Float, halfWidth: Float): Bitmap {
    val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb }
    c.drawRoundRect(
        RectF(100f - halfWidth, topY, 100f + halfWidth, bottomY),
        halfWidth,
        halfWidth,
        paint,
    )
    return bmp
}

private fun createDotSecondBitmap(colorArgb: Int): Bitmap {
    val bmp = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorArgb }
    c.drawCircle(100f, 12f, 8.5f, paint)
    return bmp
}

/**
 * Draws the orbiting seconds dot at 0° (top) and a compact curved date badge (e.g. "SAT 26")
 * exactly 180° opposite (bottom) on the same AnalogClock second-hand bitmap.
 * The badge and text curve concentrically along the outer rim via drawTextOnPath so the date
 * always stays smoothly parallel to the circular boundary as it orbits clockwise.
 */
internal fun createSecondHandWithDateBitmap(
    context: Context,
    palette: PixelPalette,
    dateText: String,
    size: Int = 360,
): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    val tf = runCatching { ResourcesCompat.getFont(context, R.font.outfit) }.getOrNull() ?: Typeface.DEFAULT_BOLD

    val orbitR = size / 2f - 24f

    // 0° (top) — seconds dot
    c.drawCircle(
        cx,
        cy - orbitR,
        14f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentSecondary.toArgb() },
    )

    // 180° opposite (bottom) — curved date badge hugging the circular boundary
    val text = dateText.uppercase(Locale.getDefault()).take(7)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.ink.toArgb()
        textSize = 21f
        letterSpacing = 0.08f
        typeface = tf
        textAlign = Paint.Align.CENTER
    }
    val textW = textPaint.measureText(text)
    val sweepDeg = (Math.toDegrees((textW / orbitR).toDouble()).toFloat() + 8f).coerceIn(24f, 68f)
    val startAngle = 90f + sweepDeg / 2f

    val pillArcRect = RectF(cx - orbitR, cy - orbitR, cx + orbitR, cy + orbitR)
    val pillArcPath = android.graphics.Path().apply {
        addArc(pillArcRect, startAngle, -sweepDeg)
    }

    // Soft curved pill backing parallel to boundary
    c.drawPath(
        pillArcPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.surfaceAlt.toArgb()
            alpha = 225
            style = Paint.Style.STROKE
            strokeWidth = 34f
            strokeCap = Paint.Cap.ROUND
        },
    )
    // Subtle concentric rim stroke
    c.drawPath(
        pillArcPath,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            alpha = 135
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            strokeCap = Paint.Cap.ROUND
        },
    )

    // Slightly larger baseline radius so letters sit vertically centered inside the curved pill
    // and read upright left-to-right at 6 o'clock (counter-clockwise sweep from bottom-left to bottom-right).
    val textR = orbitR + 7.5f
    val textArcPath = android.graphics.Path().apply {
        addArc(RectF(cx - textR, cy - textR, cx + textR, cy + textR), startAngle, -sweepDeg)
    }
    c.drawTextOnPath(text, textArcPath, 0f, 0f, textPaint)
    return bmp
}

private fun currentShortDateLabel(): String {
    val today = LocalDate.now()
    val dow = today.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).take(3).uppercase(Locale.getDefault())
    return "$dow ${today.dayOfMonth}"
}

private fun tintAnalogClock(
    context: Context,
    views: RemoteViews,
    clockId: Int,
    paletteId: String,
    palette: PixelPalette,
    withOrbitingDate: Boolean = false,
) {
    // Never invoke reflected *HandTintList setters across launcher IPC — Pixel Launcher can reject them
    // and display "Can't load widget". In "system" mode, XML hour/minute drawables bind live Material You colors.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            if (!isSystemPalette(paletteId)) {
                val hourIcon = Icon.createWithBitmap(createPillHandBitmap(palette.ink.toArgb(), 46f, 110f, 10f))
                val minIcon = Icon.createWithBitmap(createPillHandBitmap(palette.accent.toArgb(), 29.5f, 108.5f, 8.5f))
                views.setIcon(clockId, "setHourHand", hourIcon)
                views.setIcon(clockId, "setMinuteHand", minIcon)
            }
            val secBmp = if (withOrbitingDate) {
                createSecondHandWithDateBitmap(context, palette, currentShortDateLabel())
            } else {
                createDotSecondBitmap(palette.accentSecondary.toArgb())
            }
            views.setIcon(clockId, "setSecondHand", Icon.createWithBitmap(secBmp))
        }
    }
}

private fun monthGridBitmap(
    context: Context,
    palette: PixelPalette,
    eventDays: Set<Int>,
): Bitmap {
    val w = 360
    val h = 300
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val tf = runCatching { ResourcesCompat.getFont(context, R.font.outfit) }.getOrNull() ?: Typeface.DEFAULT_BOLD

    val today = LocalDate.now()
    val ym = YearMonth.of(today.year, today.month)
    val monthTitle = "${today.month.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).uppercase()} ${today.year}"

    c.drawText(
        monthTitle,
        14f,
        32f,
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            textSize = 24f
            typeface = tf
        },
    )

    val dayHeaders = listOf("S", "M", "T", "W", "T", "F", "S")
    val cellW = (w - 20f) / 7f
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.inkMuted.toArgb()
        textSize = 18f
        typeface = tf
        textAlign = Paint.Align.CENTER
    }
    dayHeaders.forEachIndexed { idx, d ->
        c.drawText(d, 10f + idx * cellW + cellW / 2f, 62f, headerPaint)
    }

    val firstDayOfWeek = ym.atDay(1).dayOfWeek.value % 7
    val daysInMonth = ym.lengthOfMonth()
    val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.ink.toArgb()
        textSize = 20f
        typeface = tf
        textAlign = Paint.Align.CENTER
    }
    val todayBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentSecondary.toArgb() }

    for (day in 1..daysInMonth) {
        val slot = firstDayOfWeek + day - 1
        val col = slot % 7
        val row = slot / 7
        val cx = 10f + col * cellW + cellW / 2f
        val cy = 96f + row * 38f

        if (day == today.dayOfMonth) {
            c.drawCircle(cx, cy - 6f, 16f, todayBg)
            dayPaint.color = palette.surface.toArgb()
        } else {
            dayPaint.color = palette.ink.toArgb()
        }
        c.drawText(day.toString(), cx, cy + 1f, dayPaint)
        if (eventDays.contains(day) && day != today.dayOfMonth) {
            c.drawCircle(cx, cy + 10f, 3.2f, dotPaint)
        }
    }
    return bmp
}

object NativeWidgetUpdater {
    fun updateWeather(context: Context, pending: android.content.BroadcastReceiver.PendingResult? = null) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetEngine.refreshCategories(appCtx, setOf(WidgetSyncCategory.WEATHER))
            } finally {
                pending?.finish()
            }
        }
    }

    /**
     * Synchronous immediate push using pure native XML Material You tokens so launchers
     * receive a valid RemoteViews BEFORE onUpdate() returns (eliminates "Can't load widget").
     */
    fun pushInstant(context: Context, cls: Class<*>, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, cls, appWidgetIds)
    }

    fun updateAll(context: Context, pending: android.content.BroadcastReceiver.PendingResult? = null) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                WidgetEngine.refreshAll(appCtx)
            } finally {
                pending?.finish()
            }
        }
    }

    private fun updateProvider(
        context: Context,
        mgr: AppWidgetManager,
        cls: Class<*>,
        builder: () -> RemoteViews,
    ) {
        val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
        if (ids.isEmpty()) return
        val views = runCatching { builder() }.getOrNull() ?: return
        mgr.updateAppWidget(ids, views)
    }

    fun buildAnalogViews(context: Context, paletteId: String, shapeId: String): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_analog_clock)
        applyShapeBg(views, R.id.clock_bg, paletteId, palette, shapeId, isWide = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setViewVisibility(R.id.clock_date, android.view.View.GONE)
        } else {
            views.setViewVisibility(R.id.clock_date, android.view.View.VISIBLE)
            applyTextColor(views, R.id.clock_date, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted)
        }
        tintAnalogClock(context, views, R.id.native_analog_clock, paletteId, palette, withOrbitingDate = true)
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "home", 101))
        return views
    }

    fun buildStackedViews(context: Context, paletteId: String, shapeId: String): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_stacked_clock)
        applyShapeBg(views, R.id.clock_bg, paletteId, palette, shapeId, isWide = false)
        applyTextColor(views, R.id.clock_date, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted)
        applyTextColor(views, R.id.clock_hour, paletteId, R.color.widget_sys_accent, palette.accent)
        applyTextColor(views, R.id.clock_minute, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.clock_seconds, paletteId, R.color.widget_sys_accent_secondary, palette.accentSecondary)
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "home", 102))
        return views
    }

    fun buildSplitViews(context: Context, paletteId: String, shapeId: String): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_split_clock)
        applyShapeBg(views, R.id.clock_bg, paletteId, palette, shapeId, isWide = true)
        applyTextColor(views, R.id.clock_hour, paletteId, R.color.widget_sys_accent, palette.accent)
        applyTextColor(views, R.id.clock_sep, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted)
        applyTextColor(views, R.id.clock_minute, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.clock_seconds, paletteId, R.color.widget_sys_accent_secondary, palette.accentSecondary)
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "home", 103))
        return views
    }

    fun buildDayPillViews(context: Context, paletteId: String, shapeId: String): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_day_clock_pill)
        applyShapeBg(views, R.id.clock_bg, paletteId, palette, shapeId, isWide = true)
        applyTextColor(views, R.id.clock_day, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.clock_month, paletteId, R.color.widget_sys_accent, palette.accent)
        applyTextColor(views, R.id.clock_hour_badge, paletteId, R.color.widget_sys_accent, palette.accent)
        applyTextColor(views, R.id.clock_minute_badge, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.clock_seconds, paletteId, R.color.widget_sys_accent_secondary, palette.accentSecondary)
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "calendar", 104))
        return views
    }

    fun buildWorldViews(context: Context, paletteId: String, shapeId: String): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_world_clock)
        applyShapeBg(views, R.id.world_bg, paletteId, palette, shapeId, isWide = true)
        val labels = listOf(R.id.tz1_label, R.id.tz2_label, R.id.tz3_label, R.id.tz4_label)
        val times = listOf(R.id.tz1_time, R.id.tz2_time, R.id.tz3_time, R.id.tz4_time)
        val days = listOf(R.id.tz1_day, R.id.tz2_day, R.id.tz3_day, R.id.tz4_day)
        labels.forEach { applyTextColor(views, it, paletteId, R.color.widget_sys_accent, palette.accent) }
        times.forEach { applyTextColor(views, it, paletteId, R.color.widget_sys_ink, palette.ink) }
        days.forEach { applyTextColor(views, it, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted) }
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "home", 105))
        return views
    }

    fun buildPebbleWeatherViews(
        context: Context,
        paletteId: String,
        shapeId: String,
        tempText: String,
        cityText: String,
        conditionLabel: String,
        weatherCode: Int,
        isDay: Boolean,
    ): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_pebble_weather)
        applyShapeBg(views, R.id.weather_bg, paletteId, palette, shapeId, isWide = false)
        views.setImageViewResource(R.id.weather_icon, weatherIconDrawableRes(weatherCode, isDay))
        views.setTextViewText(R.id.weather_temp, tempText)
        views.setTextViewText(R.id.weather_city, cityText.ifBlank { "Local" })
        views.setTextViewText(R.id.weather_cond, conditionLabel)
        applyTextColor(views, R.id.weather_temp, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.weather_city, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.weather_cond, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted)
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "weather", 108))
        return views
    }

    fun buildPomodoroViews(
        context: Context,
        paletteId: String,
        shapeId: String,
        isRunning: Boolean,
        startedAtMs: Long,
        accumulatedMs: Long,
        sessionCount: Int,
    ): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_pomodoro)
        applyShapeBg(views, R.id.pomo_bg, paletteId, palette, shapeId, isWide = false)
        applyTextColor(views, R.id.pomo_label, paletteId, R.color.widget_sys_accent, palette.accent)
        applyTextColor(views, R.id.pomo_chronometer, paletteId, R.color.widget_sys_ink, palette.ink)
        applyTextColor(views, R.id.pomo_session, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted)
        views.setTextViewText(R.id.pomo_session, "SESSION $sessionCount")
        views.setTextViewText(R.id.pomo_toggle_btn, if (isRunning) "Pause" else "Start")
        applyTextColor(views, R.id.pomo_toggle_btn, paletteId, R.color.widget_sys_accent, palette.accent)
        applyTextColor(views, R.id.pomo_reset_btn, paletteId, R.color.widget_sys_ink_muted, palette.inkMuted)

        val now = System.currentTimeMillis()
        val elapsedTotal = accumulatedMs + if (isRunning && startedAtMs > 0L) (now - startedAtMs).coerceAtLeast(0L) else 0L
        val base = SystemClock.elapsedRealtime() - elapsedTotal
        views.setChronometer(R.id.pomo_chronometer, base, null, isRunning)

        val toggleIntent = Intent(context, NativePomodoroProvider::class.java).apply { action = ACTION_POMO_TOGGLE }
        val resetIntent = Intent(context, NativePomodoroProvider::class.java).apply { action = ACTION_POMO_RESET }
        views.setOnClickPendingIntent(
            R.id.pomo_toggle_btn,
            PendingIntent.getBroadcast(context, 201, toggleIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
        )
        views.setOnClickPendingIntent(
            R.id.pomo_reset_btn,
            PendingIntent.getBroadcast(context, 202, resetIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
        )
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "focus_battery", 106))
        return views
    }

    fun buildCalendarComboViews(
        context: Context,
        paletteId: String,
        shapeId: String,
        eventDays: Set<Int>,
    ): RemoteViews {
        val palette = PixelPalettes.resolve(paletteId, context)
        val views = RemoteViews(context.packageName, R.layout.widget_native_calendar_clock_combo)
        applyShapeBg(views, R.id.combo_bg, paletteId, palette, shapeId, isWide = true)
        tintAnalogClock(context, views, R.id.combo_analog_clock, paletteId, palette, withOrbitingDate = false)
        views.setImageViewBitmap(R.id.combo_month_img, monthGridBitmap(context, palette, eventDays))
        views.setOnClickPendingIntent(R.id.widget_root, openRoutePendingIntent(context, "calendar", 107))
        return views
    }

    const val ACTION_POMO_TOGGLE = "com.example.widgets.ACTION_POMO_TOGGLE"
    const val ACTION_POMO_RESET = "com.example.widgets.ACTION_POMO_RESET"
}

class NativeAnalogClockProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}

class NativeStackedClockProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}

class NativeSplitClockProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}

class NativeDayClockPillProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}

class NativeWorldClockProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}

class NativePomodoroProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        when (intent.action) {
            NativeWidgetUpdater.ACTION_POMO_TOGGLE -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.container.preferences.toggleFocusTimer()
                        NativeWidgetUpdater.updateAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
            NativeWidgetUpdater.ACTION_POMO_RESET -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.container.preferences.resetFocusTimer()
                        NativeWidgetUpdater.updateAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}

class NativeCalendarClockComboProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}
