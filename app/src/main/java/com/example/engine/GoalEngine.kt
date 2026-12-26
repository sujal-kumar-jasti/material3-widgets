package com.example.engine

import com.example.core.model.CapabilityLevel
import com.example.core.model.GoalStatus
import com.example.core.model.RequestType
import com.example.core.model.RouterPlanResult
import com.example.core.model.TriggerType
import com.example.data.local.AppRepository
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.GoalEntity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class GoalStep(
    val text: String,
    val done: Boolean = false,
    val evidence: String = "",
)

class GoalEngine(
    private val repository: AppRepository,
    private val scheduler: AppScheduler,
) {
    /**
     * Explicit offline/non-AI rule classifier so users can still plan basic SHOW, WATCH, REMIND,
     * LOG, and PROJECT requests without network (never masquerades as AI).
     */
    fun classifyOffline(prompt: String): RouterPlanResult {
        val lower = prompt.lowercase()
        return when {
            listOf("sms", "call log", "toggle wifi", "turn off bluetooth", "send money", "bank").any { it in lower } ->
                RouterPlanResult(
                    originalPrompt = prompt,
                    requestType = RequestType.DO,
                    capabilityLevel = CapabilityLevel.UNSUPPORTED,
                    title = "Not permitted by Android",
                    summary = "Android and Play Policy restrict direct silent access for this request. Use a Settings shortcut or manual log instead.",
                    steps = listOf("Open the relevant Android Settings panel manually", "Or track status locally with a widget"),
                    dataUsed = emptyList(),
                    permissionsNeeded = emptyList(),
                    requiresConfirmation = false,
                    source = "Offline Rule Engine",
                )
            listOf("remind", "alarm", "notify me in", "alert me at").any { it in lower } ->
                RouterPlanResult(
                    originalPrompt = prompt,
                    requestType = RequestType.REMIND,
                    capabilityLevel = CapabilityLevel.FULL,
                    title = "Local Reminder",
                    summary = "Schedules a notification reminder using WorkManager on your phone.",
                    steps = listOf("Confirm reminder message & timing", "Schedule notification via WorkManager", "Mark done from Activity when complete"),
                    dataUsed = listOf("manual.reminder"),
                    permissionsNeeded = listOf("POST_NOTIFICATIONS"),
                    requiresConfirmation = true,
                    suggestedReminderMinutes = 60,
                    source = "Offline Rule Engine",
                )
            listOf("battery", "screen time", "watch", "alert when", "if ").any { it in lower } -> {
                val isScreen = "screen" in lower || "usage" in lower
                val trigger = if (isScreen) TriggerType.SCREEN_TIME_ABOVE else TriggerType.BATTERY_BELOW
                val threshold = if (isScreen) 180.0 else 20.0
                RouterPlanResult(
                    originalPrompt = prompt,
                    requestType = RequestType.WATCH,
                    capabilityLevel = CapabilityLevel.FULL,
                    title = if (isScreen) "Screen Time Watcher" else "Battery Level Watcher",
                    summary = "Creates a local automation rule checked automatically in the background.",
                    steps = listOf("Save watcher rule in Room", "Evaluate during periodic WorkManager sync", "Notify when threshold crosses"),
                    dataUsed = listOf(if (isScreen) "usage.screen_time" else "device.battery"),
                    permissionsNeeded = if (isScreen) listOf("PACKAGE_USAGE_STATS") else emptyList(),
                    requiresConfirmation = false,
                    suggestedTrigger = trigger,
                    suggestedThreshold = threshold,
                    source = "Offline Rule Engine",
                )
            }
            listOf("water", "drink", "log", "focus", "habit", "expense", "spend").any { it in lower } ->
                RouterPlanResult(
                    originalPrompt = prompt,
                    requestType = RequestType.LOG,
                    capabilityLevel = CapabilityLevel.FULL,
                    title = "Local Tracker Log",
                    summary = "Records an entry locally and updates your ring/chart widgets instantly.",
                    steps = listOf("Save manual log entry to Room", "Refresh Manual Entry connector cache", "Update Glance widgets"),
                    dataUsed = listOf(
                        when {
                            "focus" in lower -> "manual.focus"
                            "expense" in lower || "spend" in lower -> "manual.expense"
                            "habit" in lower -> "manual.habit"
                            else -> "manual.water"
                        }
                    ),
                    permissionsNeeded = emptyList(),
                    requiresConfirmation = false,
                    source = "Offline Rule Engine",
                )
            listOf("challenge", "plan", "project", "7-day", "goal").any { it in lower } ->
                RouterPlanResult(
                    originalPrompt = prompt,
                    requestType = RequestType.PROJECT,
                    capabilityLevel = CapabilityLevel.FULL,
                    title = prompt.take(36),
                    summary = "Tracks a multi-step local goal with checklists and completion evidence.",
                    steps = listOf("Define milestone checklist", "Track daily progress via widgets", "Review evidence and archive"),
                    dataUsed = listOf("manual.habit"),
                    permissionsNeeded = emptyList(),
                    requiresConfirmation = false,
                    source = "Offline Rule Engine",
                )
            else ->
                RouterPlanResult(
                    originalPrompt = prompt,
                    requestType = RequestType.SHOW,
                    capabilityLevel = CapabilityLevel.ASSISTED,
                    title = "Custom Widget Idea",
                    summary = "Open AI Widget Studio to turn this description into 3 validated Glance-ready designs.",
                    steps = listOf("Open AI Widget Studio", "Review 3 generated WidgetSpec layouts", "Save or pin to Home Screen"),
                    dataUsed = listOf("device.time", "device.battery"),
                    permissionsNeeded = emptyList(),
                    requiresConfirmation = false,
                    suggestedWidgetPrompt = prompt,
                    source = "Offline Rule Engine",
                )
        }
    }

    suspend fun approveAndCreateGoal(plan: RouterPlanResult): GoalEntity {
        val id = UUID.randomUUID().toString()
        val stepsJson = encodeSteps(plan.steps.map { GoalStep(text = it) })
        val status = when {
            plan.capabilityLevel == CapabilityLevel.UNSUPPORTED -> GoalStatus.BLOCKED
            plan.requestType == RequestType.REMIND -> GoalStatus.WAITING
            plan.requestType == RequestType.WATCH || plan.requestType == RequestType.AUTOMATE -> GoalStatus.RUNNING
            else -> GoalStatus.READY
        }

        val entity = GoalEntity(
            id = id,
            title = plan.title,
            prompt = plan.originalPrompt,
            requestType = plan.requestType.name,
            capabilityLevel = plan.capabilityLevel.name,
            status = status.name,
            summary = plan.summary,
            stepsJson = stepsJson,
            dataUsedCsv = plan.dataUsed.joinToString(","),
            permissionsCsv = plan.permissionsNeeded.joinToString(","),
            requiresApproval = plan.requiresConfirmation,
            nextStep = plan.steps.firstOrNull() ?: "Review details",
            evidence = "Approved by user · ${plan.source}",
        )
        repository.upsertGoal(entity)
        repository.logActivity("GOAL", "Created ${plan.requestType.label}: ${plan.title}", "Status: ${status.label} (${plan.capabilityLevel.label})")

        if (plan.requestType == RequestType.REMIND) {
            val mins = (plan.suggestedReminderMinutes ?: 60).coerceIn(1, 10_080)
            scheduler.scheduleReminder(
                goalId = id,
                title = plan.title,
                message = plan.summary.ifBlank { plan.originalPrompt },
                delayMinutes = mins.toLong(),
            )
        } else if (plan.requestType == RequestType.WATCH || plan.requestType == RequestType.AUTOMATE) {
            val trigger = plan.suggestedTrigger ?: TriggerType.BATTERY_BELOW
            val threshold = plan.suggestedThreshold ?: 20.0
            repository.upsertRule(
                AutomationRuleEntity(
                    id = UUID.randomUUID().toString(),
                    name = plan.title,
                    triggerType = trigger.name,
                    threshold = threshold,
                    conditionLabel = "${trigger.label}: ${threshold.toInt()}",
                    actionMessage = plan.summary.ifBlank { plan.originalPrompt },
                    isEnabled = true,
                )
            )
        }
        return entity
    }

    suspend fun toggleGoalStep(goalId: String, stepIndex: Int) {
        val goal = repository.getGoalById(goalId) ?: return
        val steps = decodeSteps(goal.stepsJson).toMutableList()
        if (stepIndex !in steps.indices) return
        val current = steps[stepIndex]
        val nextDone = !current.done
        steps[stepIndex] = current.copy(
            done = nextDone,
            evidence = if (nextDone) "Marked done at ${java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}" else "",
        )
        val allDone = steps.all { it.done }
        val nextPending = steps.firstOrNull { !it.done }?.text ?: "All steps complete"
        val newStatus = if (allDone) GoalStatus.DONE else GoalStatus.RUNNING
        repository.upsertGoal(
            goal.copy(
                stepsJson = encodeSteps(steps),
                status = newStatus.name,
                nextStep = nextPending,
                evidence = if (allDone) "Completed with ${steps.size}/${steps.size} verified steps" else "${steps.count { it.done }}/${steps.size} steps complete",
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun updateGoalStatus(goalId: String, status: GoalStatus) {
        val goal = repository.getGoalById(goalId) ?: return
        repository.upsertGoal(
            goal.copy(status = status.name, updatedAtMs = System.currentTimeMillis())
        )
        repository.logActivity("GOAL", "${goal.title} → ${status.label}", "Updated from Activity")
    }

    companion object {
        fun encodeSteps(steps: List<GoalStep>): String {
            val arr = JSONArray()
            steps.forEach { s ->
                arr.put(
                    JSONObject()
                        .put("text", s.text)
                        .put("done", s.done)
                        .put("evidence", s.evidence)
                )
            }
            return arr.toString()
        }

        fun decodeSteps(stepsJson: String): List<GoalStep> = runCatching {
            val arr = JSONArray(stepsJson)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        GoalStep(
                            text = o.optString("text", ""),
                            done = o.optBoolean("done", false),
                            evidence = o.optString("evidence", ""),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
