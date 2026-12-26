package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.MaterialWidgetsApp
import com.example.connectors.CompassTorchManager
import com.example.connectors.ConnectedGearInfo
import com.example.connectors.DailyQuotesDeck
import com.example.connectors.DeviceTelemetry
import com.example.connectors.MediaAndAlertsListenerService
import com.example.connectors.NowPlayingSnapshot
import com.example.core.model.BindingValue
import com.example.data.local.UserSettings
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.PixelPalettes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

enum class WidgetSyncCategory {
    CLOCK,
    WEATHER,
    DEVICE,
    CALENDAR,
    HEALTH,
    USAGE,
    MEDIA,
    CONTACTS,
    PERSONAL,
    TOOLS,
}

data class WidgetRenderContext(
    val context: Context,
    val settings: UserSettings,
    val bindings: Map<String, BindingValue>,
    val telemetry: DeviceTelemetry?,
    val btGear: ConnectedGearInfo?,
    val nowPlaying: NowPlayingSnapshot,
    val mediaEnabled: Boolean,
    val eventDays: Set<Int>,
    val compassHeadingDeg: Float,
    val contactsPermission: Boolean,
    val screenTimeBinding: BindingValue? = null,
) {
    fun paletteIdFor(widgetKey: String): String = settings.colorForWidget(widgetKey)
    fun isSystemFor(widgetKey: String): Boolean {
        val id = paletteIdFor(widgetKey)
        return id.isBlank() || id == "system"
    }
    fun paletteFor(widgetKey: String): PixelPalette = PixelPalettes.resolve(paletteIdFor(widgetKey), context)
    fun shapeFor(widgetKey: String, fallback: String): String =
        settings.shapeForWidget(widgetKey).ifBlank { fallback }
}

data class WidgetDescriptor(
    val id: String,
    val providerClass: Class<*>,
    val categories: Set<WidgetSyncCategory>,
    val defaultShapeId: String,
    val isWide: Boolean = false,
    val buildInstant: (Context) -> RemoteViews,
    val buildViews: (WidgetRenderContext) -> RemoteViews,
)

/**
 * Single serialized native RemoteViews rendering engine.
 * - Mutex-protected so concurrent system broadcasts never drop or overwrite newer state with stale state.
 * - Reads fresh live telemetry, settings, and bindings on every refresh.
 * - Zero Glance SessionWorker caching staleness.
 */
object WidgetEngine {
    private val mutex = Mutex()

    fun openRouteIntent(context: Context, route: String): Intent =
        Intent(context, MainActivity::class.java).apply {
            putExtra("open_route", route)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    fun openRoutePendingIntent(context: Context, route: String, reqCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            reqCode,
            openRouteIntent(context, route),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    fun actionPendingIntent(
        context: Context,
        action: String,
        reqCode: Int,
        extraKey: String? = null,
        extraValue: String? = null,
        floatExtraKey: String? = null,
        floatExtraValue: Float? = null,
    ): PendingIntent {
        val intent = Intent(context, WidgetActionReceiver::class.java).apply {
            this.action = action
            if (extraKey != null && extraValue != null) {
                putExtra(extraKey, extraValue)
            }
            if (floatExtraKey != null && floatExtraValue != null) {
                putExtra(floatExtraKey, floatExtraValue)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Synchronous immediate push before onUpdate() returns — eliminates "Can't load widget" on launchers.
     */
    fun pushInstant(context: Context, providerClass: Class<*>, appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val descriptor = WidgetRegistry.byClass(providerClass) ?: return
        val mgr = AppWidgetManager.getInstance(context)
        val views = runCatching { descriptor.buildInstant(context) }.getOrNull() ?: return
        runCatching { mgr.updateAppWidget(appWidgetIds, views) }
    }

    fun refreshProviderAsync(
        context: Context,
        providerClass: Class<*>,
        pending: BroadcastReceiver.PendingResult? = null,
    ) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val descriptor = WidgetRegistry.byClass(providerClass) ?: return@launch
                refreshDescriptors(appCtx, listOf(descriptor))
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                pending?.finish()
            }
        }
    }

    suspend fun refreshAll(context: Context) {
        refreshDescriptors(context.applicationContext, WidgetRegistry.all)
    }

    suspend fun refreshCategories(context: Context, categories: Set<WidgetSyncCategory>) {
        if (categories.isEmpty()) return
        val targets = WidgetRegistry.all.filter { desc -> desc.categories.any { it in categories } }
        refreshDescriptors(context.applicationContext, targets)
    }

    suspend fun refreshId(context: Context, widgetId: String) {
        val targets = WidgetRegistry.all.filter { it.id == widgetId }
        if (targets.isNotEmpty()) refreshDescriptors(context.applicationContext, targets)
    }

    suspend fun refreshDescriptors(context: Context, descriptors: List<WidgetDescriptor>) {
        if (descriptors.isEmpty()) return
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val mgr = AppWidgetManager.getInstance(context)

        mutex.withLock {
            // Only compute data needed by pinned widgets to stay fast and battery-light.
            val active = descriptors.mapNotNull { desc ->
                val ids = runCatching { mgr.getAppWidgetIds(ComponentName(context, desc.providerClass)) }
                    .getOrDefault(IntArray(0))
                if (ids.isEmpty()) null else desc to ids
            }
            if (active.isEmpty()) return@withLock

            val neededCategories = active.flatMap { it.first.categories }.toSet()
            val settings = runCatching { app.container.repository.preferences.current() }.getOrNull() ?: return@withLock
            val bindings = runCatching { app.container.repository.getCachedBindingsSnapshot() }.getOrDefault(emptyMap())

            val telemetry = if (WidgetSyncCategory.DEVICE in neededCategories || WidgetSyncCategory.TOOLS in neededCategories) {
                runCatching { app.container.deviceConnector.readTelemetry() }.getOrNull()
            } else null

            val btGear = if (WidgetSyncCategory.DEVICE in neededCategories) {
                runCatching { app.container.bluetoothConnector.readConnectedGear().firstOrNull() }.getOrNull()
            } else null

            val mediaEnabled = if (WidgetSyncCategory.MEDIA in neededCategories) {
                runCatching { MediaAndAlertsListenerService.isEnabled(context) }.getOrDefault(false)
            } else false
            if (mediaEnabled && WidgetSyncCategory.MEDIA in neededCategories) {
                runCatching { MediaAndAlertsListenerService.refreshSnapshot(context) }
            }
            val nowPlaying = MediaAndAlertsListenerService.nowPlaying.value

            val eventDays = if (WidgetSyncCategory.CALENDAR in neededCategories) {
                val today = LocalDate.now()
                runCatching {
                    app.container.calendarConnector.readMonthEventDays(today.year, today.monthValue)
                }.getOrDefault(emptySet())
            } else emptySet()

            val compassHeading = if (WidgetSyncCategory.TOOLS in neededCategories) {
                // Use cached heading when called during a high-frequency battery tick; live read happens in ToolsConnector / unlock.
                settings.compassHeadingDeg
            } else settings.compassHeadingDeg

            val contactsPerm = if (WidgetSyncCategory.CONTACTS in neededCategories) {
                runCatching { app.container.contactsConnector.hasPermission() }.getOrDefault(false)
            } else false

            val screenTimeBinding = if (WidgetSyncCategory.USAGE in neededCategories) {
                runCatching {
                    app.container.usageConnector.readAll().firstOrNull { it.bind == "usage.screen_time" }
                }.getOrNull()
            } else null

            val renderCtx = WidgetRenderContext(
                context = context,
                settings = settings,
                bindings = bindings,
                telemetry = telemetry,
                btGear = btGear,
                nowPlaying = nowPlaying,
                mediaEnabled = mediaEnabled,
                eventDays = eventDays,
                compassHeadingDeg = compassHeading,
                contactsPermission = contactsPerm,
                screenTimeBinding = screenTimeBinding,
            )

            active.forEach { (descriptor, ids) ->
                val views = runCatching { descriptor.buildViews(renderCtx) }.getOrNull() ?: return@forEach
                runCatching { mgr.updateAppWidget(ids, views) }
            }
        }
    }

    /**
     * Convenience helper for connectors/receivers to refresh a fresh compass heading and redraw Compass widgets.
     */
    suspend fun refreshCompassAndRedraw(context: Context) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val deg = runCatching { CompassTorchManager.readOneShotHeading(context) }.getOrNull()
        if (deg != null) {
            runCatching { app.container.preferences.setCompassHeading(deg) }
        }
        refreshCategories(context, setOf(WidgetSyncCategory.TOOLS))
    }

    const val ACTION_WATER_LOG = "com.example.widgets.action.WATER_LOG"
    const val ACTION_FOCUS_LOG = "com.example.widgets.action.FOCUS_LOG"
    const val ACTION_HABIT_LOG = "com.example.widgets.action.HABIT_LOG"
    const val ACTION_TIMER_TOGGLE = "com.example.widgets.action.TIMER_TOGGLE"
    const val ACTION_TIMER_RESET = "com.example.widgets.action.TIMER_RESET"
    const val ACTION_QUOTE_SHUFFLE = "com.example.widgets.action.QUOTE_SHUFFLE"
    const val ACTION_TORCH_TOGGLE = "com.example.widgets.action.TORCH_TOGGLE"
    const val ACTION_REMINDER_TOGGLE = "com.example.widgets.action.REMINDER_TOGGLE"
    const val ACTION_MEDIA_PREV = "com.example.widgets.action.MEDIA_PREV"
    const val ACTION_MEDIA_TOGGLE = "com.example.widgets.action.MEDIA_TOGGLE"
    const val ACTION_MEDIA_NEXT = "com.example.widgets.action.MEDIA_NEXT"
    const val ACTION_MEDIA_REWIND = "com.example.widgets.action.MEDIA_REWIND"
    const val ACTION_MEDIA_FORWARD = "com.example.widgets.action.MEDIA_FORWARD"
    const val ACTION_MEDIA_SEEK_SEG = "com.example.widgets.action.MEDIA_SEEK_SEG"
    const val EXTRA_REMINDER_ID = "extra_reminder_id"
    const val EXTRA_SEEK_FRACTION = "extra_seek_fraction"
}

/**
 * Single manifest-registered receiver handling every interactive pill/button across all native widgets.
 */
class WidgetActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    WidgetEngine.ACTION_WATER_LOG -> {
                        app.container.connectorHub.quickLog("manual.water", 250.0, "Water (widget +250 ml)")
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.PERSONAL, WidgetSyncCategory.HEALTH))
                    }
                    WidgetEngine.ACTION_FOCUS_LOG -> {
                        app.container.connectorHub.quickLog("manual.focus", 25.0, "Focus (widget +25 min)")
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.PERSONAL))
                    }
                    WidgetEngine.ACTION_HABIT_LOG -> {
                        app.container.connectorHub.quickLog("manual.habit", 1.0, "Habit check-in (widget)")
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.PERSONAL))
                    }
                    WidgetEngine.ACTION_TIMER_TOGGLE -> {
                        app.container.preferences.toggleFocusTimer()
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.PERSONAL))
                    }
                    WidgetEngine.ACTION_TIMER_RESET -> {
                        app.container.preferences.resetFocusTimer()
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.CLOCK, WidgetSyncCategory.PERSONAL))
                    }
                    WidgetEngine.ACTION_QUOTE_SHUFFLE -> {
                        app.container.preferences.nextQuote(DailyQuotesDeck.all.size)
                        WidgetEngine.refreshId(context, "daily_quote")
                    }
                    WidgetEngine.ACTION_TORCH_TOGGLE -> {
                        app.container.toolsConnector.act("toggle_torch", emptyMap())
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.TOOLS))
                    }
                    WidgetEngine.ACTION_REMINDER_TOGGLE -> {
                        val remId = intent.getStringExtra(WidgetEngine.EXTRA_REMINDER_ID) ?: return@launch
                        app.container.preferences.toggleReminder(remId)
                        WidgetEngine.refreshId(context, "reminders_list")
                    }
                    WidgetEngine.ACTION_MEDIA_PREV -> {
                        MediaAndAlertsListenerService.sendTransportAction(context, "prev")
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
                    }
                    WidgetEngine.ACTION_MEDIA_TOGGLE -> {
                        MediaAndAlertsListenerService.sendTransportAction(context, "toggle")
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
                    }
                    WidgetEngine.ACTION_MEDIA_NEXT -> {
                        MediaAndAlertsListenerService.sendTransportAction(context, "next")
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
                    }
                    WidgetEngine.ACTION_MEDIA_REWIND -> {
                        MediaAndAlertsListenerService.seekBy(context, -15_000L)
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
                    }
                    WidgetEngine.ACTION_MEDIA_FORWARD -> {
                        MediaAndAlertsListenerService.seekBy(context, 15_000L)
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
                    }
                    WidgetEngine.ACTION_MEDIA_SEEK_SEG -> {
                        val frac = intent.getFloatExtra(WidgetEngine.EXTRA_SEEK_FRACTION, 0.5f)
                        MediaAndAlertsListenerService.seekToFraction(context, frac)
                        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            } finally {
                pending.finish()
            }
        }
    }
}
