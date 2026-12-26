package com.example.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.MaterialWidgetsApp
import com.example.core.model.BindingValue
import com.example.ui.shapes.PixelPalettes
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GlanceRefreshHelper {
    suspend fun updateMediaWidgets(context: Context) {
        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.MEDIA))
    }

    suspend fun updateDeviceWidgets(context: Context) {
        WidgetEngine.refreshCategories(context, setOf(WidgetSyncCategory.DEVICE))
    }

    suspend fun updateAllWidgets(context: Context) {
        WidgetEngine.refreshAll(context)
    }
}

private fun parseTint(hex: String, alpha: Float): Color {
    return runCatching {
        val base = android.graphics.Color.parseColor(hex)
        val a = (alpha.coerceIn(0.4f, 1.0f) * 255).toInt()
        Color(
            red = android.graphics.Color.red(base),
            green = android.graphics.Color.green(base),
            blue = android.graphics.Color.blue(base),
            alpha = a,
        )
    }.getOrDefault(Color(0xE0174A52))
}

private fun formatTime(ms: Long?): String {
    if (ms == null || ms <= 0L) return "Not synced"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ms))
}

class MorningDashboardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("morning"), context)
        val radius = (settings?.globalCornerRadiusDp ?: 28).dp
        val liveTel = app?.container?.deviceConnector?.readTelemetry()
        val liveBattText = liveTel?.let { "${it.batteryPct}%${if (it.isCharging) " ⚡" else ""}" }

        provideContent {
            MorningDashboardContent(
                colors = colors,
                radius = radius,
                bindings = bindings,
                liveBattText = liveBattText,
            )
        }
    }
}

@Composable
private fun MorningDashboardContent(
    colors: GlanceThemeTokens,
    radius: androidx.compose.ui.unit.Dp,
    bindings: Map<String, BindingValue>,
    liveBattText: String?,
) {
    val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    val date = bindings["device.time"]?.secondaryText ?: "Today"
    val temp = bindings["weather.temperature"]?.displayValue ?: "—"
    val steps = bindings["health.steps"]?.displayValue ?: "Locked"
    val batt = liveBattText ?: bindings["device.battery"]?.displayValue ?: "—"
    val events = bindings["calendar.today"]?.listItems.orEmpty().take(2)
    val updated = formatTime(bindings.values.maxOfOrNull { it.updatedAtMs })

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(radius)
            .background(colors.surface)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = time,
                        style = TextStyle(color = colors.ink, fontSize = 28.sp, fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "$date · Battery $batt",
                        style = TextStyle(color = colors.inkMuted, fontSize = 11.sp),
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = temp,
                        style = TextStyle(color = colors.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Steps: $steps",
                        style = TextStyle(color = colors.inkMuted, fontSize = 11.sp),
                    )
                }
            }
            Spacer(modifier = GlanceModifier.height(10.dp))
            if (events.isEmpty()) {
                Text(
                    text = "Calendar clear or permission needed",
                    style = TextStyle(color = colors.inkMuted, fontSize = 12.sp),
                )
            } else {
                events.forEach { ev ->
                    Text(
                        text = "• $ev",
                        maxLines = 1,
                        style = TextStyle(color = colors.ink, fontSize = 12.sp),
                    )
                }
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "Updated $updated",
                style = TextStyle(color = colors.inkMuted, fontSize = 10.sp),
            )
        }
    }
}

class CompactStatWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("compact"), context)
        val radius = (settings?.globalCornerRadiusDp ?: 24).dp
        val liveTel = app?.container?.deviceConnector?.readTelemetry()

        provideContent {
            val battValue = liveTel?.let { "${it.batteryPct}%" } ?: bindings["device.battery"]?.displayValue ?: "—"
            val battSub = liveTel?.let { if (it.isCharging) "Charging ⚡" else "${it.tempC.toInt()}°C · Discharging" }
                ?: bindings["device.battery"]?.secondaryText ?: "Battery"
            val temp = bindings["weather.temperature"]
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(radius)
                    .background(colors.surface)
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp),
            ) {
                Text(
                    text = "DEVICE PULSE",
                    style = TextStyle(color = colors.inkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = battValue,
                    style = TextStyle(color = colors.ink, fontSize = 30.sp, fontWeight = FontWeight.Bold),
                )
                Text(
                    text = battSub,
                    maxLines = 1,
                    style = TextStyle(color = colors.inkMuted, fontSize = 11.sp),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "Weather: ${temp?.displayValue ?: "—"}",
                    style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                )
            }
        }
    }
}

class QuickLogWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("quick_log"), context)
        val radius = (settings?.globalCornerRadiusDp ?: 24).dp

        provideContent {
            val water = bindings["manual.water"]
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(radius)
                    .background(colors.surface)
                    .padding(14.dp),
            ) {
                Text(
                    text = "HYDRATION",
                    style = TextStyle(color = colors.inkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = water?.displayValue ?: "0 ml",
                    style = TextStyle(color = colors.ink, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                )
                Text(
                    text = water?.secondaryText ?: "Goal 2000 ml",
                    style = TextStyle(color = colors.inkMuted, fontSize = 11.sp),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(14.dp)
                            .background(colors.accentSecondary)
                            .clickable(actionRunCallback<IncrementWaterCallback>())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+250 ml",
                            style = TextStyle(color = colors.ink, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                }
            }
        }
    }
}

class IncrementWaterCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val app = context.applicationContext as? MaterialWidgetsApp ?: return
        app.container.connectorHub.quickLog("manual.water", 250.0, "Water (widget +250 ml)")
        QuickLogWidget().updateAll(context)
    }
}

class AgendaWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as? MaterialWidgetsApp
        val settings = app?.container?.repository?.preferences?.current()
        val bindings = app?.container?.repository?.getCachedBindingsSnapshot().orEmpty()
        val colors = WidgetColorTokens.resolve(settings?.colorForWidget("agenda"), context)
        val radius = (settings?.globalCornerRadiusDp ?: 24).dp

        provideContent {
            val events = bindings["calendar.today"]?.listItems.orEmpty().take(3)
            val status = bindings["calendar.today"]?.displayValue ?: "Agenda"
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(radius)
                    .background(colors.surfaceAlt)
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp),
            ) {
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    Text(
                        text = "TODAY AGENDA",
                        style = TextStyle(color = colors.inkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    )
                    Spacer(modifier = GlanceModifier.defaultWeight())
                    Text(
                        text = status,
                        style = TextStyle(color = colors.ink, fontSize = 11.sp),
                    )
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                if (events.isEmpty()) {
                    Text(
                        text = "No upcoming events (or grant Calendar permission in Settings).",
                        style = TextStyle(color = colors.inkMuted, fontSize = 12.sp),
                    )
                } else {
                    events.forEach { ev ->
                        Text(
                            text = "• $ev",
                            maxLines = 1,
                            style = TextStyle(color = colors.ink, fontSize = 12.sp),
                        )
                        Spacer(modifier = GlanceModifier.height(3.dp))
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "Updated ${formatTime(bindings["calendar.today"]?.updatedAtMs)}",
                    style = TextStyle(color = colors.inkMuted, fontSize = 10.sp),
                )
            }
        }
    }
}

class MorningDashboardWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}

class CompactStatWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}

class QuickLogWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}

class AgendaWidgetReceiver : android.appwidget.AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: android.appwidget.AppWidgetManager, appWidgetIds: IntArray) {
        WidgetEngine.pushInstant(context, javaClass, appWidgetIds)
        WidgetEngine.refreshProviderAsync(context, javaClass, goAsync())
    }
}
