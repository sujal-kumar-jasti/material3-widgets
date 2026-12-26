package com.example.connectors

import com.example.core.model.BindingValue
import com.example.core.model.ConnectorStatus
import com.example.core.model.DataAvailability
import com.example.data.local.AppRepository
import java.util.Locale

class ManualEntryConnector(private val repository: AppRepository) : Connector {
    override val id = "manual"
    override val name = "Manual Entry & Logs"
    override val supportedBindings = setOf(
        "manual.water",
        "manual.focus",
        "manual.habit",
        "manual.expense",
        "manual.countdown",
    )

    override suspend fun checkAvailability(): ConnectorStatus = ConnectorStatus(
        id = id,
        name = name,
        description = "Local counters for water, focus sessions, habits, daily spend, and milestones.",
        availability = DataAvailability.READY,
        permissionSummary = "No permissions required",
        whatLeavesDevice = "Nothing leaves your phone",
        lastUpdatedMs = System.currentTimeMillis(),
        statusDetail = "Always works offline in Room",
        playPolicyNote = "Zero-permission local storage.",
    )

    override suspend fun readAll(): List<BindingValue> {
        val now = System.currentTimeMillis()
        val settings = repository.preferences.current()

        val waterToday = repository.getTodaySum("manual.water")
        val focusToday = repository.getTodaySum("manual.focus")
        val habitToday = repository.getTodaySum("manual.habit")
        val expenseToday = repository.getTodaySum("manual.expense")

        val waterLogs = repository.getRecentManualLogs("manual.water", 7)
        val habitLogs = repository.getRecentManualLogs("manual.habit", 7)
        val waterTrend = buildDailyBuckets(waterLogs.map { it.timestampMs to it.amount })

        val habitItems = if (habitLogs.isEmpty()) {
            listOf("Tap +1 to check off today's first habit")
        } else {
            habitLogs.take(4).map { "✓ ${it.label}" }
        }

        val startOfToday = AppRepository.startOfTodayMs()
        val daysLeft = settings.countdownTargetDaysOffset.coerceAtLeast(0)
        val dayOfWeek = ((startOfToday / 86_400_000L) % 7).toInt()
        val dynamicCountdown = ((5 - dayOfWeek + 7) % 7).let { if (it == 0) daysLeft else it }

        return listOf(
            BindingValue(
                bind = "manual.water",
                displayValue = "${waterToday.toInt()} ml",
                numericValue = waterToday,
                goalValue = settings.waterGoalMl.toDouble(),
                secondaryText = "Goal ${settings.waterGoalMl} ml",
                trendPoints = waterTrend,
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "manual.focus",
                displayValue = "${focusToday.toInt()} min",
                numericValue = focusToday,
                goalValue = 120.0,
                secondaryText = "Goal 120 min",
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "manual.habit",
                displayValue = "${habitToday.toInt()} done",
                numericValue = habitToday,
                goalValue = 5.0,
                secondaryText = "Daily checklist",
                listItems = habitItems,
                updatedAtMs = now,
            ),
            BindingValue(
                bind = "manual.expense",
                displayValue = "$${String.format(Locale.US, "%.2f", expenseToday)}",
                numericValue = expenseToday,
                goalValue = 50.0,
                secondaryText = "Manual local ledger",
                updatedAtMs = now,
                isMaskedSensitive = true,
            ),
            BindingValue(
                bind = "manual.countdown",
                displayValue = "$dynamicCountdown days",
                numericValue = dynamicCountdown.toDouble(),
                goalValue = 7.0,
                secondaryText = settings.countdownTitle,
                updatedAtMs = now,
            ),
        )
    }

    override suspend fun act(action: String, params: Map<String, String>): Result<String> {
        return when (action) {
            "log_water" -> {
                val ml = params["amount"]?.toDoubleOrNull() ?: 250.0
                repository.addManualLog("manual.water", ml, "Water (${ml.toInt()} ml)")
                Result.success("Logged +${ml.toInt()} ml water")
            }
            "log_focus" -> {
                val min = params["amount"]?.toDoubleOrNull() ?: 25.0
                repository.addManualLog("manual.focus", min, "Focus session (${min.toInt()} min)")
                Result.success("Logged +${min.toInt()} min focus")
            }
            "log_habit" -> {
                val label = params["label"]?.ifBlank { "Habit check-in" } ?: "Habit check-in"
                repository.addManualLog("manual.habit", 1.0, label)
                Result.success("Checked off $label")
            }
            "log_expense" -> {
                val amt = params["amount"]?.toDoubleOrNull() ?: 0.0
                val label = params["label"]?.ifBlank { "Expense" } ?: "Expense"
                if (amt <= 0.0) return Result.failure(IllegalArgumentException("Enter an amount > 0"))
                repository.addManualLog("manual.expense", amt, label)
                Result.success("Logged $${String.format(Locale.US, "%.2f", amt)}")
            }
            else -> Result.failure(UnsupportedOperationException("Unknown manual action '$action'"))
        }
    }

    private fun buildDailyBuckets(entries: List<Pair<Long, Double>>): List<Float> {
        val todayStart = AppRepository.startOfTodayMs()
        val buckets = MutableList(7) { 0f }
        entries.forEach { (ts, amount) ->
            val diffDays = ((todayStart - (ts - (ts % 86_400_000L))) / 86_400_000L).toInt()
            val idx = (6 - diffDays)
            if (idx in 0..6) {
                buckets[idx] += amount.toFloat()
            }
        }
        return buckets
    }
}
