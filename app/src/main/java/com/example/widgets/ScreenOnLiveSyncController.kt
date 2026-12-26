package com.example.widgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.example.MaterialWidgetsApp
import com.example.connectors.MediaAndAlertsListenerService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Play-policy-safe Screen-ON Live Sync loop (~4s cadence).
 * - Runs ONLY while the screen is awake/interactive (starts on SCREEN_ON / USER_PRESENT).
 * - Immediately cancels on SCREEN_OFF for zero overnight/idle battery drain.
 * - No permanent foreground notification, no REQUEST_IGNORE_BATTERY_OPTIMIZATIONS.
 * - Only queries sensors/connectors for categories that actually have pinned home-screen widgets.
 */
object ScreenOnLiveSyncController {
    const val DEFAULT_TICK_MS: Long = 4_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tickJob: Job? = null
    private var stepListener: SensorEventListener? = null
    private var lastStepCounterValue: Float = -1f
    private var lastStepRefreshMs: Long = 0L

    @Volatile
    var isRunning: Boolean = false
        private set

    fun startIfInteractive(context: Context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (pm?.isInteractive == true) {
            start(context)
        }
    }

    @Synchronized
    fun start(context: Context, tickMs: Long = DEFAULT_TICK_MS) {
        val appCtx = context.applicationContext
        if (tickJob?.isActive == true) return
        isRunning = true
        registerHardwareStepListenerIfAllowed(appCtx)

        tickJob = scope.launch {
            var tickCount = 0
            while (isActive) {
                try {
                    val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    if (pm != null && !pm.isInteractive) {
                        stop(appCtx)
                        return@launch
                    }
                    tickOnce(appCtx, tickCount)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                }
                tickCount++
                delay(tickMs.coerceAtLeast(1_000L))
            }
        }
    }

    @Synchronized
    fun stop(context: Context? = null) {
        tickJob?.cancel()
        tickJob = null
        isRunning = false
        if (context != null) {
            unregisterHardwareStepListener(context.applicationContext)
        }
    }

    private fun pinnedCategories(context: Context): Set<WidgetSyncCategory> {
        val mgr = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return emptySet()
        val cats = mutableSetOf<WidgetSyncCategory>()
        for (desc in WidgetRegistry.all) {
            val ids = runCatching { mgr.getAppWidgetIds(ComponentName(context, desc.providerClass)) }
                .getOrDefault(IntArray(0))
            if (ids.isNotEmpty()) cats.addAll(desc.categories)
        }
        return cats
    }

    private suspend fun tickOnce(context: Context, tickCount: Int) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val cats = pinnedCategories(context)
        if (cats.isEmpty()) return

        val toRedraw = mutableSetOf<WidgetSyncCategory>()

        // Fast progress-bar advancement while media is actively playing
        if (WidgetSyncCategory.MEDIA in cats && MediaAndAlertsListenerService.nowPlaying.value.isPlaying) {
            toRedraw.add(WidgetSyncCategory.MEDIA)
        }

        // Device battery/charging/temp stays fresh every tick
        if (WidgetSyncCategory.DEVICE in cats) {
            toRedraw.add(WidgetSyncCategory.DEVICE)
        }

        // Live screen-time update every ~8s while watching the home screen
        if (WidgetSyncCategory.USAGE in cats && tickCount % 2 == 0) {
            runCatching { app.container.connectorHub.refreshConnector("usage") }
            toRedraw.add(WidgetSyncCategory.USAGE)
        }

        // Steps refresh every ~8s while walking & viewing widgets
        if (WidgetSyncCategory.HEALTH in cats && tickCount % 2 == 0) {
            runCatching { app.container.connectorHub.refreshConnector("health") }
            toRedraw.add(WidgetSyncCategory.HEALTH)
        }

        // Gentle one-shot compass refresh every ~8s when Compass widget is pinned
        if (WidgetSyncCategory.TOOLS in cats && tickCount % 2 == 1) {
            runCatching { WidgetEngine.refreshCompassAndRedraw(context) }
        }

        if (toRedraw.isNotEmpty()) {
            WidgetEngine.refreshCategories(context, toRedraw)
        }
    }

    private fun registerHardwareStepListenerIfAllowed(context: Context) {
        if (stepListener != null) return
        val allowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
                PackageManager.PERMISSION_GRANTED
        } else true
        if (!allowed) return

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val v = event?.values?.firstOrNull() ?: return
                val now = System.currentTimeMillis()
                if (lastStepCounterValue < 0f) {
                    lastStepCounterValue = v
                    return
                }
                if (v > lastStepCounterValue && now - lastStepRefreshMs >= 2_500L) {
                    lastStepCounterValue = v
                    lastStepRefreshMs = now
                    val app = context.applicationContext as? MaterialWidgetsApp ?: return
                    scope.launch {
                        runCatching {
                            app.container.connectorHub.refreshConnector("health")
                            WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.HEALTH))
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val ok = runCatching { sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL) }.getOrDefault(false)
        if (ok) stepListener = listener
    }

    private fun unregisterHardwareStepListener(context: Context) {
        val listener = stepListener ?: return
        stepListener = null
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return
        runCatching { sm.unregisterListener(listener) }
    }
}
