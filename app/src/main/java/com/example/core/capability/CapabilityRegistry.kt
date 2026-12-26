package com.example.core.capability

import com.example.core.model.CapabilityLevel
import com.example.core.model.RiskLevel

enum class CapabilityKind { READ, WRITE, WATCH }

data class CapabilityEntry(
    val id: String,
    val connectorId: String,
    val description: String,
    val outputs: String,
    val kind: CapabilityKind,
    val level: CapabilityLevel,
    val requiredPermission: String?,
    val requiresAccount: Boolean = false,
    val cost: String = "Free",
    val rateLimit: String = "Local",
    val freshnessMinutes: Int = 15,
    val offlineCapable: Boolean = true,
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val minAndroidApi: Int = 26,
    val regions: String = "Global",
    val leavesDevice: Boolean = false,
    val sensitiveForAi: Boolean = false,
)

object CapabilityRegistry {
    val entries: List<CapabilityEntry> = listOf(
        // Device Stats
        CapabilityEntry(
            id = "device.time",
            connectorId = "device",
            description = "Current local time and formatted date",
            outputs = "HH:mm, weekday, date",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
        ),
        CapabilityEntry(
            id = "device.battery",
            connectorId = "device",
            description = "Battery percentage, charging state, and temperature",
            outputs = "percent (0..100), charging status",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 5,
        ),
        CapabilityEntry(
            id = "device.storage",
            connectorId = "device",
            description = "Internal storage used vs. available GB",
            outputs = "free GB, used percent",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 30,
        ),
        CapabilityEntry(
            id = "device.network",
            connectorId = "device",
            description = "Active network type (Wi-Fi, Cellular, Offline)",
            outputs = "connection status",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 5,
        ),
        CapabilityEntry(
            id = "device.settings_shortcut",
            connectorId = "device",
            description = "Open Display, Battery, Wi-Fi, or Usage Settings panels",
            outputs = "settings intent launch",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.GUIDED,
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
        ),

        // Manual Entry & Reminders
        CapabilityEntry(
            id = "manual.water",
            connectorId = "manual",
            description = "Local daily water intake counter (ml) with +250ml quick log",
            outputs = "today ml, goal ml, trend",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
        ),
        CapabilityEntry(
            id = "manual.focus",
            connectorId = "manual",
            description = "Daily deep-focus sessions or minutes logged locally",
            outputs = "today minutes, goal minutes, streak",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
        ),
        CapabilityEntry(
            id = "manual.habit",
            connectorId = "manual",
            description = "Custom habit / task completion counter stored in Room",
            outputs = "count, checklist items",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
        ),
        CapabilityEntry(
            id = "manual.expense",
            connectorId = "manual",
            description = "Simple local daily spend tracker (no banking access)",
            outputs = "today total, recent entries",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
            sensitiveForAi = true,
        ),
        CapabilityEntry(
            id = "manual.reminder",
            connectorId = "manual",
            description = "Schedule a local notification reminder via WorkManager",
            outputs = "notification trigger",
            kind = CapabilityKind.WATCH,
            level = CapabilityLevel.FULL,
            requiredPermission = "POST_NOTIFICATIONS",
            riskLevel = RiskLevel.LOW,
        ),
        CapabilityEntry(
            id = "manual.countdown",
            connectorId = "manual",
            description = "Days remaining until a personal milestone or deadline",
            outputs = "days remaining, label",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 60,
        ),

        // Contacts & Quick Message (Play-compliant)
        CapabilityEntry(
            id = "contacts.favorites",
            connectorId = "contacts",
            description = "Starred/favorite contacts with one-tap Call & SMS composer links",
            outputs = "name, initials, phone number for ACTION_DIAL / ACTION_SENDTO",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "READ_CONTACTS",
            freshnessMinutes = 60,
            sensitiveForAi = true,
        ),

        // On-Device Calendar
        CapabilityEntry(
            id = "calendar.today",
            connectorId = "calendar",
            description = "Upcoming events from Android CalendarContract for the next 24h",
            outputs = "list of event titles and start times",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "READ_CALENDAR",
            freshnessMinutes = 15,
            sensitiveForAi = true,
        ),
        CapabilityEntry(
            id = "calendar.next_event",
            connectorId = "calendar",
            description = "Single next calendar event with countdown",
            outputs = "title, time until start",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "READ_CALENDAR",
            freshnessMinutes = 15,
            sensitiveForAi = true,
        ),
        CapabilityEntry(
            id = "calendar.create_event",
            connectorId = "calendar",
            description = "Prepare a Calendar event draft via Android Calendar intent",
            outputs = "pre-filled Calendar editor",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.ASSISTED,
            requiredPermission = null,
            riskLevel = RiskLevel.MEDIUM,
        ),

        // Digital Wellbeing / Usage Stats
        CapabilityEntry(
            id = "usage.screen_time",
            connectorId = "usage",
            description = "Today's total foreground screen time via UsageStatsManager",
            outputs = "minutes today, formatted duration",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "PACKAGE_USAGE_STATS",
            freshnessMinutes = 15,
            sensitiveForAi = true,
        ),
        CapabilityEntry(
            id = "usage.top_apps",
            connectorId = "usage",
            description = "Top 3 most-used apps today from UsageStatsManager",
            outputs = "app name and duration list",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "PACKAGE_USAGE_STATS",
            freshnessMinutes = 15,
            sensitiveForAi = true,
        ),

        // Health Connect
        CapabilityEntry(
            id = "health.steps",
            connectorId = "health",
            description = "Today's step count read from Health Connect",
            outputs = "step count integer, daily progress",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "READ_STEPS",
            freshnessMinutes = 15,
            sensitiveForAi = true,
        ),
        CapabilityEntry(
            id = "health.sleep",
            connectorId = "health",
            description = "Last night's total sleep duration from Health Connect",
            outputs = "hours and minutes slept",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "READ_SLEEP",
            freshnessMinutes = 60,
            sensitiveForAi = true,
        ),

        // Weather (Open-Meteo keyless API)
        CapabilityEntry(
            id = "weather.temperature",
            connectorId = "weather",
            description = "Current outdoor temperature (°C) from Open-Meteo",
            outputs = "temperature °C, feels-like, condition",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "Optional ACCESS_COARSE_LOCATION",
            cost = "Free (non-commercial Open-Meteo)",
            rateLimit = "Cached 30 min",
            freshnessMinutes = 30,
            offlineCapable = false,
            leavesDevice = true,
        ),
        CapabilityEntry(
            id = "weather.forecast",
            connectorId = "weather",
            description = "Today's high/low temperature and precipitation outlook",
            outputs = "summary list, hourly trend points",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "Optional ACCESS_FINE_LOCATION / ACCESS_COARSE_LOCATION",
            cost = "Free (non-commercial Open-Meteo)",
            rateLimit = "Cached 15 min",
            freshnessMinutes = 15,
            offlineCapable = false,
            leavesDevice = true,
        ),

        // Media & Alerts (local NotificationListenerService)
        CapabilityEntry(
            id = "media.now_playing",
            connectorId = "media",
            description = "Currently playing track, artist, progress, and Play/Pause/Skip controls",
            outputs = "title, artist, playing flag, progress",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "Notification Access (Settings)",
            freshnessMinutes = 1,
        ),
        CapabilityEntry(
            id = "alerts.unread_count",
            connectorId = "media",
            description = "Anonymous local unread alert count (never reads message contents)",
            outputs = "integer count",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "Notification Access (Settings)",
            freshnessMinutes = 1,
        ),

        // Bluetooth Gear Battery
        CapabilityEntry(
            id = "bluetooth.devices",
            connectorId = "bluetooth",
            description = "Connected Bluetooth earbuds, headphones, and watch battery percentage",
            outputs = "device name, battery %",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = "BLUETOOTH_CONNECT",
            freshnessMinutes = 5,
        ),

        // Compass & Torch Tools
        CapabilityEntry(
            id = "device.compass",
            connectorId = "tools",
            description = "On-device magnetic compass heading and cardinal direction",
            outputs = "degrees, N/E/S/W",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
        ),
        CapabilityEntry(
            id = "device.torch",
            connectorId = "tools",
            description = "One-tap flashlight toggle via CameraManager",
            outputs = "on/off state",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 1,
        ),

        // Daily Quotes (Offline)
        CapabilityEntry(
            id = "daily.quote",
            connectorId = "quote",
            description = "Daily calm affirmation and focus quote from local curated deck",
            outputs = "quote text, author",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.FULL,
            requiredPermission = null,
            freshnessMinutes = 720,
        ),

        // Explicitly Unsupported Boundaries (honest declarations for AI Router)
        CapabilityEntry(
            id = "system.toggle_wifi_direct",
            connectorId = "device",
            description = "Silently toggling Wi-Fi or Bluetooth without user interaction",
            outputs = "Not allowed by Android 10+ — open Settings panel instead",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.UNSUPPORTED,
            requiredPermission = null,
            riskLevel = RiskLevel.HIGH,
        ),
        CapabilityEntry(
            id = "system.read_sms_calls",
            connectorId = "device",
            description = "Reading SMS messages or call logs",
            outputs = "Prohibited by Play Policy and app privacy posture",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.UNSUPPORTED,
            requiredPermission = null,
            riskLevel = RiskLevel.HIGH,
        ),
        CapabilityEntry(
            id = "system.live_widget_blur",
            connectorId = "device",
            description = "Guaranteed OS-wide live backdrop blur on Android home-screen widgets",
            outputs = "Use readable translucency + optional simulated frost photo",
            kind = CapabilityKind.READ,
            level = CapabilityLevel.UNSUPPORTED,
            requiredPermission = null,
            riskLevel = RiskLevel.LOW,
        ),
        CapabilityEntry(
            id = "finance.move_money",
            connectorId = "manual",
            description = "Sending money, paying bills, or accessing bank accounts",
            outputs = "Use manual expense tracking only",
            kind = CapabilityKind.WRITE,
            level = CapabilityLevel.UNSUPPORTED,
            requiredPermission = null,
            riskLevel = RiskLevel.HIGH,
        ),
    )

    val byId: Map<String, CapabilityEntry> = entries.associateBy { it.id }

    val allowedWidgetBindings: Set<String> = entries
        .filter { it.kind != CapabilityKind.WRITE || it.connectorId == "manual" }
        .filter { it.level != CapabilityLevel.UNSUPPORTED }
        .map { it.id }
        .toSet()

    fun summaryForAiPrompt(): String = buildString {
        appendLine("Registered Capability Registry (ONLY use these exact IDs):")
        entries.forEach { e ->
            append("- ${e.id} [${e.level.label}, ${e.kind.name}]: ${e.description}")
            if (!e.requiredPermission.isNullOrBlank()) {
                append(" (perm: ${e.requiredPermission})")
            }
            appendLine()
        }
    }
}
