package com.example.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.provider.AlarmClock
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.example.MaterialWidgetsApp
import com.example.R
import com.example.connectors.DailyQuotesDeck
import com.example.connectors.WeatherDetailSnapshot
import com.example.core.model.DataAvailability
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.PixelPalettes
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

/**
 * Pure native RemoteViews builders for every non-clock home-screen widget.
 * In "system" mode, NO setColorFilter / setTextColor overrides are invoked so Android 12+
 * re-tints @color/widget_sys_* instantaneously on wallpaper changes.
 */
object WidgetRenderers {

    private fun applyShape(
        views: RemoteViews,
        bgId: Int,
        isSystem: Boolean,
        palette: PixelPalette,
        shapeId: String,
        isWide: Boolean = false,
    ) {
        views.setImageViewResource(bgId, shapeDrawableRes(shapeId, isWide))
        if (!isSystem) {
            views.setInt(bgId, "setColorFilter", palette.surface.toArgb())
        }
    }

    private fun applyAvatarShape(
        views: RemoteViews,
        bgId: Int,
        isSystem: Boolean,
        palette: PixelPalette,
        shapeId: String,
    ) {
        views.setImageViewResource(bgId, shapeDrawableRes(shapeId, isWide = false))
        views.setInt(bgId, "setColorFilter", palette.accent.toArgb())
    }

    private fun applyTextTint(views: RemoteViews, id: Int, isSystem: Boolean, color: Color) {
        if (!isSystem) views.setTextColor(id, color.toArgb())
    }

    private fun buildShapeCanvas(
        context: Context,
        isSystem: Boolean,
        palette: PixelPalette,
        shapeId: String,
        overlay: Bitmap,
        contentDesc: String,
        clickPendingIntent: android.app.PendingIntent,
        actionLabel: String? = null,
        actionPendingIntent: android.app.PendingIntent? = null,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_native_shape_canvas)
        applyShape(views, R.id.shape_bg, isSystem, palette, shapeId, isWide = false)
        views.setImageViewBitmap(R.id.shape_fg, overlay)
        views.setContentDescription(R.id.shape_fg, contentDesc)
        views.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)
        if (actionLabel != null && actionPendingIntent != null) {
            views.setViewVisibility(R.id.shape_action_pill, View.VISIBLE)
            views.setTextViewText(R.id.shape_action_pill, actionLabel)
            applyTextTint(views, R.id.shape_action_pill, isSystem, palette.ink)
            views.setOnClickPendingIntent(R.id.shape_action_pill, actionPendingIntent)
        } else {
            views.setViewVisibility(R.id.shape_action_pill, View.GONE)
        }
        return views
    }

    private fun buildWideCanvas(
        context: Context,
        isSystem: Boolean,
        palette: PixelPalette,
        shapeId: String,
        overlay: Bitmap,
        contentDesc: String,
        clickPendingIntent: android.app.PendingIntent,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_native_wide_canvas)
        applyShape(views, R.id.wide_bg, isSystem, palette, shapeId, isWide = true)
        views.setImageViewBitmap(R.id.wide_fg, overlay)
        views.setContentDescription(R.id.wide_fg, contentDesc)
        views.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)
        return views
    }

    private val LIQUID_WAVE_FRAME_IDS = intArrayOf(
        R.id.wave_frame_0,
        R.id.wave_frame_1,
        R.id.wave_frame_2,
        R.id.wave_frame_3,
        R.id.wave_frame_4,
        R.id.wave_frame_5,
    )

    private fun buildAnimatedLiquidBubble(
        context: Context,
        isSystem: Boolean,
        palette: PixelPalette,
        shapeId: String,
        topLabel: String,
        bigValue: String,
        subLabel: String,
        fillRatio: Float,
        isCharging: Boolean,
        contentDesc: String,
        clickPendingIntent: android.app.PendingIntent,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_native_liquid_bubble)
        applyShape(views, R.id.shape_bg, isSystem, palette, shapeId, isWide = false)

        val frames = WidgetArt.liquidWaveFrames(
            palette = palette,
            fillRatio = fillRatio,
            shapeId = shapeId,
            frameCount = LIQUID_WAVE_FRAME_IDS.size,
            size = 120,
            isCharging = isCharging,
        )
        LIQUID_WAVE_FRAME_IDS.forEachIndexed { idx, viewId ->
            frames.getOrNull(idx)?.let { views.setImageViewBitmap(viewId, it) }
        }

        views.setTextViewText(R.id.bubble_label, topLabel.uppercase().take(14))
        views.setTextViewText(R.id.bubble_value, bigValue.take(10))
        views.setTextViewText(R.id.bubble_sub, if (subLabel.length > 22) subLabel.take(21) + "…" else subLabel)
        applyTextTint(views, R.id.bubble_label, isSystem, palette.inkMuted)
        applyTextTint(views, R.id.bubble_value, isSystem, palette.ink)
        applyTextTint(views, R.id.bubble_sub, isSystem, if (isCharging) palette.sunColor else palette.inkMuted)

        views.setContentDescription(R.id.widget_root, contentDesc)
        views.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)
        return views
    }

    // --- 2x2 Organic Shape Canvas Widgets ---

    fun stepsRing(rc: WidgetRenderContext): RemoteViews {
        val id = "steps_ring"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "circle")
        val steps = rc.bindings["health.steps"]?.numericValue?.toInt() ?: 0
        val goal = rc.settings.stepsGoal.coerceAtLeast(1)
        val sleep = rc.bindings["health.sleep"]?.displayValue ?: "Goal $goal"
        val bmp = ExtraWidgetBitmaps.orbitalRingCard(
            context = rc.context, palette = palette, topLabel = "STEPS",
            bigValue = if (steps > 0) String.format(Locale.US, "%,d", steps) else "0",
            bottomLabel = sleep, progress = steps.toFloat() / goal.toFloat(),
            shapeId = shape, openArc = true, drawCardBg = !isSys,
        )
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Steps Ring",
            WidgetEngine.openRoutePendingIntent(rc.context, "steps", 301),
        )
    }

    fun calendarCountdown(rc: WidgetRenderContext): RemoteViews {
        val id = "calendar_countdown"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "arch")
        val next = rc.bindings["calendar.next_event"]
        val title = next?.displayValue?.takeIf { it.isNotBlank() && it != "Locked" } ?: "Free"
        val sub = next?.secondaryText?.takeIf { it.isNotBlank() } ?: rc.settings.countdownTitle.ifBlank { "No events" }
        val progress = if (next?.availability == DataAvailability.READY && title != "No upcoming events") 0.72f else 0.14f
        val bmp = ExtraWidgetBitmaps.orbitalRingCard(
            context = rc.context, palette = palette, topLabel = "NEXT UP",
            bigValue = title, bottomLabel = sub, progress = progress,
            shapeId = shape, drawCardBg = !isSys,
        )
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Calendar Countdown",
            WidgetEngine.openRoutePendingIntent(rc.context, "calendar", 302),
        )
    }

    fun screenBubble(rc: WidgetRenderContext): RemoteViews {
        val id = "screen_bubble"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "teardrop")
        val screen = rc.screenTimeBinding ?: rc.bindings["usage.screen_time"]
        val mins = screen?.numericValue?.toFloat() ?: 0f
        return buildAnimatedLiquidBubble(
            context = rc.context,
            isSystem = isSys,
            palette = palette,
            shapeId = shape,
            topLabel = "SCREEN TIME",
            bigValue = screen?.displayValue?.takeIf { it != "Locked" } ?: "—",
            subLabel = if (screen?.availability == DataAvailability.READY) "Today · excl. launcher" else "Allow Usage",
            fillRatio = (mins / 240f).coerceIn(0.16f, 0.86f),
            isCharging = false,
            contentDesc = "Screen Time Bubble",
            clickPendingIntent = WidgetEngine.openRoutePendingIntent(rc.context, "usage", 303),
        )
    }

    fun batteryBubble(rc: WidgetRenderContext): RemoteViews {
        val id = "battery_bubble"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "cookie")
        val pct = rc.telemetry?.batteryPct ?: (rc.bindings["device.battery"]?.numericValue?.toInt() ?: 0)
        val charging = rc.telemetry?.isCharging == true
        val sub = when {
            charging -> "Charging ⚡"
            rc.btGear != null -> "${rc.btGear.name.take(10)} ${rc.btGear.batteryPct?.let { "$it%" } ?: ""}"
            else -> "Phone battery"
        }
        return buildAnimatedLiquidBubble(
            context = rc.context,
            isSystem = isSys,
            palette = palette,
            shapeId = shape,
            topLabel = "BATTERY",
            bigValue = "$pct%",
            subLabel = sub,
            fillRatio = pct / 100f,
            isCharging = charging,
            contentDesc = "Battery Bubble",
            clickPendingIntent = WidgetEngine.openRoutePendingIntent(rc.context, "focus_battery", 304),
        )
    }

    fun dailyQuote(rc: WidgetRenderContext): RemoteViews {
        val id = "daily_quote"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "pill")
        val q = DailyQuotesDeck.at(rc.settings.quoteIndex)
        val bmp = ExtraWidgetBitmaps.quoteCard(rc.context, palette, q.text, q.author, shape, drawCardBg = !isSys)
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Daily Quote — tap to shuffle",
            WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_QUOTE_SHUFFLE, 401),
        )
    }

    fun compassTools(rc: WidgetRenderContext): RemoteViews {
        val id = "compass_tools"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "burst")
        val torchOn = rc.settings.torchEnabled
        val bmp = WidgetArt.compassDialOverlay(
            context = rc.context, palette = palette,
            degrees = rc.compassHeadingDeg, torchOn = torchOn,
            shapeId = shape, drawCardBg = !isSys,
        )
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_compass_tools)
        applyShape(views, R.id.shape_bg, isSys, palette, shape, isWide = false)
        views.setImageViewBitmap(R.id.shape_fg, bmp)
        views.setContentDescription(R.id.shape_fg, "Compass & Torch — tap for live compass")
        val pulseFrames = WidgetArt.pulseDotFrames(palette)
        views.setImageViewBitmap(R.id.compass_pulse_0, pulseFrames[0])
        views.setImageViewBitmap(R.id.compass_pulse_1, pulseFrames[1])
        views.setViewVisibility(R.id.shape_action_pill, View.VISIBLE)
        views.setTextViewText(R.id.shape_action_pill, if (torchOn) "Torch On" else "Torch")
        applyTextTint(views, R.id.shape_action_pill, isSys, palette.ink)
        views.setOnClickPendingIntent(
            R.id.shape_action_pill,
            WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_TORCH_TOGGLE, 402),
        )
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "compass", 305))
        return views
    }

    fun dotMatrix(rc: WidgetRenderContext): RemoteViews {
        val id = "dot_matrix"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "cookie")
        val battPct = rc.telemetry?.batteryPct ?: (rc.bindings["device.battery"]?.numericValue?.toInt() ?: 0)
        val habitDone = (rc.bindings["manual.habit"]?.numericValue ?: 0.0).toInt()
        val waterPct = ((rc.bindings["manual.water"]?.numericValue ?: 0.0) / rc.settings.waterGoalMl.coerceAtLeast(1).toDouble() * 14).toInt()
        val dots = (habitDone * 3 + waterPct).coerceIn(2, 21)
        val bmp = OrganicWidgetBitmaps.dotMatrixCard(
            context = rc.context, palette = palette, title = "STREAK",
            bigValue = "$battPct%", batteryPct = battPct, filledDots = dots,
            shapeId = shape, drawCardBg = !isSys,
        )
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Dot-Matrix Streak and Battery",
            WidgetEngine.openRoutePendingIntent(rc.context, "focus_battery", 306),
        )
    }

    fun uvDial(rc: WidgetRenderContext): RemoteViews {
        val id = "uv_dial"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "scallop")
        val snap = WeatherDetailSnapshot.fromJsonString(rc.settings.weatherDetailJson)
        val bmp = PresetWidgetBitmaps.uvDial(rc.context, palette, snap?.uvIndex ?: 0.0, shape, drawCardBg = !isSys)
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "UV Index",
            WidgetEngine.openRoutePendingIntent(rc.context, "weather", 307),
        )
    }

    fun batteryBlocks(rc: WidgetRenderContext): RemoteViews {
        val id = "battery_blocks"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "cutout")
        val pct = rc.telemetry?.batteryPct ?: 0
        val bmp = PresetWidgetBitmaps.batteryBlocks(rc.context, palette, pct, rc.telemetry?.isCharging == true, shape, drawCardBg = !isSys)
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Battery Blocks",
            WidgetEngine.openRoutePendingIntent(rc.context, "focus_battery", 308),
        )
    }

    fun calendarTearOff(rc: WidgetRenderContext): RemoteViews {
        val id = "calendar_tearoff"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "dome")
        val bmp = PresetWidgetBitmaps.tearOffDay(rc.context, palette, LocalDate.now(), shape, drawCardBg = !isSys)
        return buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Today's Date",
            WidgetEngine.openRoutePendingIntent(rc.context, "calendar", 309),
        )
    }

    fun photoFrame(rc: WidgetRenderContext): RemoteViews {
        val id = "photo_frame"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "gem")
        val uri = rc.settings.photoFrameUri
        val bmp = PresetWidgetBitmaps.photoFrame(rc.context, palette, uri, shape, drawPlaceholderBg = !isSys)
        val views = buildShapeCanvas(
            rc.context, isSys, palette, shape, bmp, "Photo Frame",
            WidgetEngine.openRoutePendingIntent(rc.context, "widgets", 310),
        )
        if (!uri.isNullOrBlank()) views.setViewVisibility(R.id.shape_bg, View.GONE)
        return views
    }

    // --- Wide Canvas Widgets ---

    fun sunArc(rc: WidgetRenderContext): RemoteViews {
        val id = "sun_arc"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "stadium")
        val snap = WeatherDetailSnapshot.fromJsonString(rc.settings.weatherDetailJson)
        val bmp = PresetWidgetBitmaps.sunArc(rc.context, palette, snap?.sunrise ?: "06:30", snap?.sunset ?: "18:30", snap?.isDay ?: true, drawCardBg = !isSys)
        return buildWideCanvas(
            rc.context, isSys, palette, shape, bmp, "Sunrise and Sunset",
            WidgetEngine.openRoutePendingIntent(rc.context, "weather", 311),
        )
    }

    fun deviceRings(rc: WidgetRenderContext): RemoteViews {
        val id = "device_rings"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val tel = rc.telemetry
        val bmp = PresetWidgetBitmaps.deviceRingsPanel(
            context = rc.context, palette = palette,
            phonePct = tel?.batteryPct ?: 0,
            budsPct = rc.btGear?.batteryPct,
            budsLabel = rc.btGear?.name ?: "Buds",
            storagePct = tel?.storageUsedPct ?: 0,
            storageLabel = "${String.format(Locale.US, "%.0f", tel?.storageFreeGb ?: 0.0)}G",
            ramPct = tel?.ramUsedPct ?: 0,
            ramLabel = "${String.format(Locale.US, "%.1f", tel?.ramUsedGb ?: 0.0)}G",
            drawCardBg = !isSys,
        )
        return buildWideCanvas(
            rc.context, isSys, palette, shape, bmp, "Device Stats Rings",
            WidgetEngine.openRoutePendingIntent(rc.context, "focus_battery", 312),
        )
    }

    // --- Native Interactive Hub & Contacts (TRUE Organic Shapes!) ---

    fun cloverCapture(rc: WidgetRenderContext): RemoteViews {
        val id = "clover_capture"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "clover")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_clover_hub)
        applyShape(views, R.id.clover_bg, isSys, palette, shape, isWide = false)
        views.setOnClickPendingIntent(R.id.clover_water_btn, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_WATER_LOG, 410))
        views.setOnClickPendingIntent(R.id.clover_focus_btn, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_FOCUS_LOG, 411))
        views.setOnClickPendingIntent(R.id.clover_habit_btn, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_HABIT_LOG, 412))
        views.setOnClickPendingIntent(R.id.clover_plus_btn, WidgetEngine.openRoutePendingIntent(rc.context, "home", 313))
        views.setOnClickPendingIntent(R.id.clover_open_btn, WidgetEngine.openRoutePendingIntent(rc.context, "home", 314))
        return views
    }

    fun singleContact(rc: WidgetRenderContext): RemoteViews {
        val id = "single_contact"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "circle")
        val safe = OrganicShapePaths.safeAreaFor(shape)
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_single_contact)
        // Outer card AND inner avatar both follow the user's chosen organic shape!
        applyShape(views, R.id.contact_bg, isSys, palette, shape, isWide = false)
        applyAvatarShape(views, R.id.contact_avatar_bg, isSys, palette, shape)
        val padPx = ((if (safe.isCompactContent) 22 else 12) * rc.context.resources.displayMetrics.density).toInt()
        views.setViewPadding(R.id.contact_content, padPx, padPx, padPx, padPx)

        val name = rc.settings.pinnedContactName
        val phone = rc.settings.pinnedContactPhone
        val initials = rc.settings.pinnedContactInitials.ifBlank { "?" }
        val hasPerson = name.isNotBlank() && phone.isNotBlank()

        views.setTextViewText(R.id.contact_initials, initials)
        views.setTextViewText(R.id.contact_name, if (hasPerson) name.substringBefore(' ') else "Pick Person")
        applyTextTint(views, R.id.contact_name, isSys, palette.ink)
        applyTextTint(views, R.id.contact_initials, isSys, palette.surface)

        val app = rc.context.applicationContext as? MaterialWidgetsApp
        if (hasPerson && app != null) {
            val dialPI = android.app.PendingIntent.getActivity(
                rc.context, 420, app.container.contactsConnector.dialIntent(phone),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            val smsPI = android.app.PendingIntent.getActivity(
                rc.context, 421, app.container.contactsConnector.smsIntent(phone),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setViewVisibility(R.id.contact_hint, View.GONE)
            views.setViewVisibility(R.id.contact_actions_row, View.VISIBLE)
            views.setOnClickPendingIntent(R.id.contact_avatar_slot, dialPI)
            views.setOnClickPendingIntent(R.id.contact_call_btn, dialPI)
            views.setOnClickPendingIntent(R.id.contact_sms_btn, smsPI)
            views.setOnClickPendingIntent(R.id.widget_root, dialPI)
        } else {
            val pickPI = WidgetEngine.openRoutePendingIntent(rc.context, "widgets", 315)
            views.setViewVisibility(R.id.contact_hint, View.VISIBLE)
            views.setViewVisibility(R.id.contact_actions_row, View.GONE)
            views.setOnClickPendingIntent(R.id.widget_root, pickPI)
            views.setOnClickPendingIntent(R.id.contact_avatar_slot, pickPI)
        }
        return views
    }

    fun peopleContacts(rc: WidgetRenderContext): RemoteViews {
        val id = "people_contacts"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "rounded")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_people_strip)
        applyShape(views, R.id.people_bg, isSys, palette, shape, isWide = true)
        applyTextTint(views, R.id.people_header, isSys, palette.accent)
        applyTextTint(views, R.id.people_status, isSys, palette.inkMuted)
        views.setTextViewText(R.id.people_status, if (rc.contactsPermission) "Tap to call or text" else "Grant Contacts")

        val app = rc.context.applicationContext as? MaterialWidgetsApp
        val contacts = runCatching { app?.container?.contactsConnector?.readFavoriteContacts(3).orEmpty() }.getOrDefault(emptyList())
        if (contacts.isEmpty()) {
            views.setViewVisibility(R.id.people_row, View.GONE)
            views.setViewVisibility(R.id.people_empty, View.VISIBLE)
            views.setTextViewText(
                R.id.people_empty,
                if (rc.contactsPermission) "No starred contacts found yet" else "Open app → Settings to allow Contacts",
            )
            views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "settings", 316))
        } else {
            views.setViewVisibility(R.id.people_empty, View.GONE)
            views.setViewVisibility(R.id.people_row, View.VISIBLE)
            val slots = listOf(
                Triple(R.id.person_1, R.id.p1_avatar_bg, Triple(R.id.p1_initials, R.id.p1_name, R.id.p1_sms)),
                Triple(R.id.person_2, R.id.p2_avatar_bg, Triple(R.id.p2_initials, R.id.p2_name, R.id.p2_sms)),
                Triple(R.id.person_3, R.id.p3_avatar_bg, Triple(R.id.p3_initials, R.id.p3_name, R.id.p3_sms)),
            )
            slots.forEachIndexed { idx, (containerId, avatarBgId, textIds) ->
                val person = contacts.getOrNull(idx)
                if (person == null || app == null) {
                    views.setViewVisibility(containerId, View.INVISIBLE)
                } else {
                    views.setViewVisibility(containerId, View.VISIBLE)
                    applyAvatarShape(views, avatarBgId, isSys, palette, shape)
                    views.setTextViewText(textIds.first, person.initials)
                    views.setTextViewText(textIds.second, person.name.substringBefore(' '))
                    applyTextTint(views, textIds.second, isSys, palette.ink)
                    val dialPI = android.app.PendingIntent.getActivity(
                        rc.context, 430 + idx, app.container.contactsConnector.dialIntent(person.phone),
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                    )
                    val smsPI = android.app.PendingIntent.getActivity(
                        rc.context, 440 + idx, app.container.contactsConnector.smsIntent(person.phone),
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                    )
                    views.setOnClickPendingIntent(containerId, dialPI)
                    views.setOnClickPendingIntent(textIds.third, smsPI)
                }
            }
        }
        return views
    }

    // --- Native Card & Strip Widgets ---

    fun wideWeather(rc: WidgetRenderContext): RemoteViews {
        val id = "wide_weather"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val snap = WeatherDetailSnapshot.fromJsonString(rc.settings.weatherDetailJson)
        val city = if (rc.settings.hasRawCoordsCityName) "Updating…" else rc.settings.weatherCityName.substringBefore(',')
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_wide_weather)
        applyShape(views, R.id.ww_bg, isSys, palette, shape, isWide = true)
        views.setImageViewResource(R.id.ww_icon, weatherIconDrawableRes(rc.settings.weatherConditionCode, rc.settings.weatherIsDay))
        views.setTextViewText(R.id.ww_city, city.ifBlank { "Local" })
        views.setTextViewText(R.id.ww_cond, snap?.conditionLabel ?: rc.settings.weatherConditionLabel.ifBlank { "—" })
        views.setTextViewText(R.id.ww_temp, "${snap?.tempC ?: "—"}°")
        views.setTextViewText(R.id.ww_hl_val, "↑${snap?.highC ?: "—"} ↓${snap?.lowC ?: "—"}")
        views.setTextViewText(R.id.ww_feels_val, "Feels ${snap?.feelsLikeC ?: "—"}°")
        views.setTextViewText(R.id.ww_wind_val, "${snap?.windKmh ?: "—"} km/h")
        views.setTextViewText(R.id.ww_hum_val, "${snap?.humidityPct ?: "—"}%")
        applyTextTint(views, R.id.ww_city, isSys, palette.accent)
        applyTextTint(views, R.id.ww_temp, isSys, palette.ink)
        applyTextTint(views, R.id.ww_cond, isSys, palette.inkMuted)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "weather", 317))
        return views
    }

    fun batteryPill(rc: WidgetRenderContext): RemoteViews {
        val id = "battery_pill"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "stadium")
        val pct = rc.telemetry?.batteryPct ?: 0
        val charging = rc.telemetry?.isCharging == true
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_battery_pill)
        applyShape(views, R.id.bp_bg, isSys, palette, shape, isWide = true)
        views.setTextViewText(R.id.bp_pct, "$pct%")
        views.setImageViewBitmap(R.id.bp_bar, WidgetArt.segmentedBatteryBar(palette, pct, charging))
        views.setTextViewText(R.id.bp_status, if (charging) "CHG" else "${String.format(Locale.US, "%.0f", rc.telemetry?.tempC ?: 0.0)}°C")
        applyTextTint(views, R.id.bp_pct, isSys, palette.ink)
        applyTextTint(views, R.id.bp_status, isSys, palette.accent)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "focus_battery", 318))
        return views
    }

    fun calendarThreeDay(rc: WidgetRenderContext): RemoteViews {
        val id = "calendar_three_day"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "stadium")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_three_day)
        applyShape(views, R.id.td_bg, isSys, palette, shape, isWide = true)
        val app = rc.context.applicationContext as? MaterialWidgetsApp
        val today = LocalDate.now()
        val slots = listOf(
            Triple(R.id.td_dow_0, R.id.td_num_0, R.id.td_dot_0),
            Triple(R.id.td_dow_1, R.id.td_num_1, R.id.td_dot_1),
            Triple(R.id.td_dow_2, R.id.td_num_2, R.id.td_dot_2),
        )
        slots.forEachIndexed { idx, (dowId, numId, dotId) ->
            val d = today.plusDays(idx.toLong())
            val count = runCatching { app?.container?.calendarConnector?.readEventsForDay(d)?.size ?: 0 }.getOrDefault(0)
            views.setTextViewText(dowId, d.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).uppercase())
            views.setTextViewText(numId, d.dayOfMonth.toString())
            views.setViewVisibility(dotId, if (count > 0) View.VISIBLE else View.INVISIBLE)
        }
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "calendar", 319))
        return views
    }

    fun remindersList(rc: WidgetRenderContext): RemoteViews {
        val id = "reminders_list"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_reminders)
        applyShape(views, R.id.rem_bg, isSys, palette, shape, isWide = false)
        applyTextTint(views, R.id.rem_title, isSys, palette.accent)
        val items = rc.settings.reminders.take(3)
        val rowIds = listOf(R.id.rem_item_0, R.id.rem_item_1, R.id.rem_item_2)
        if (items.isEmpty()) {
            views.setViewVisibility(R.id.rem_empty, View.VISIBLE)
            rowIds.forEach { views.setViewVisibility(it, View.GONE) }
            views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "home", 320))
        } else {
            views.setViewVisibility(R.id.rem_empty, View.GONE)
            rowIds.forEachIndexed { idx, rowId ->
                val item = items.getOrNull(idx)
                if (item == null) {
                    views.setViewVisibility(rowId, View.GONE)
                } else {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(rowId, "${if (item.done) "✓" else "○"}  ${item.text}")
                    applyTextTint(views, rowId, isSys, if (item.done) palette.inkMuted else palette.ink)
                    views.setOnClickPendingIntent(
                        rowId,
                        WidgetEngine.actionPendingIntent(
                            rc.context, WidgetEngine.ACTION_REMINDER_TOGGLE, 460 + idx,
                            WidgetEngine.EXTRA_REMINDER_ID, item.id,
                        ),
                    )
                }
            }
        }
        return views
    }

    fun dailyNote(rc: WidgetRenderContext): RemoteViews {
        val id = "daily_note"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_daily_note)
        applyShape(views, R.id.dn_bg, isSys, palette, shape, isWide = false)
        views.setTextViewText(R.id.dn_text, rc.settings.dailyNoteText.ifBlank { "Tap to jot" })
        applyTextTint(views, R.id.dn_label, isSys, palette.accent)
        applyTextTint(views, R.id.dn_text, isSys, palette.ink)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "home", 321))
        return views
    }

    fun quickToggles(rc: WidgetRenderContext): RemoteViews {
        val id = "quick_toggles"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "stadium")
        val torchOn = rc.settings.torchEnabled
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_quick_toggles)
        applyShape(views, R.id.qt_bg, isSys, palette, shape, isWide = true)
        views.setInt(R.id.qt_torch, "setBackgroundResource", if (torchOn) R.drawable.bg_widget_pill_secondary else R.drawable.bg_widget_pill_alt)
        views.setOnClickPendingIntent(R.id.qt_torch, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_TORCH_TOGGLE, 470))

        val dndPI = android.app.PendingIntent.getActivity(
            rc.context, 471, Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val soundPI = android.app.PendingIntent.getActivity(
            rc.context, 472, Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val alarmPI = android.app.PendingIntent.getActivity(
            rc.context, 473, Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.qt_dnd, dndPI)
        views.setOnClickPendingIntent(R.id.qt_sound, soundPI)
        views.setOnClickPendingIntent(R.id.qt_alarm, alarmPI)
        return views
    }

    fun nowPlaying(rc: WidgetRenderContext): RemoteViews {
        val id = "now_playing"
        val palette = rc.paletteFor(id)
        val snap = rc.nowPlaying
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_now_playing)
        // Full-bleed edge-to-edge rounded album art (or tonal vinyl gradient) with dark scrim
        views.setImageViewBitmap(R.id.np_bg, WidgetArt.fullBleedMediaBackdrop(palette, snap.albumArt))
        views.setTextViewText(R.id.np_title, if (rc.mediaEnabled) snap.title else "Enable Media Access")
        views.setTextViewText(R.id.np_artist, if (rc.mediaEnabled) snap.artist else "Tap to connect players")
        views.setTextViewText(
            R.id.np_duration,
            if (snap.durationMs > 0L) "${snap.positionLabel()} / ${snap.durationLabel()}" else "",
        )
        views.setTextViewText(R.id.np_source, if (snap.hasSession) snap.sourceLabel() else "This phone")
        views.setImageViewResource(
            R.id.np_toggle,
            if (snap.isPlaying) R.drawable.ic_media_pause else R.drawable.ic_media_play,
        )
        val waveIds = intArrayOf(
            R.id.np_wave_0, R.id.np_wave_1, R.id.np_wave_2,
            R.id.np_wave_3, R.id.np_wave_4, R.id.np_wave_5,
        )
        val waveFrames = WidgetArt.wavyMediaBarFrames(
            progress = if (snap.hasSession) snap.estimatedProgressRatio() else 0.08f,
            isPlaying = snap.isPlaying,
            frameCount = waveIds.size,
        )
        waveIds.forEachIndexed { idx, viewId ->
            waveFrames.getOrNull(idx)?.let { views.setImageViewBitmap(viewId, it) }
        }
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "media_hub", 322))
        views.setOnClickPendingIntent(R.id.np_prev, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_MEDIA_PREV, 480))
        views.setOnClickPendingIntent(R.id.np_toggle, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_MEDIA_TOGGLE, 481))
        views.setOnClickPendingIntent(R.id.np_next, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_MEDIA_NEXT, 482))
        views.setOnClickPendingIntent(R.id.np_rewind, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_MEDIA_REWIND, 487))
        views.setOnClickPendingIntent(R.id.np_forward, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_MEDIA_FORWARD, 488))

        // Direct tap-to-jump seek segments across the wavy progress bar
        val segments = listOf(
            Triple(R.id.np_seek_25, 0.25f, 483),
            Triple(R.id.np_seek_50, 0.50f, 484),
            Triple(R.id.np_seek_75, 0.75f, 485),
            Triple(R.id.np_seek_95, 0.95f, 486),
        )
        for ((viewId, frac, req) in segments) {
            views.setOnClickPendingIntent(
                viewId,
                WidgetEngine.actionPendingIntent(
                    rc.context,
                    WidgetEngine.ACTION_MEDIA_SEEK_SEG,
                    req,
                    floatExtraKey = WidgetEngine.EXTRA_SEEK_FRACTION,
                    floatExtraValue = frac,
                ),
            )
        }
        return views
    }

    fun morningDashboard(rc: WidgetRenderContext): RemoteViews {
        val id = "morning"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_morning)
        applyShape(views, R.id.morn_bg, isSys, palette, shape, isWide = true)
        val date = rc.bindings["device.time"]?.secondaryText ?: "Today"
        val battPct = rc.telemetry?.batteryPct ?: (rc.bindings["device.battery"]?.numericValue?.toInt() ?: 0)
        val charging = rc.telemetry?.isCharging == true
        val temp = rc.bindings["weather.temperature"]?.displayValue ?: "—"
        val steps = rc.bindings["health.steps"]?.numericValue?.toInt() ?: 0
        val events = rc.bindings["calendar.today"]?.listItems.orEmpty()
        views.setTextViewText(R.id.morn_sub, "$date · $battPct%${if (charging) " ⚡" else ""}")
        views.setImageViewResource(R.id.morn_wx_icon, weatherIconDrawableRes(rc.settings.weatherConditionCode, rc.settings.weatherIsDay))
        views.setTextViewText(R.id.morn_temp, temp)
        views.setImageViewBitmap(R.id.morn_batt_bar, WidgetArt.segmentedBatteryBar(palette, battPct, charging, width = 320, height = 18))
        views.setTextViewText(R.id.morn_steps, if (steps > 0) String.format(Locale.US, "%,d steps", steps) else "0 steps")
        views.setTextViewText(R.id.morn_event_0, events.firstOrNull() ?: "Clear schedule")
        views.setViewVisibility(R.id.morn_event_1, View.GONE)
        applyTextTint(views, R.id.morn_clock, isSys, palette.ink)
        applyTextTint(views, R.id.morn_temp, isSys, palette.ink)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "home", 323))
        return views
    }

    fun compactStat(rc: WidgetRenderContext): RemoteViews {
        val id = "compact"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_compact)
        applyShape(views, R.id.cmp_bg, isSys, palette, shape, isWide = false)
        val pct = rc.telemetry?.batteryPct ?: (rc.bindings["device.battery"]?.numericValue?.toInt() ?: 0)
        val charging = rc.telemetry?.isCharging == true
        val battSub = if (charging) "⚡ Charging" else "${rc.telemetry?.tempC?.toInt() ?: 0}°C"
        val wx = rc.bindings["weather.temperature"]?.displayValue ?: "—"
        views.setImageViewBitmap(R.id.cmp_gauge, WidgetArt.batteryGaugeRing(rc.context, palette, pct, charging))
        views.setImageViewResource(R.id.cmp_wx_icon, weatherIconDrawableRes(rc.settings.weatherConditionCode, rc.settings.weatherIsDay))
        views.setTextViewText(R.id.cmp_sub, battSub)
        views.setTextViewText(R.id.cmp_footer, wx)
        applyTextTint(views, R.id.cmp_footer, isSys, palette.ink)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "focus_battery", 324))
        return views
    }

    fun quickLog(rc: WidgetRenderContext): RemoteViews {
        val id = "quick_log"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_quick_log)
        applyShape(views, R.id.ql_bg, isSys, palette, shape, isWide = false)
        val ml = (rc.bindings["manual.water"]?.numericValue ?: 0.0).toInt()
        val goal = rc.settings.waterGoalMl.coerceAtLeast(1)
        val ratio = ml.toFloat() / goal.toFloat()
        val dropIds = intArrayOf(
            R.id.ql_drop_0, R.id.ql_drop_1, R.id.ql_drop_2,
            R.id.ql_drop_3, R.id.ql_drop_4, R.id.ql_drop_5,
        )
        val dropFrames = WidgetArt.hydrationDropFrames(rc.context, palette, ratio, ml, frameCount = dropIds.size)
        dropIds.forEachIndexed { idx, viewId ->
            dropFrames.getOrNull(idx)?.let { views.setImageViewBitmap(viewId, it) }
        }
        views.setTextViewText(R.id.ql_sub, "${String.format(Locale.US, "%.1f", goal / 1000f)}L goal")
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "home", 325))
        views.setOnClickPendingIntent(R.id.ql_add_btn, WidgetEngine.actionPendingIntent(rc.context, WidgetEngine.ACTION_WATER_LOG, 490))
        return views
    }

    fun agenda(rc: WidgetRenderContext): RemoteViews {
        val id = "agenda"
        val isSys = rc.isSystemFor(id)
        val palette = rc.paletteFor(id)
        val shape = rc.shapeFor(id, "squircle")
        val views = RemoteViews(rc.context.packageName, R.layout.widget_native_agenda)
        applyShape(views, R.id.ag_bg, isSys, palette, shape, isWide = true)
        val events = rc.bindings["calendar.today"]?.listItems.orEmpty().take(3)
        views.setTextViewText(R.id.ag_status, events.size.toString())
        val rows = listOf(
            R.id.ag_row_0 to R.id.ag_ev_0,
            R.id.ag_row_1 to R.id.ag_ev_1,
            R.id.ag_row_2 to R.id.ag_ev_2,
        )
        if (events.isEmpty()) {
            views.setViewVisibility(rows[0].first, View.VISIBLE)
            views.setTextViewText(rows[0].second, "Clear")
            views.setViewVisibility(rows[1].first, View.GONE)
            views.setViewVisibility(rows[2].first, View.GONE)
        } else {
            rows.forEachIndexed { idx, (rowId, textId) ->
                val text = events.getOrNull(idx)
                if (text != null) {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(textId, text)
                } else {
                    views.setViewVisibility(rowId, View.GONE)
                }
            }
        }
        applyTextTint(views, R.id.ag_label, isSys, palette.accent)
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(rc.context, "calendar", 326))
        return views
    }

    // Minimal safe instant placeholder used before async DB/telemetry completes inside onUpdate().
    fun instantPlaceholder(context: Context, layoutRes: Int, bgViewId: Int? = null, shapeId: String = "squircle", isWide: Boolean = false): RemoteViews {
        val views = RemoteViews(context.packageName, layoutRes)
        if (bgViewId != null) {
            views.setImageViewResource(bgViewId, shapeDrawableRes(shapeId, isWide))
        }
        views.setOnClickPendingIntent(R.id.widget_root, WidgetEngine.openRoutePendingIntent(context, "home", 199))
        return views
    }
}
