package com.example.engine

import com.example.core.model.BindingValue
import com.example.core.model.DataAvailability
import com.example.core.model.TriggerType
import com.example.data.local.AppRepository
import com.example.data.local.AutomationRuleEntity

class AutomationEngine(
    private val repository: AppRepository,
    private val notifier: NotificationHelper,
) {
    /**
     * Evaluates all enabled WHEN/IF/THEN rules against latest connector bindings.
     * Enforces cooldown so repeated background syncs never spam duplicate alerts.
     */
    suspend fun evaluateAll(bindings: Map<String, BindingValue>): Int {
        val rules = repository.getEnabledRules()
        val now = System.currentTimeMillis()
        val cooldownMs = 60 * 60 * 1000L // 1 hour cooldown per rule
        var fired = 0

        rules.forEach { rule ->
            val last = rule.lastTriggeredMs ?: 0L
            if (now - last < cooldownMs && rule.triggerType != TriggerType.MANUAL.name) return@forEach

            val trigger = TriggerType.fromWire(rule.triggerType)
            val shouldFire = when (trigger) {
                TriggerType.BATTERY_BELOW -> {
                    val b = bindings["device.battery"]
                    b?.availability == DataAvailability.READY && (b.numericValue ?: 100.0) <= rule.threshold
                }
                TriggerType.SCREEN_TIME_ABOVE -> {
                    val s = bindings["usage.screen_time"]
                    s?.availability == DataAvailability.READY && (s.numericValue ?: 0.0) >= rule.threshold
                }
                TriggerType.WEATHER_TEMP_BELOW -> {
                    val w = bindings["weather.temperature"]
                    w?.availability == DataAvailability.READY && (w.numericValue ?: 99.0) <= rule.threshold
                }
                TriggerType.STEPS_REACHED -> {
                    val h = bindings["health.steps"]
                    h?.availability == DataAvailability.READY && (h.numericValue ?: 0.0) >= rule.threshold
                }
                TriggerType.SCHEDULED_DAILY -> false
                TriggerType.MANUAL -> false
            }

            if (shouldFire) {
                fireRule(rule)
                fired++
            }
        }
        return fired
    }

    suspend fun fireRule(rule: AutomationRuleEntity) {
        notifier.showAlertNotification(
            id = rule.id.hashCode(),
            title = rule.name,
            message = rule.actionMessage,
        )
        repository.upsertRule(
            rule.copy(
                lastTriggeredMs = System.currentTimeMillis(),
                triggerCount = rule.triggerCount + 1,
            )
        )
        repository.logActivity("RULE", "Triggered: ${rule.name}", rule.actionMessage)
    }
}
