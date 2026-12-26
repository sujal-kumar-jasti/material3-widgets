package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.connectors.CompassSensorSample
import com.example.connectors.CompassTorchManager
import com.example.ui.theme.OutfitFontFamily
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassSensorsScreen(
    torchEnabled: Boolean,
    onToggleTorch: () -> Unit,
    onSyncHeadingToWidget: (Float, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val flow = remember(context) { CompassTorchManager.fullSensorFlow(context) }
    val sample by flow.collectAsState(initial = CompassSensorSample())
    val latestAzimuth by rememberUpdatedState(sample.azimuthDeg)
    val latestSyncCallback by rememberUpdatedState(onSyncHeadingToWidget)
    var lastSyncedAtMs by remember { mutableLongStateOf(0L) }
    var lastSyncedDeg by remember { mutableFloatStateOf(-999f) }

    LaunchedEffect(sample.azimuthDeg) {
        val now = System.currentTimeMillis()
        val delta = kotlin.math.abs(sample.azimuthDeg - lastSyncedDeg)
        val wrappedDelta = if (delta > 180f) 360f - delta else delta
        if (lastSyncedDeg < 0f || (now - lastSyncedAtMs >= 1800L && wrappedDelta >= 4f)) {
            lastSyncedAtMs = now
            lastSyncedDeg = sample.azimuthDeg
            onSyncHeadingToWidget(sample.azimuthDeg, true)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            latestSyncCallback(latestAzimuth, true)
        }
    }

    val cardinal = CompassTorchManager.cardinalDirection(sample.azimuthDeg)
    val accent = MaterialTheme.colorScheme.primary
    val bezel = MaterialTheme.colorScheme.inverseSurface
    val onBezel = MaterialTheme.colorScheme.inverseOnSurface

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Live Compass & Sensors", fontFamily = OutfitFontFamily) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("compass_back_button")) {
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
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${sample.azimuthDeg.toInt()}° $cardinal",
                            style = MaterialTheme.typography.displayMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                        )
                        Text(
                            "Live 60Hz magnetometer & rotation vector",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    Box(modifier = Modifier.size(276.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.minDimension / 2f - 8f
                            drawCircle(color = bezel, radius = r)
                            rotate(-sample.azimuthDeg, pivot = Offset(cx, cy)) {
                                for (i in 0 until 72) {
                                    val rad = Math.toRadians(i * 5.0)
                                    val major = i % 18 == 0
                                    val med = i % 6 == 0
                                    val rIn = r - when {
                                        major -> 28f
                                        med -> 18f
                                        else -> 10f
                                    }
                                    drawLine(
                                        color = if (i == 0) Color(0xFFFF6B6B) else onBezel.copy(alpha = if (major) 0.9f else 0.35f),
                                        start = Offset(cx + rIn * cos(rad).toFloat(), cy + rIn * sin(rad).toFloat()),
                                        end = Offset(cx + (r - 4f) * cos(rad).toFloat(), cy + (r - 4f) * sin(rad).toFloat()),
                                        strokeWidth = if (major) 5f else 2.2f,
                                        cap = StrokeCap.Round,
                                    )
                                }
                                drawLine(
                                    color = Color(0xFFFF6B6B),
                                    start = Offset(cx, cy),
                                    end = Offset(cx, cy - r * 0.62f),
                                    strokeWidth = 10f,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = onBezel.copy(alpha = 0.65f),
                                    start = Offset(cx, cy),
                                    end = Offset(cx, cy + r * 0.42f),
                                    strokeWidth = 8f,
                                    cap = StrokeCap.Round,
                                )
                            }
                            drawCircle(color = accent, radius = 14f, center = Offset(cx, cy))
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onToggleTorch,
                            modifier = Modifier.weight(1f).testTag("compass_torch_button"),
                        ) {
                            Icon(if (torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (torchEnabled) "Torch On" else "Torch Off")
                        }
                        FilledTonalButton(
                            onClick = { onSyncHeadingToWidget(sample.azimuthDeg, false) },
                            modifier = Modifier.weight(1f).testTag("compass_sync_widget_button"),
                        ) {
                            Text("Save to Widget")
                        }
                    }
                }

                // Spirit level & sensor readout
                item {
                    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(86.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = (sample.rollDeg / 45f).coerceIn(-1f, 1f) * (size.width * 0.34f)
                                    val dy = (sample.pitchDeg / 45f).coerceIn(-1f, 1f) * (size.height * 0.34f)
                                    drawCircle(color = accent.copy(alpha = 0.25f), radius = 18f, center = Offset(cx, cy))
                                    drawCircle(color = accent, radius = 13f, center = Offset(cx + dx, cy + dy))
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Spirit Level & Magnetometer", style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold))
                                Text("Pitch: ${String.format(Locale.US, "%.1f°", sample.pitchDeg)}  ·  Roll: ${String.format(Locale.US, "%.1f°", sample.rollDeg)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Magnetic field: ${String.format(Locale.US, "%.1f μT", sample.magneticMicroTesla)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}
