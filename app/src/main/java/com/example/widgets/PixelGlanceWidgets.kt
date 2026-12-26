package com.example.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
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
import com.example.ui.shapes.PixelPalettes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class WidgetPinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val label = intent.getStringExtra("widget_label") ?: "Widget"
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    app.container.repository.logActivity(
                        category = "WIDGET",
                        title = "Pinned to Home Screen",
                        detail = "$label placed via system pin dialog",
                    )
                    GlanceRefreshHelper.updateAllWidgets(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}

// 1. Scalloped / Custom-Shape Analog Clock (2x2)
class ScallopedClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val palette = PixelPalettes.resolve(settings?.colorForWidget("scallop_clock"), context)
        val shapeId = settings?.shapeForWidget("scallop_clock") ?: "scallop"
        val bmp = OrganicWidgetBitmaps.scallopedAnalogClock(context, palette, shapeId)

        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Analog Clock",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            }
        }
    }
}

// 2. Stacked Pill / Custom-Shape Digital Clock (2x2)
class StackedClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val palette = PixelPalettes.resolve(settings?.colorForWidget("stacked_clock"), context)
        val shapeId = settings?.shapeForWidget("stacked_clock") ?: "pill"
        val bmp = OrganicWidgetBitmaps.stackedPillClock(context, palette, shapeId)

        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Digital Clock",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            }
        }
    }
}

// 3. Organic Weather Widget with Live Refresh Action & Real City Name (2x2)
class PebbleWeatherWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val palette = PixelPalettes.resolve(settings?.colorForWidget("pebble_weather"), context)
        val shapeId = settings?.shapeForWidget("pebble_weather") ?: "pebble"
        val tempText = bindings["weather.temperature"]?.displayValue?.replace("C", "") ?: "—"
        val rawCity = settings?.weatherCityName ?: "Local Area"
        val safeCity = if (rawCity.startsWith("Current (")) "Updating…" else rawCity.substringBefore(',')
        val bmp = OrganicWidgetBitmaps.pebbleWeather(
            context = context,
            palette = palette,
            tempText = tempText,
            cityText = safeCity,
            conditionLabel = settings?.weatherConditionLabel.orEmpty(),
            weatherCode = settings?.weatherConditionCode ?: 0,
            isDay = settings?.weatherIsDay ?: true,
            shapeId = shapeId,
        )
        val openWeatherIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("open_route", "weather")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(glanceStartActivity(openWeatherIntent)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Weather for $safeCity",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            }
        }
    }
}

class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.connectorHub.refreshConnector("weather")
        GlanceRefreshHelper.updateAllWidgets(context)
    }
}

// 4. Clover / Custom-Shape Quick-Capture Hub (3x2)
class CloverCaptureWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val paletteId = settings?.colorForWidget("clover_capture")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("clover_capture") ?: "clover"
        val customBgBmp = if (!colors.isSystem) OrganicWidgetBitmaps.cloverBackground(palette, shapeId) else null

        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = if (colors.isSystem) ImageProvider(shapeDrawableRes(shapeId)) else ImageProvider(customBgBmp!!),
                    contentDescription = "Quick Capture Hub",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalAlignment = Alignment.CenterHorizontally) {
                        ActionPillToken("Water", colors.accent, colors.surface, actionRunCallback<CloverWaterAction>())
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        ActionPillToken("Focus", colors.accentSecondary, colors.ink, actionRunCallback<CloverFocusAction>())
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(40.dp)
                            .cornerRadius(14.dp)
                            .background(colors.accent)
                            .clickable(actionStartActivity<MainActivity>()),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+",
                            style = TextStyle(color = colors.surface, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Row(horizontalAlignment = Alignment.CenterHorizontally) {
                        ActionPillToken("Habit", colors.accentSecondary, colors.ink, actionRunCallback<CloverHabitAction>())
                        Spacer(modifier = GlanceModifier.width(10.dp))
                        ActionPillToken("Open", colors.surfaceAlt, colors.ink, actionStartActivity<MainActivity>())
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPillToken(
    label: String,
    bg: ColorProvider,
    fg: ColorProvider,
    action: androidx.glance.action.Action,
) {
    Box(
        modifier = GlanceModifier
            .cornerRadius(14.dp)
            .background(bg)
            .clickable(action)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = TextStyle(color = fg, fontSize = 11.sp, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun ActionPill(
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    action: androidx.glance.action.Action,
) {
    ActionPillToken(label, ColorProvider(bg), ColorProvider(fg), action)
}

class CloverWaterAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.connectorHub.quickLog("manual.water", 250.0, "Water (widget +250 ml)")
        GlanceRefreshHelper.updateAllWidgets(context)
    }
}

class CloverFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.connectorHub.quickLog("manual.focus", 25.0, "Focus (widget +25 min)")
        GlanceRefreshHelper.updateAllWidgets(context)
    }
}

class CloverHabitAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.connectorHub.quickLog("manual.habit", 1.0, "Habit check-in (widget)")
        GlanceRefreshHelper.updateAllWidgets(context)
    }
}

// 5. Focus Timer Dial (3x2)
class FocusTimerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val palette = PixelPalettes.resolve(settings?.colorForWidget("focus_timer"), context)
        val shapeId = settings?.shapeForWidget("focus_timer") ?: "circle"
        val isRunning = settings?.timerRunning ?: false
        val totalMs = (settings?.timerAccumulatedMs ?: 0L) +
            if (isRunning && (settings?.timerStartedAtMs ?: 0L) > 0L) {
                (System.currentTimeMillis() - (settings?.timerStartedAtMs ?: 0L)).coerceAtLeast(0L)
            } else 0L
        val mins = (totalMs / 60_000L).toInt()
        val secs = ((totalMs / 1000L) % 60L).toInt()
        val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)
        val bmp = OrganicWidgetBitmaps.focusDial(context, palette, formatted, isRunning, shapeId)

        provideContent {
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Focus Timer",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
                Column(
                    modifier = GlanceModifier.fillMaxSize().padding(vertical = 8.dp, horizontal = 22.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalAlignment = Alignment.CenterHorizontally) {
                        ActionPill(
                            label = if (isRunning) "Pause" else "Start",
                            bg = palette.accent,
                            fg = palette.surface,
                            action = actionRunCallback<ToggleFocusTimerAction>(),
                        )
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        ActionPill(
                            label = "Reset",
                            bg = palette.surfaceAlt,
                            fg = palette.ink,
                            action = actionRunCallback<ResetFocusTimerAction>(),
                        )
                    }
                }
            }
        }
    }
}

class ToggleFocusTimerAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.preferences.toggleFocusTimer()
        FocusTimerWidget().updateAll(context)
    }
}

class ResetFocusTimerAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.preferences.resetFocusTimer()
        FocusTimerWidget().updateAll(context)
    }
}

// 6. Dual World Clock with Custom Tile Shapes (4x2)
class WorldClockWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val palette = PixelPalettes.resolve(settings?.colorForWidget("world_clock"), context)
        val shapeId = settings?.shapeForWidget("world_clock") ?: "squircle"
        val rawLocal = settings?.weatherCityName ?: "Local"
        val localCity = if (rawLocal.startsWith("Current (")) "Local" else rawLocal.substringBefore(',')
        val worldCity = settings?.worldCityName ?: "London"
        val worldZone = runCatching { ZoneId.of(settings?.worldZoneId ?: "Europe/London") }
            .getOrDefault(ZoneId.of("Europe/London"))
        val fmtTime = DateTimeFormatter.ofPattern("HH:mm")
        val fmtDay = DateTimeFormatter.ofPattern("EEE")
        val nowLocal = ZonedDateTime.now()
        val nowWorld = ZonedDateTime.now(worldZone)

        val localBmp = OrganicWidgetBitmaps.worldClockTile(
            context, palette, localCity, nowLocal.format(fmtTime), nowLocal.format(fmtDay), alternate = false, shapeId = shapeId,
        )
        val worldBmp = OrganicWidgetBitmaps.worldClockTile(
            context, palette, worldCity, nowWorld.format(fmtTime), nowWorld.format(fmtDay), alternate = true, shapeId = shapeId,
        )

        provideContent {
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(localBmp),
                    contentDescription = "$localCity clock",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.defaultWeight().fillMaxSize(),
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Image(
                    provider = ImageProvider(worldBmp),
                    contentDescription = "$worldCity clock",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.defaultWeight().fillMaxSize(),
                )
            }
        }
    }
}

// 7. Dot-Matrix Streak & Battery with Custom Shape (2x2)
class DotMatrixWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val paletteId = settings?.colorForWidget("dot_matrix")
        val colors = WidgetColorTokens.resolve(paletteId, context)
        val palette = PixelPalettes.resolve(paletteId, context)
        val shapeId = settings?.shapeForWidget("dot_matrix") ?: "cookie"
        val liveBatt = app?.container?.deviceConnector?.readTelemetry()?.batteryPct
        val battPct = liveBatt ?: bindings["device.battery"]?.numericValue?.toInt() ?: 0
        val habitDone = (bindings["manual.habit"]?.numericValue ?: 0.0).toInt()
        val waterPct = ((bindings["manual.water"]?.numericValue ?: 0.0) / (settings?.waterGoalMl ?: 2000).toDouble() * 14).toInt()
        val dots = (habitDone * 3 + waterPct).coerceIn(2, 21)
        val bmp = OrganicWidgetBitmaps.dotMatrixCard(
            context = context,
            palette = palette,
            title = "STREAK",
            bigValue = "$battPct%",
            batteryPct = battPct,
            filledDots = dots,
            shapeId = shapeId,
            drawCardBg = !colors.isSystem,
        )

        provideContent {
            Box(
                modifier = GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                if (colors.isSystem) {
                    Image(
                        provider = ImageProvider(shapeDrawableRes(shapeId)),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier.fillMaxSize(),
                    )
                }
                Image(
                    provider = ImageProvider(bmp),
                    contentDescription = "Dot-Matrix Streak and Battery",
                    contentScale = ContentScale.Fit,
                    modifier = GlanceModifier.fillMaxSize(),
                )
            }
        }
    }
}

// 8. People & Quick Message Bubble Row (4x2)
class PeopleContactsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("people_contacts"), context)
        val shapeId = settings?.shapeForWidget("people_contacts") ?: "rounded"
        val cornerDp = when (shapeId) {
            "pill" -> 42.dp
            "circle", "scallop", "cookie", "clover", "burst" -> 34.dp
            "squircle", "arch" -> 28.dp
            else -> 22.dp
        }
        val contacts = app?.container?.contactsConnector?.readFavoriteContacts(3).orEmpty()
        val hasPerm = app?.container?.contactsConnector?.hasPermission() ?: false

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(cornerDp)
                    .background(colors.surface)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(
                        text = "PEOPLE & MESSAGES",
                        style = TextStyle(color = colors.accent, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = if (hasPerm) "Tap to call or text" else "Grant Contacts",
                        style = TextStyle(color = colors.inkMuted, fontSize = 10.sp),
                    )
                }
                Spacer(modifier = GlanceModifier.height(10.dp))
                if (contacts.isEmpty()) {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .cornerRadius(16.dp)
                            .background(colors.surfaceAlt)
                            .clickable(actionStartActivity<MainActivity>())
                            .padding(12.dp),
                    ) {
                        Text(
                            text = if (hasPerm) "No starred contacts found yet" else "Open app → Settings to allow Contacts",
                            style = TextStyle(color = colors.ink, fontSize = 12.sp),
                        )
                    }
                } else {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        contacts.forEach { person ->
                            val smsIntent = app!!.container.contactsConnector.smsIntent(person.phone)
                            val dialIntent = app.container.contactsConnector.dialIntent(person.phone)
                            Column(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .padding(horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .size(44.dp)
                                        .cornerRadius(22.dp)
                                        .background(colors.accent)
                                        .clickable(glanceStartActivity(dialIntent)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = person.initials,
                                        style = TextStyle(color = colors.surface, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                                    )
                                }
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                Text(
                                    text = person.name.substringBefore(' '),
                                    maxLines = 1,
                                    style = TextStyle(color = colors.ink, fontSize = 11.sp),
                                )
                                Spacer(modifier = GlanceModifier.height(2.dp))
                                Box(
                                    modifier = GlanceModifier
                                        .cornerRadius(10.dp)
                                        .background(colors.surfaceAlt)
                                        .clickable(glanceStartActivity(smsIntent))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "SMS",
                                        style = TextStyle(color = colors.ink, fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class ScallopedClockWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}
class StackedClockWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateAll(context, goAsync())
    }
}
class PebbleWeatherWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        NativeWidgetUpdater.pushInstant(context, javaClass, appWidgetIds)
        NativeWidgetUpdater.updateWeather(context, goAsync())
    }
}
class CloverCaptureWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class FocusTimerWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class WorldClockWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class DotMatrixWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
class PeopleContactsWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
