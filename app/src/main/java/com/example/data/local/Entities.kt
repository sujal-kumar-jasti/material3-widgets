package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "widgets")
data class WidgetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val glanceKind: String, // "morning", "compact", "quick_log", "agenda"
    val specJson: String,
    val isPinnedOnHome: Boolean = true,
    val sortOrder: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "widget_versions")
data class WidgetVersionEntity(
    @PrimaryKey(autoGenerate = true) val versionId: Long = 0,
    val widgetId: String,
    val specJson: String,
    val note: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val prompt: String,
    val requestType: String,
    val capabilityLevel: String,
    val status: String,
    val summary: String,
    val stepsJson: String, // JSON array of {text, done, evidence}
    val dataUsedCsv: String,
    val permissionsCsv: String,
    val requiresApproval: Boolean,
    val nextStep: String,
    val evidence: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "manual_logs")
data class ManualLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bindingKey: String, // e.g., "manual.water", "manual.focus", "manual.habit", "manual.expense"
    val amount: Double,
    val label: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "automation_rules")
data class AutomationRuleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val triggerType: String,
    val threshold: Double,
    val conditionLabel: String,
    val actionMessage: String,
    val isEnabled: Boolean = true,
    val lastTriggeredMs: Long? = null,
    val triggerCount: Int = 0,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "connector_cache")
data class ConnectorCacheEntity(
    @PrimaryKey val bindingKey: String,
    val displayValue: String,
    val numericValue: Double?,
    val goalValue: Double?,
    val secondaryText: String,
    val listItemsJson: String,
    val trendJson: String,
    val availability: String,
    val updatedAtMs: Long,
)

@Entity(tableName = "activity_events")
data class ActivityEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String, // "GOAL", "WIDGET", "CONNECTOR", "RULE", "AI", "PRIVACY"
    val title: String,
    val detail: String,
    val timestampMs: Long = System.currentTimeMillis(),
)
