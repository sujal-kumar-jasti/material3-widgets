package com.example

import android.app.Application
import android.content.res.Configuration
import com.example.widgets.GlanceRefreshHelper
import com.example.widgets.LiveWidgetSystemReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MaterialWidgetsApp : Application(), androidx.work.Configuration.Provider {
    lateinit var container: AppContainer
        private set

    override val workManagerConfiguration: androidx.work.Configuration
        get() = androidx.work.Configuration.Builder().build()

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.ensureChannels()
        runCatching { container.scheduler.schedulePeriodicSync() }
        LiveWidgetSystemReceiver.registerRuntime(this)
        com.example.widgets.ScreenOnLiveSyncController.startIfInteractive(this)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val reset = container.preferences.runOneTimeSystemColorReset()
                if (reset) {
                    GlanceRefreshHelper.updateAllWidgets(this@MaterialWidgetsApp)
                }
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { GlanceRefreshHelper.updateAllWidgets(this@MaterialWidgetsApp) }
        }
    }
}
