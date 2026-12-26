package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.connectors.HealthConnectConnector
import com.example.core.model.BindingValue
import com.example.core.model.DataAvailability
import com.example.data.local.UserSettings
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepsAnalysisScreen(
    healthConnector: HealthConnectConnector,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    onUpdateGoal: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val stepsBinding = bindings["health.steps"]
    val sleepBinding = bindings["health.sleep"]
    val steps = stepsBinding?.numericValue?.toInt() ?: 0
    val goal = settings.stepsGoal.coerceAtLeast(1000)
    val progress = (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val distKm = steps * 0.00076
    val kcal = (steps * 0.04).toInt()
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Steps & Activity", fontFamily = OutfitFontFamily) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("steps_back_button")) {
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
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (stepsBinding?.availability == DataAvailability.NEEDS_PERMISSION) {
                    item {
                        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Connect Health Connect", style = MaterialTheme.typography.titleMedium, fontFamily = OutfitFontFamily)
                                Text("Grant read access to Steps & Sleep in Health Connect to keep your orbital ring live.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = { runCatching { context.startActivity(healthConnector.openHealthConnectSettingsIntent()) } }) {
                                    Text("Open Health Connect")
                                }
                            }
                        }
                    }
                }

                item {
                    Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                            val stroke = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(color = track, startAngle = 135f, sweepAngle = 270f, useCenter = false, topLeft = Offset.Zero, size = Size(size.width, size.height), style = stroke)
                            drawArc(color = primary, startAngle = 135f, sweepAngle = 270f * progress.coerceAtLeast(0.03f), useCenter = false, topLeft = Offset.Zero, size = Size(size.width, size.height), style = stroke)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.DirectionsWalk, contentDescription = null, tint = primary, modifier = Modifier.size(28.dp))
                            Text(String.format(Locale.US, "%,d", steps), style = MaterialTheme.typography.displaySmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold))
                            Text("${(progress * 100).toInt()}% of ${String.format(Locale.US, "%,d", goal)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricTile("Distance", String.format(Locale.US, "%.2f km", distKm), Modifier.weight(1f))
                        MetricTile("Est. Energy", "$kcal kcal", Modifier.weight(1f))
                    }
                }

                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Outlined.Nightlight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Last Night's Sleep", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(sleepBinding?.displayValue ?: "No sleep logged", style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                item {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Daily Step Goal", style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5000, 8000, 10000, 12000).forEach { target ->
                                FilterChip(
                                    selected = goal == target,
                                    onClick = { onUpdateGoal(target) },
                                    label = { Text("${target / 1000}K") },
                                    shape = RoundedCornerShape(50),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold))
        }
    }
}
