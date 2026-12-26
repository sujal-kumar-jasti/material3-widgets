package com.example.core.model

enum class RequestType(val label: String) {
    ASK("Ask"),
    SHOW("Show"),
    WATCH("Watch"),
    REMIND("Remind"),
    LOG("Log"),
    DO("Do"),
    AUTOMATE("Automate"),
    PROJECT("Project"),
    COMPARE("Compare"),
    CREATE("Create");

    companion object {
        fun fromWire(value: String?): RequestType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SHOW
    }
}

enum class CapabilityLevel(val label: String, val summary: String) {
    FULL("FULL", "App completes this end-to-end"),
    ASSISTED("ASSISTED", "App prepares it, you confirm"),
    GUIDED("GUIDED", "App guides you step-by-step"),
    UNSUPPORTED("UNSUPPORTED", "Not permitted by Android or APIs");

    companion object {
        fun fromWire(value: String?): CapabilityLevel =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ASSISTED
    }
}

enum class GoalStatus(val label: String) {
    DRAFT("Draft"),
    NEEDS_INFORMATION("Needs info"),
    NEEDS_PERMISSION("Needs permission"),
    READY("Ready"),
    RUNNING("Running"),
    WAITING("Waiting"),
    NEEDS_APPROVAL("Needs approval"),
    BLOCKED("Blocked"),
    DONE("Done"),
    FAILED("Failed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromWire(value: String?): GoalStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: DRAFT
    }
}

enum class TriggerType(val label: String) {
    MANUAL("Manual tap"),
    BATTERY_BELOW("Battery below %"),
    SCREEN_TIME_ABOVE("Screen time above min"),
    WEATHER_TEMP_BELOW("Temperature below °C"),
    STEPS_REACHED("Daily steps reached"),
    SCHEDULED_DAILY("Daily schedule");

    companion object {
        fun fromWire(value: String?): TriggerType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MANUAL
    }
}

data class RouterPlanResult(
    val originalPrompt: String,
    val requestType: RequestType,
    val capabilityLevel: CapabilityLevel,
    val title: String,
    val summary: String,
    val steps: List<String>,
    val dataUsed: List<String>,
    val permissionsNeeded: List<String>,
    val requiresConfirmation: Boolean,
    val clarifyingQuestion: String? = null,
    val suggestedWidgetPrompt: String? = null,
    val suggestedTrigger: TriggerType? = null,
    val suggestedThreshold: Double? = null,
    val suggestedReminderMinutes: Int? = null,
    val source: String = "Firebase AI Logic",
)

enum class RiskLevel { LOW, MEDIUM, HIGH }

enum class DataAvailability {
    READY,
    NEEDS_PERMISSION,
    NEEDS_SETUP,
    UNAVAILABLE,
    ERROR,
}

data class ConnectorStatus(
    val id: String,
    val name: String,
    val description: String,
    val availability: DataAvailability,
    val permissionSummary: String,
    val whatLeavesDevice: String,
    val lastUpdatedMs: Long?,
    val statusDetail: String,
    val playPolicyNote: String,
)

data class BindingValue(
    val bind: String,
    val displayValue: String,
    val numericValue: Double? = null,
    val goalValue: Double? = null,
    val secondaryText: String = "",
    val listItems: List<String> = emptyList(),
    val trendPoints: List<Float> = emptyList(),
    val availability: DataAvailability = DataAvailability.READY,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val isStale: Boolean = false,
    val isMaskedSensitive: Boolean = false,
)

data class WidgetPreset(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val glanceKind: String, // "morning", "compact", "quick_log", "agenda"
    val spec: WidgetSpec,
    val requiredConnectors: List<String>,
)
