package com.example.widgets

import android.Manifest
import android.app.WallpaperManager
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.MaterialWidgetsApp
import com.example.connectors.DeviceStatsConnector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private suspend fun handlePowerTransition(
    context: Context,
    app: MaterialWidgetsApp,
    connected: Boolean,
) {
    // Set immediate hint because Android's sticky ACTION_BATTERY_CHANGED lags 50-500ms after unplugging
    DeviceStatsConnector.setChargingHint(connected)
    app.container.connectorHub.refreshConnector("device")
    GlanceRefreshHelper.updateDeviceWidgets(context)
    // Confirm against fresh OS sticky state after the lag window settles
    delay(650L)
    DeviceStatsConnector.clearChargingHint()
    app.container.connectorHub.refreshConnector("device")
    GlanceRefreshHelper.updateDeviceWidgets(context)
}

/**
 * Manifest-registered receiver for Android 8+ EXEMPT system broadcasts.
 * Wakes the app immediately even after Android kills the background process:
 * power connect/disconnect, boot, app update, time/timezone/date/locale changes.
 */
class SystemWidgetWakeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    when (action) {
                        Intent.ACTION_POWER_CONNECTED -> handlePowerTransition(context, app, connected = true)
                        Intent.ACTION_POWER_DISCONNECTED -> handlePowerTransition(context, app, connected = false)
                        Intent.ACTION_BOOT_COMPLETED,
                        Intent.ACTION_MY_PACKAGE_REPLACED,
                        -> {
                            app.container.scheduler.schedulePeriodicSync()
                            app.container.connectorHub.refreshAll(logEvent = false)
                            GlanceRefreshHelper.updateAllWidgets(context)
                        }
                        Intent.ACTION_TIME_CHANGED,
                        Intent.ACTION_TIMEZONE_CHANGED,
                        Intent.ACTION_DATE_CHANGED,
                        Intent.ACTION_LOCALE_CHANGED,
                        -> {
                            app.container.connectorHub.refreshConnector("calendar")
                            app.container.connectorHub.refreshConnector("usage")
                            GlanceRefreshHelper.updateAllWidgets(context)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/**
 * Dynamic runtime event hub (active whenever process is alive):
 * battery level/temp ticks, screen unlock (USER_PRESENT), Bluetooth ACL,
 * theme/config changes, wallpaper color shifts, and Calendar ContentObserver.
 */
class LiveWidgetSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                runCatching {
                    when (action) {
                        Intent.ACTION_POWER_CONNECTED -> handlePowerTransition(context, app, connected = true)
                        Intent.ACTION_POWER_DISCONNECTED -> handlePowerTransition(context, app, connected = false)
                        Intent.ACTION_BATTERY_CHANGED -> {
                            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                            val tempC = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10
                            val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
                            val rawCharging = plugged != 0 && (
                                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                                    status == BatteryManager.BATTERY_STATUS_FULL
                                )
                            // Clear hint once the OS broadcast explicitly agrees with the transition
                            if (DeviceStatsConnector.activeChargingHint() == rawCharging) {
                                DeviceStatsConnector.clearChargingHint()
                            }
                            val effectiveTel = app.container.deviceConnector.readTelemetry(batteryIntentOverride = intent)
                            val nowMs = System.currentTimeMillis()
                            val changed = effectiveTel.batteryPct != lastBatteryPct ||
                                effectiveTel.isCharging != lastBatteryCharging ||
                                tempC != lastBatteryTempC
                            if (changed || pct < 0 || nowMs - lastBatteryPushMs >= 60_000L) {
                                lastBatteryPct = effectiveTel.batteryPct
                                lastBatteryCharging = effectiveTel.isCharging
                                lastBatteryTempC = tempC
                                lastBatteryPushMs = nowMs
                                app.container.connectorHub.refreshConnector("device")
                                GlanceRefreshHelper.updateDeviceWidgets(context)
                            }
                        }
                        BluetoothDevice.ACTION_ACL_CONNECTED,
                        BluetoothDevice.ACTION_ACL_DISCONNECTED,
                        -> {
                            app.container.connectorHub.refreshConnector("bluetooth")
                            GlanceRefreshHelper.updateDeviceWidgets(context)
                        }
                        Intent.ACTION_USER_PRESENT,
                        Intent.ACTION_SCREEN_ON,
                        -> {
                            // Start ~4s live sync ticker while user is awake & viewing widgets
                            ScreenOnLiveSyncController.start(context)
                            app.container.connectorHub.refreshConnector("device")
                            app.container.connectorHub.refreshConnector("usage")
                            app.container.connectorHub.refreshConnector("calendar")
                            app.container.connectorHub.refreshConnector("health")
                            WidgetEngine.refreshCompassAndRedraw(context)
                            WidgetEngine.refreshAll(context)
                        }
                        Intent.ACTION_SCREEN_OFF -> {
                            // Stop ticker immediately for zero overnight/idle battery drain
                            ScreenOnLiveSyncController.stop(context)
                        }
                        Intent.ACTION_DATE_CHANGED,
                        Intent.ACTION_TIMEZONE_CHANGED,
                        Intent.ACTION_TIME_CHANGED,
                        Intent.ACTION_CONFIGURATION_CHANGED,
                        -> {
                            app.container.connectorHub.refreshConnector("calendar")
                            app.container.connectorHub.refreshConnector("usage")
                            GlanceRefreshHelper.updateAllWidgets(context)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private var registered = false
        private var calendarObserverRegistered = false

        @Volatile
        private var lastBatteryPct: Int = -1

        @Volatile
        private var lastBatteryCharging: Boolean? = null

        @Volatile
        private var lastBatteryTempC: Int = Int.MIN_VALUE

        @Volatile
        private var lastBatteryPushMs: Long = 0L

        fun registerRuntime(context: Context) {
            if (registered) return
            registered = true
            val appContext = context.applicationContext
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_USER_PRESENT)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_CONFIGURATION_CHANGED)
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            }
            val receiver = LiveWidgetSystemReceiver()
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    appContext.registerReceiver(receiver, filter)
                }
            }

            // Instant wallpaper color change listener for foreground canvas-rendered widgets (API 27+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                runCatching {
                    val wm = WallpaperManager.getInstance(appContext)
                    wm.addOnColorsChangedListener(
                        { _, _ ->
                            CoroutineScope(Dispatchers.IO).launch {
                                runCatching { GlanceRefreshHelper.updateAllWidgets(appContext) }
                            }
                        },
                        Handler(Looper.getMainLooper()),
                    )
                }
            }

            registerCalendarObserverIfPermitted(appContext)
        }

        fun registerCalendarObserverIfPermitted(context: Context) {
            if (calendarObserverRegistered) return
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
            calendarObserverRegistered = true
            val appContext = context.applicationContext
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    val app = appContext as? MaterialWidgetsApp ?: return
                    CoroutineScope(Dispatchers.IO).launch {
                        runCatching {
                            app.container.connectorHub.refreshConnector("calendar")
                            WidgetEngine.refreshCategories(appContext, setOf(WidgetSyncCategory.CALENDAR))
                        }
                    }
                }
            }
            runCatching {
                appContext.contentResolver.registerContentObserver(
                    CalendarContract.Events.CONTENT_URI,
                    true,
                    observer,
                )
            }
        }
    }
}
