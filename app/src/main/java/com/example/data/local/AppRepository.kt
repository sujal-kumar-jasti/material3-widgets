package com.example.data.local

import com.example.core.model.BindingValue
import com.example.core.model.DataAvailability
import com.example.core.model.GoalStatus
import com.example.core.model.TriggerType
import com.example.core.model.WidgetPreset
import com.example.core.model.WidgetPresets
import com.example.core.model.WidgetSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class AppRepository(
    private val db: AppDatabase,
    val preferences: AppPreferences,
) {
    val widgets: Flow<List<WidgetEntity>> = db.widgetDao().observeAll()
    val goals: Flow<List<GoalEntity>> = db.goalDao().observeAll()
    val rules: Flow<List<AutomationRuleEntity>> = db.automationRuleDao().observeAll()
    val activityEvents: Flow<List<ActivityEventEntity>> = db.activityEventDao().observeRecent()

    val cachedBindings: Flow<Map<String, BindingValue>> = db.connectorCacheDao().observeAll().map { list ->
        list.associate { entity -> entity.bindingKey to entity.toBindingValue() }
    }

    fun observeWidgetVersions(widgetId: String): Flow<List<WidgetVersionEntity>> =
        db.widgetVersionDao().observeForWidget(widgetId)

    suspend fun getAllWidgets(): List<WidgetEntity> = db.widgetDao().getAll()
    suspend fun getWidgetById(id: String): WidgetEntity? = db.widgetDao().getById(id)
    suspend fun getGoalById(id: String): GoalEntity? = db.goalDao().getById(id)
    suspend fun getEnabledRules(): List<AutomationRuleEntity> = db.automationRuleDao().getEnabled()

    suspend fun getCachedBindingsSnapshot(): Map<String, BindingValue> =
        db.connectorCacheDao().getAll().associate { it.bindingKey to it.toBindingValue() }

    suspend fun seedDefaultsIfEmpty() {
        if (db.widgetDao().count() == 0) {
            val starterIds = listOf("preset_morning_dashboard", "preset_device_pulse", "preset_water_log")
            WidgetPresets.all.filter { it.id in starterIds }.forEachIndexed { idx, preset ->
                val entity = WidgetEntity(
                    id = preset.id,
                    title = preset.title,
                    category = preset.category,
                    glanceKind = preset.glanceKind,
                    specJson = preset.spec.toJson(),
                    isPinnedOnHome = true,
                    sortOrder = idx,
                )
                db.widgetDao().upsert(entity)
                db.widgetVersionDao().insert(
                    WidgetVersionEntity(
                        widgetId = entity.id,
                        specJson = entity.specJson,
                        note = "Starter preset",
                    )
                )
            }
        }

        if (db.goalDao().count() == 0) {
            val stepsJson = JSONArray()
                .put(JSONObject().put("text", "Enable optional Weather city or coarse location").put("done", false).put("evidence", ""))
                .put(JSONObject().put("text", "Grant Calendar or Health Connect access if desired").put("done", false).put("evidence", ""))
                .put(JSONObject().put("text", "Pin Morning Brief or Water Counter widget to Home Screen").put("done", false).put("evidence", ""))
                .toString()
            db.goalDao().upsert(
                GoalEntity(
                    id = "goal_mvp_setup",
                    title = "7-Day Calm Home Screen Challenge",
                    prompt = "Build a clutter-free morning dashboard and track hydration daily",
                    requestType = "PROJECT",
                    capabilityLevel = "FULL",
                    status = GoalStatus.RUNNING.name,
                    summary = "Multi-step local project tracking your starter widgets and daily habit progress.",
                    stepsJson = stepsJson,
                    dataUsedCsv = "device.battery,weather.temperature,manual.water",
                    permissionsCsv = "None required to start",
                    requiresApproval = false,
                    nextStep = "Pin your first Glance widget to your Android home screen",
                    evidence = "Local project initialized",
                )
            )
        }

        if (db.automationRuleDao().count() == 0) {
            db.automationRuleDao().upsert(
                AutomationRuleEntity(
                    id = "rule_battery_watch",
                    name = "Low Battery Heads-Up",
                    triggerType = TriggerType.BATTERY_BELOW.name,
                    threshold = 20.0,
                    conditionLabel = "Battery drops below 20%",
                    actionMessage = "Battery is under 20%. Consider Battery Saver or plugging in.",
                    isEnabled = true,
                )
            )
            db.automationRuleDao().upsert(
                AutomationRuleEntity(
                    id = "rule_screen_time_watch",
                    name = "Mindful Screen Check",
                    triggerType = TriggerType.SCREEN_TIME_ABOVE.name,
                    threshold = 180.0,
                    conditionLabel = "Daily screen time exceeds 180 min",
                    actionMessage = "You've passed 3 hours of screen time today. Time for a short break?",
                    isEnabled = true,
                )
            )
        }
    }

    suspend fun saveWidget(
        id: String = UUID.randomUUID().toString(),
        spec: WidgetSpec,
        glanceKind: String = "compact",
        isPinnedOnHome: Boolean = true,
        versionNote: String = "Saved changes",
    ): WidgetEntity {
        val entity = WidgetEntity(
            id = id,
            title = spec.title,
            category = spec.category,
            glanceKind = glanceKind,
            specJson = spec.toJson(),
            isPinnedOnHome = isPinnedOnHome,
            updatedAtMs = System.currentTimeMillis(),
        )
        db.widgetDao().upsert(entity)
        db.widgetVersionDao().insert(
            WidgetVersionEntity(
                widgetId = entity.id,
                specJson = entity.specJson,
                note = versionNote,
            )
        )
        logActivity("WIDGET", "Saved widget: ${spec.title}", versionNote)
        return entity
    }

    suspend fun installPreset(preset: WidgetPreset): WidgetEntity {
        val existing = db.widgetDao().getById(preset.id)
        if (existing != null) {
            val updated = existing.copy(isPinnedOnHome = true, updatedAtMs = System.currentTimeMillis())
            db.widgetDao().upsert(updated)
            logActivity("WIDGET", "Pinned preset: ${preset.title}", "Added to Home dashboard")
            return updated
        }
        return saveWidget(
            id = preset.id,
            spec = preset.spec,
            glanceKind = preset.glanceKind,
            isPinnedOnHome = true,
            versionNote = "Installed from library",
        )
    }

    suspend fun restoreWidgetEntity(entity: WidgetEntity) {
        db.widgetDao().upsert(entity)
        logActivity("WIDGET", "Restored widget: ${entity.title}", "Undo completed")
    }

    suspend fun deleteWidget(id: String) {
        val existing = db.widgetDao().getById(id)
        db.widgetDao().deleteById(id)
        db.widgetVersionDao().deleteForWidget(id)
        if (existing != null) {
            logActivity("WIDGET", "Removed widget: ${existing.title}", "Deleted locally")
        }
    }

    suspend fun toggleHomePin(id: String) {
        val existing = db.widgetDao().getById(id) ?: return
        db.widgetDao().upsert(
            existing.copy(isPinnedOnHome = !existing.isPinnedOnHome, updatedAtMs = System.currentTimeMillis())
        )
    }

    suspend fun upsertGoal(goal: GoalEntity) {
        db.goalDao().upsert(goal)
    }

    suspend fun deleteGoal(id: String) {
        db.goalDao().deleteById(id)
        logActivity("GOAL", "Deleted goal", "Removed from local database")
    }

    suspend fun addManualLog(bindingKey: String, amount: Double, label: String): Long {
        val rowId = db.manualLogDao().insert(
            ManualLogEntity(bindingKey = bindingKey, amount = amount, label = label)
        )
        logActivity("CONNECTOR", "Logged $label", "$bindingKey: +$amount")
        return rowId
    }

    suspend fun deleteManualLog(id: Long) {
        db.manualLogDao().deleteById(id)
    }

    suspend fun getTodaySum(bindingKey: String): Double {
        return db.manualLogDao().sumSince(bindingKey, startOfTodayMs())
    }

    suspend fun getRecentManualLogs(bindingKey: String, days: Int = 7): List<ManualLogEntity> {
        val since = startOfTodayMs() - (days - 1).coerceAtLeast(1) * 86_400_000L
        return db.manualLogDao().getSince(bindingKey, since)
    }

    suspend fun upsertRule(rule: AutomationRuleEntity) {
        db.automationRuleDao().upsert(rule)
        logActivity("RULE", "Saved rule: ${rule.name}", rule.conditionLabel)
    }

    suspend fun deleteRule(id: String) {
        db.automationRuleDao().deleteById(id)
        logActivity("RULE", "Deleted automation rule", "Removed locally")
    }

    suspend fun cacheBindingValues(values: List<BindingValue>) {
        val entities = values.map { v ->
            ConnectorCacheEntity(
                bindingKey = v.bind,
                displayValue = v.displayValue,
                numericValue = v.numericValue,
                goalValue = v.goalValue,
                secondaryText = v.secondaryText,
                listItemsJson = JSONArray(v.listItems).toString(),
                trendJson = JSONArray(v.trendPoints.map { it.toDouble() }).toString(),
                availability = v.availability.name,
                updatedAtMs = v.updatedAtMs,
            )
        }
        db.connectorCacheDao().upsertAll(entities)
    }

    suspend fun logActivity(category: String, title: String, detail: String) {
        db.activityEventDao().insert(
            ActivityEventEntity(category = category, title = title, detail = detail)
        )
    }

    suspend fun exportAllDataJson(): String {
        val root = JSONObject()
        root.put("app", "Material 3 Widgets")
        root.put("exportedAtMs", System.currentTimeMillis())

        val widgetsArr = JSONArray()
        db.widgetDao().getAll().forEach { w ->
            widgetsArr.put(
                JSONObject()
                    .put("id", w.id)
                    .put("title", w.title)
                    .put("category", w.category)
                    .put("spec", JSONObject(w.specJson))
            )
        }
        root.put("widgets", widgetsArr)

        val goalsArr = JSONArray()
        db.goalDao().getAll().forEach { g ->
            goalsArr.put(
                JSONObject()
                    .put("id", g.id)
                    .put("title", g.title)
                    .put("type", g.requestType)
                    .put("status", g.status)
                    .put("steps", JSONArray(g.stepsJson))
            )
        }
        root.put("goals", goalsArr)

        val logsArr = JSONArray()
        db.manualLogDao().getAll().forEach { l ->
            logsArr.put(
                JSONObject()
                    .put("binding", l.bindingKey)
                    .put("amount", l.amount)
                    .put("label", l.label)
                    .put("timestampMs", l.timestampMs)
            )
        }
        root.put("manualLogs", logsArr)

        val rulesArr = JSONArray()
        db.automationRuleDao().getAll().forEach { r ->
            rulesArr.put(
                JSONObject()
                    .put("name", r.name)
                    .put("trigger", r.triggerType)
                    .put("threshold", r.threshold)
                    .put("enabled", r.isEnabled)
            )
        }
        root.put("automationRules", rulesArr)
        return root.toString(2)
    }

    suspend fun wipeAllData() {
        db.widgetDao().clearAll()
        db.widgetVersionDao().clearAll()
        db.goalDao().clearAll()
        db.manualLogDao().clearAll()
        db.automationRuleDao().clearAll()
        db.connectorCacheDao().clearAll()
        db.activityEventDao().clearAll()
        preferences.clearAll()
        seedDefaultsIfEmpty()
        logActivity("PRIVACY", "All local data reset", "Database and preferences wiped cleanly")
    }

    companion object {
        fun startOfTodayMs(): Long {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            return cal.timeInMillis
        }
    }
}

private fun ConnectorCacheEntity.toBindingValue(): BindingValue {
    val list = mutableListOf<String>()
    runCatching {
        val arr = JSONArray(listItemsJson)
        for (i in 0 until arr.length()) list.add(arr.getString(i))
    }
    val trend = mutableListOf<Float>()
    runCatching {
        val arr = JSONArray(trendJson)
        for (i in 0 until arr.length()) trend.add(arr.getDouble(i).toFloat())
    }
    val avail = runCatching { DataAvailability.valueOf(availability) }
        .getOrDefault(DataAvailability.READY)
    return BindingValue(
        bind = bindingKey,
        displayValue = displayValue,
        numericValue = numericValue,
        goalValue = goalValue,
        secondaryText = secondaryText,
        listItems = list,
        trendPoints = trend,
        availability = avail,
        updatedAtMs = updatedAtMs,
        isStale = (System.currentTimeMillis() - updatedAtMs) > 60 * 60 * 1000L,
    )
}
