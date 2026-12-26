package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.connectors.BluetoothBatteryConnector
import com.example.connectors.DeviceStatsConnector
import com.example.data.local.UserSettings
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusBatteryScreen(
    settings: UserSettings,
    deviceConnector: DeviceStatsConnector,
    bluetoothConnector: BluetoothBatteryConnector,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSetPomodoroTarget: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(settings.timerRunning) {
        while (settings.timerRunning) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
    }
    val tel = remember(nowMs / 5000L) { deviceConnector.readTelemetry() }
    val gear = remember { bluetoothConnector.readConnectedGear() }

    val totalMs = settings.timerAccumulatedMs +
        if (settings.timerRunning && settings.timerStartedAtMs > 0L) (nowMs - settings.timerStartedAtMs).coerceAtLeast(0L) else 0L
    val mins = (totalMs / 60_000L).toInt()
    val secs = ((totalMs / 1000L) % 60L).toInt()
    val timeStr = String.format(Locale.US, "%02d:%02d", mins, secs)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Focus & Device Details", fontFamily = OutfitFontFamily) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("focus_battery_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().widthIn(max = 700.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Pomodoro & Focus Mode section
                item {
                    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("POMODORO · SESSION ${settings.pomodoroSessions}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            Text(timeStr, style = MaterialTheme.typography.displayLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 25, 45, 60).forEach { m ->
                                    FilterChip(
                                        selected = settings.pomodoroTargetMin == m,
                                        onClick = { onSetPomodoroTarget(m) },
                                        label = { Text("${m}m") },
                                        shape = RoundedCornerShape(50),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onToggleTimer, modifier = Modifier.testTag("pomo_screen_toggle")) {
                                    Icon(if (settings.timerRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (settings.timerRunning) "Pause" else "Start")
                                }
                                FilledTonalButton(onClick = onResetTimer) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset")
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS)) }
                                    },
                                ) {
                                    Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = "Do Not Disturb")
                                }
                            }
                        }
                    }
                }

                // Battery & Telemetry breakdown
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            StatBarRow(
                                icon = { Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = "Phone Battery",
                                value = "${tel.batteryPct}% · ${if (tel.isCharging) "Charging" else "Discharging"} · ${String.format(Locale.US, "%.0f°C", tel.tempC)}",
                                progress = tel.batteryPct / 100f,
                            )
                            StatBarRow(
                                icon = { Icon(Icons.Outlined.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = "Storage",
                                value = "${String.format(Locale.US, "%.1f", tel.storageFreeGb)} GB free of ${String.format(Locale.US, "%.0f", tel.storageTotalGb)} GB",
                                progress = tel.storageUsedPct / 100f,
                            )
                            StatBarRow(
                                icon = { Icon(Icons.Outlined.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                title = "Memory (RAM)",
                                value = "${String.format(Locale.US, "%.1f", tel.ramUsedGb)} GB used of ${String.format(Locale.US, "%.1f", tel.ramTotalGb)} GB",
                                progress = tel.ramUsedPct / 100f,
                            )
                        }
                    }
                }

                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("CONNECTED BLUETOOTH GEAR", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.primary)
                            if (gear.isEmpty()) {
                                Text("No Bluetooth earbuds or watch connected (or grant Bluetooth Connect in Settings).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                gear.forEach { d ->
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Outlined.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text(d.name, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Text(d.batteryPct?.let { "$it%" } ?: if (d.isConnected) "On" else "Paired", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBarRow(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
    progress: Float,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            icon()
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0.02f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
        )
    }
}
