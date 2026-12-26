package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

object WidgetPinHelper {
    fun receiverForKind(glanceKind: String): Class<*> = when (glanceKind) {
        // Native zero-drain ticking clocks & Chronometer Pomodoro
        "scallop_clock" -> NativeAnalogClockProvider::class.java
        "stacked_clock" -> NativeStackedClockProvider::class.java
        "split_clock" -> NativeSplitClockProvider::class.java
        "day_clock_pill" -> NativeDayClockPillProvider::class.java
        "world_clock" -> NativeWorldClockProvider::class.java
        "focus_timer" -> NativePomodoroProvider::class.java
        "calendar_clock_combo" -> NativeCalendarClockComboProvider::class.java
        // Weather suite
        "pebble_weather" -> PebbleWeatherWidgetReceiver::class.java
        "wide_weather" -> WideWeatherWidgetReceiver::class.java
        "uv_dial" -> UvDialWidgetReceiver::class.java
        "sun_arc" -> SunArcWidgetReceiver::class.java
        // Device stats suite
        "dot_matrix" -> DotMatrixWidgetReceiver::class.java
        "device_rings" -> DeviceRingsWidgetReceiver::class.java
        "battery_pill" -> BatteryPillWidgetReceiver::class.java
        "battery_blocks" -> BatteryBlocksWidgetReceiver::class.java
        "battery_bubble" -> BatteryBubbleWidgetReceiver::class.java
        // People & Contacts
        "people_contacts" -> PeopleContactsWidgetReceiver::class.java
        "single_contact" -> SingleContactWidgetReceiver::class.java
        // Calendar suite
        "calendar_countdown" -> CalendarCountdownWidgetReceiver::class.java
        "calendar_tearoff" -> CalendarTearOffWidgetReceiver::class.java
        "calendar_three_day" -> CalendarThreeDayWidgetReceiver::class.java
        // Lifestyle, Media & Tools
        "clover_capture" -> CloverCaptureWidgetReceiver::class.java
        "now_playing" -> NowPlayingWidgetReceiver::class.java
        "steps_ring" -> StepsRingWidgetReceiver::class.java
        "screen_bubble" -> ScreenBubbleWidgetReceiver::class.java
        "daily_quote" -> DailyQuoteWidgetReceiver::class.java
        "daily_note" -> DailyNoteWidgetReceiver::class.java
        "reminders_list" -> RemindersListWidgetReceiver::class.java
        "quick_toggles" -> QuickTogglesWidgetReceiver::class.java
        "photo_frame" -> PhotoFrameWidgetReceiver::class.java
        "compass_tools" -> CompassToolsWidgetReceiver::class.java
        // Legacy Glance widgets
        "morning" -> MorningDashboardWidgetReceiver::class.java
        "quick_log" -> QuickLogWidgetReceiver::class.java
        "agenda" -> AgendaWidgetReceiver::class.java
        else -> CompactStatWidgetReceiver::class.java
    }

    fun requestPin(context: Context, glanceKind: String, label: String = glanceKind): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, receiverForKind(glanceKind))
        val callbackIntent = Intent(context, WidgetPinnedReceiver::class.java).apply {
            putExtra("widget_label", label)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            glanceKind.hashCode(),
            callbackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        return runCatching {
            manager.requestPinAppWidget(provider, null, pending)
        }.getOrDefault(false)
    }
}
