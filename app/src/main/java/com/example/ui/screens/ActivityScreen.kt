package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.core.model.CapabilityLevel
import com.example.core.model.GoalStatus
import com.example.core.model.TriggerType
import com.example.data.local.ActivityEventEntity
import com.example.data.local.AutomationRuleEntity
import com.example.data.local.GoalEntity
import com.example.engine.GoalEngine
import com.example.ui.components.CapabilityBadge
import com.example.ui.components.PillTag
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.OutfitFontFamily

@Composable
fun ActivityScreen(
    goals: List<GoalEntity>,
    rules: List<AutomationRuleEntity>,
    events: List<ActivityEventEntity>,
    onToggleGoalStep: (String, Int) -> Unit,
    onUpdateGoalStatus: (String, GoalStatus) -> Unit,
    onDeleteGoal: (String) -> Unit,
    onCreateRule: (String, TriggerType, Double, String) -> Unit,
    onToggleRule: (AutomationRuleEntity) -> Unit,
    onTriggerRule: (AutomationRuleEntity) -> Unit,
    onDeleteRule: (String) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showNewRuleDialog by remember { mutableStateOf(false) }
    val tabs = listOf("Goals", "Automations", "Logs")

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Activity Hub", style = MaterialTheme.typography.headlineLarge.copy(fontFamily = OutfitFontFamily))
                    Text(
                        text = "Track multi-step goals, WHEN/IF/THEN watchers, and every local sync event.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(idx, tabs.size),
                            onClick = { selectedTab = idx },
                            selected = selectedTab == idx,
                            modifier = Modifier.testTag("activity_tab_${label.lowercase()}"),
                        ) { Text(label) }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (goals.isEmpty()) {
                        item { OpenEmptyState("No goals yet", "Ask anything in the Home bar to build a tracked plan.") }
                    } else {
                        items(goals, key = { it.id }) { goal ->
                            GoalOpenRow(
                                goal = goal,
                                onToggleStep = { idx -> onToggleGoalStep(goal.id, idx) },
                                onTogglePause = {
                                    val next = if (goal.status == GoalStatus.WAITING.name) GoalStatus.RUNNING else GoalStatus.WAITING
                                    onUpdateGoalStatus(goal.id, next)
                                },
                                onDelete = { onDeleteGoal(goal.id) },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }

                1 -> {
                    if (rules.isEmpty()) {
                        item { OpenEmptyState("No automations yet", "Tap + to monitor battery, screen time, weather, or steps.") }
                    } else {
                        items(rules, key = { it.id }) { rule ->
                            RuleOpenRow(
                                rule = rule,
                                onToggle = { onToggleRule(rule) },
                                onTriggerNow = { onTriggerRule(rule) },
                                onDelete = { onDeleteRule(rule.id) },
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }

                2 -> {
                    if (events.isEmpty()) {
                        item { OpenEmptyState("No activity logged", "Refreshes, AI calls, and rule triggers appear here.") }
                    } else {
                        items(events, key = { it.id }) { ev ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PillTag(text = ev.category)
                                    Text(
                                        text = formatRelativeTime(ev.timestampMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(ev.title, style = MaterialTheme.typography.titleSmall)
                                if (ev.detail.isNotBlank()) {
                                    Text(ev.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }

        if (selectedTab == 1) {
            FloatingActionButton(
                onClick = { showNewRuleDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_automation_fab"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add automation rule")
            }
        }
    }

    if (showNewRuleDialog) {
        NewAutomationDialog(
            onDismiss = { showNewRuleDialog = false },
            onSave = { name, trigger, threshold, msg ->
                onCreateRule(name, trigger, threshold, msg)
                showNewRuleDialog = false
            },
        )
    }
}

@Composable
private fun GoalOpenRow(
    goal: GoalEntity,
    onToggleStep: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDelete: () -> Unit,
) {
    val steps = remember(goal.stepsJson) { GoalEngine.decodeSteps(goal.stepsJson) }
    val level = remember(goal.capabilityLevel) { CapabilityLevel.fromWire(goal.capabilityLevel) }
    val isPaused = goal.status == GoalStatus.WAITING.name

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PillTag(text = goal.requestType)
                CapabilityBadge(level = level)
            }
            Text(goal.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Text(goal.title, style = MaterialTheme.typography.titleMedium)
        Text(goal.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        steps.forEachIndexed { idx, step ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleStep(idx) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (step.done) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = if (step.done) "Step completed" else "Mark step complete",
                    tint = if (step.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.text,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (step.done) TextDecoration.LineThrough else TextDecoration.None,
                    )
                    if (step.evidence.isNotBlank()) {
                        Text(step.evidence, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Updated ${formatRelativeTime(goal.updatedAtMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row {
                IconButton(onClick = onTogglePause) {
                    Icon(
                        imageVector = if (isPaused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = if (isPaused) "Resume goal" else "Pause goal",
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete goal")
                }
            }
        }
    }
}

@Composable
private fun RuleOpenRow(
    rule: AutomationRuleEntity,
    onToggle: () -> Unit,
    onTriggerNow: () -> Unit,
    onDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(rule.name, style = MaterialTheme.typography.titleMedium)
                Text("WHEN ${rule.conditionLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Switch(checked = rule.isEnabled, onCheckedChange = { onToggle() })
        }
        Text("THEN notify: ${rule.actionMessage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (rule.triggerCount > 0) "Ran ${rule.triggerCount}× · Last ${formatRelativeTime(rule.lastTriggeredMs)}" else "Not triggered yet",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row {
                TextButton(onClick = onTriggerNow) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Run now")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete automation")
                }
            }
        }
    }
}

@Composable
private fun NewAutomationDialog(
    onDismiss: () -> Unit,
    onSave: (String, TriggerType, Double, String) -> Unit,
) {
    var name by remember { mutableStateOf("Steps Celebration") }
    var trigger by remember { mutableStateOf(TriggerType.STEPS_REACHED) }
    var thresholdText by remember { mutableStateOf("8000") }
    var message by remember { mutableStateOf("You hit your daily step goal!") }

    val triggers = listOf(
        TriggerType.BATTERY_BELOW,
        TriggerType.SCREEN_TIME_ABOVE,
        TriggerType.WEATHER_TEMP_BELOW,
        TriggerType.STEPS_REACHED,
        TriggerType.MANUAL,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Automation Rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Rule name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(triggers) { t ->
                        FilterChip(
                            selected = trigger == t,
                            onClick = {
                                trigger = t
                                thresholdText = when (t) {
                                    TriggerType.BATTERY_BELOW -> "20"
                                    TriggerType.SCREEN_TIME_ABOVE -> "180"
                                    TriggerType.WEATHER_TEMP_BELOW -> "10"
                                    TriggerType.STEPS_REACHED -> "8000"
                                    else -> "0"
                                }
                            },
                            label = { Text(t.label) },
                        )
                    }
                }
                if (trigger != TriggerType.MANUAL) {
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it },
                        label = { Text("Threshold value") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Notification message") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, trigger, thresholdText.toDoubleOrNull() ?: 20.0, message) }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun OpenEmptyState(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
