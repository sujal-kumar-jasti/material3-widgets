package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectors.WeatherDetailSnapshot
import com.example.core.model.BindingValue
import com.example.data.local.UserSettings
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.theme.OutfitFontFamily
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplitClockPreview(palette: PixelPalette, shapeId: String, modifier: Modifier = Modifier) {
    val hh = remember { SimpleDateFormat("HH", Locale.getDefault()).format(Date()) }
    val mm = remember { SimpleDateFormat("mm", Locale.getDefault()).format(Date()) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(hh, style = MaterialTheme.typography.displayMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.accent)
        Text(" | ", style = MaterialTheme.typography.headlineLarge.copy(fontFamily = OutfitFontFamily), color = palette.inkMuted)
        Text(mm, style = MaterialTheme.typography.displayMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
    }
}

@Composable
fun DayClockPillPreview(palette: PixelPalette, shapeId: String, modifier: Modifier = Modifier) {
    val day = remember { SimpleDateFormat("EEEE d", Locale.getDefault()).format(Date()) }
    val mon = remember { SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date()).uppercase() }
    val hh = remember { SimpleDateFormat("HH", Locale.getDefault()).format(Date()) }
    val mm = remember { SimpleDateFormat("mm", Locale.getDefault()).format(Date()) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(day, style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
            Text(mon, style = MaterialTheme.typography.labelSmall, color = palette.accent)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.clip(RoundedCornerShape(14.dp)).background(palette.accent).padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(hh, style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.surface)
            }
            Box(Modifier.clip(RoundedCornerShape(14.dp)).background(palette.surfaceAlt).padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(mm, style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
            }
        }
    }
}

@Composable
fun CalendarClockComboPreview(palette: PixelPalette, shapeId: String, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.weight(0.45f), contentAlignment = Alignment.Center) {
            ScallopedAnalogClockPreview(palette = palette, shapeId = "circle")
        }
        Column(modifier = Modifier.weight(0.55f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "${today.month.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).uppercase()} ${today.year}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                color = palette.accent,
            )
            val start = (today.dayOfMonth - 3).coerceAtLeast(1)
            repeat(3) { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    repeat(5) { col ->
                        val d = start + row * 5 + col
                        if (d <= today.lengthOfMonth()) {
                            val isNow = d == today.dayOfMonth
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (isNow) palette.accent else palette.surface.copy(alpha = 0f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    d.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (isNow) FontWeight.Bold else FontWeight.Normal),
                                    color = if (isNow) palette.surface else palette.ink,
                                )
                            }
                        } else Spacer(Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun WideWeatherPreview(palette: PixelPalette, settings: UserSettings, modifier: Modifier = Modifier) {
    val snap = remember(settings.weatherDetailJson) { WeatherDetailSnapshot.fromJsonString(settings.weatherDetailJson) }
    val city = if (settings.hasRawCoordsCityName) "Updating…" else settings.weatherCityName.substringBefore(',')
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(palette.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(city, style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.accent)
                Text(snap?.conditionLabel ?: settings.weatherConditionLabel, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            Text("${snap?.tempC ?: "—"}°", style = MaterialTheme.typography.displaySmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniStat("H/L", "${snap?.highC ?: "—"}/${snap?.lowC ?: "—"}°", palette)
            MiniStat("Feels", "${snap?.feelsLikeC ?: "—"}°", palette)
            MiniStat("Wind", "${snap?.windKmh ?: "—"} km/h", palette)
            MiniStat("Hum", "${snap?.humidityPct ?: "—"}%", palette)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, palette: PixelPalette) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.inkMuted)
        Text(value, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.ink)
    }
}

@Composable
fun UvDialPreview(palette: PixelPalette, settings: UserSettings, shapeId: String, modifier: Modifier = Modifier) {
    val snap = remember(settings.weatherDetailJson) { WeatherDetailSnapshot.fromJsonString(settings.weatherDetailJson) }
    val uv = snap?.uvIndex ?: 0.0
    val safe = OrganicShapePaths.safeAreaFor(shapeId)
    Box(
        modifier = modifier.aspectRatio(1f).clip(OrganicShapePaths.composeShapeFor(shapeId)).background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding((safe.horizontalInsetRatio * 70).dp)) {
            Text("UV index", style = MaterialTheme.typography.labelSmall, color = palette.inkMuted)
            Text(String.format(Locale.US, "%.0f", uv), style = MaterialTheme.typography.displaySmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
            Text(
                when { uv < 3 -> "Low"; uv < 6 -> "Moderate"; else -> "High" },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.accent,
            )
        }
    }
}

@Composable
fun SunArcPreview(palette: PixelPalette, settings: UserSettings, modifier: Modifier = Modifier) {
    val snap = remember(settings.weatherDetailJson) { WeatherDetailSnapshot.fromJsonString(settings.weatherDetailJson) }
    val sunrise = snap?.sunrise ?: "06:30"
    val sunset = snap?.sunset ?: "18:30"
    Row(
        modifier = modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(50)).background(palette.surface).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("↑ $sunrise", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.ink)
        Canvas(modifier = Modifier.weight(1f).height(44.dp).padding(horizontal = 10.dp)) {
            drawArc(palette.ink.copy(alpha = 0.2f), 190f, 160f, false, Offset(0f, 8f), Size(size.width, size.height * 1.8f), style = Stroke(6f, cap = StrokeCap.Round))
            val prog = if (snap?.isDay != false) 0.56f else 0.94f
            drawArc(palette.sunColor, 190f, 160f * prog, false, Offset(0f, 8f), Size(size.width, size.height * 1.8f), style = Stroke(7f, cap = StrokeCap.Round))
            val rad = Math.toRadians(190.0 + 160.0 * prog)
            drawCircle(palette.sunColor, 9f, Offset(size.width / 2f + (size.width / 2f) * cos(rad).toFloat(), 8f + size.height * 0.9f + size.height * 0.9f * sin(rad).toFloat()))
        }
        Text("↓ $sunset", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.ink)
    }
}

@Composable
fun DeviceRingsPreview(palette: PixelPalette, bindings: Map<String, BindingValue>, modifier: Modifier = Modifier) {
    val batt = bindings["device.battery"]?.numericValue?.toInt() ?: 80
    val storage = bindings["device.storage"]?.numericValue?.toInt() ?: 60
    val ram = bindings["device.ram"]?.numericValue?.toInt() ?: 52
    val bt = bindings["bluetooth.devices"]?.numericValue?.toInt()
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(palette.surface).padding(14.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        RingMini("Phone", "$batt%", batt / 100f, palette.accent, palette)
        RingMini("Buds", bt?.let { "$it%" } ?: "—", (bt ?: 0) / 100f, palette.accentSecondary, palette)
        RingMini("Disk", "${storage}%", storage / 100f, palette.accent, palette)
        RingMini("RAM", "${ram}%", ram / 100f, palette.accentSecondary, palette)
    }
}

@Composable
private fun RingMini(label: String, valText: String, ratio: Float, color: androidx.compose.ui.graphics.Color, palette: PixelPalette) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(palette.ink.copy(alpha = 0.14f), 135f, 270f, false, style = Stroke(8f, cap = StrokeCap.Round))
                drawArc(color, 135f, 270f * ratio.coerceIn(0.05f, 1f), false, style = Stroke(8f, cap = StrokeCap.Round))
            }
            Text(valText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = palette.ink)
        }
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = palette.inkMuted)
    }
}

@Composable
fun BatteryPillPreview(palette: PixelPalette, bindings: Map<String, BindingValue>, modifier: Modifier = Modifier) {
    val pct = bindings["device.battery"]?.numericValue?.toInt() ?: 80
    Row(
        modifier = modifier.height(62.dp).clip(RoundedCornerShape(50)).background(palette.surface).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Outlined.Bolt, contentDescription = null, tint = palette.accent)
        Text("$pct%", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
    }
}

@Composable
fun BatteryBlocksPreview(palette: PixelPalette, bindings: Map<String, BindingValue>, shapeId: String, modifier: Modifier = Modifier) {
    val pct = bindings["device.battery"]?.numericValue?.toInt() ?: 80
    val lit = ((pct / 100f) * 8).toInt().coerceIn(0, 8)
    Column(
        modifier = modifier.aspectRatio(1f).clip(OrganicShapePaths.composeShapeFor(shapeId)).background(palette.surface).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        repeat(2) { r ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(4) { c ->
                    val i = r * 4 + c
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(if (i % 3 == 0) CircleShape else RoundedCornerShape(6.dp))
                            .background(if (i < lit) (if (i % 2 == 0) palette.accent else palette.accentSecondary) else palette.surfaceAlt),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Text("$pct%", style = MaterialTheme.typography.headlineSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
    }
}

@Composable
fun SingleContactPreview(
    palette: PixelPalette,
    settings: UserSettings,
    shapeId: String,
    modifier: Modifier = Modifier,
) {
    val has = settings.pinnedContactName.isNotBlank()
    Column(
        modifier = modifier.aspectRatio(1f).clip(OrganicShapePaths.composeShapeFor(shapeId)).background(palette.surface).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(OrganicShapePaths.composeShapeFor(shapeId))
                .background(palette.accent),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                settings.pinnedContactInitials.ifBlank { "?" },
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                color = palette.surface,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (has) settings.pinnedContactName.substringBefore(' ') else "Pick Person",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = palette.ink,
            maxLines = 1,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.Call, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
            Icon(Icons.Outlined.Message, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
fun CalendarTearOffPreview(palette: PixelPalette, shapeId: String, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    Column(
        modifier = modifier.aspectRatio(1f).clip(OrganicShapePaths.composeShapeFor(shapeId)).background(palette.surface).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(today.month.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()).uppercase(), style = MaterialTheme.typography.labelLarge, color = palette.accent)
        Text(today.dayOfMonth.toString(), style = MaterialTheme.typography.displayLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = palette.ink)
    }
}

@Composable
fun CalendarThreeDayPreview(palette: PixelPalette, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    Row(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(palette.surface).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(3) { idx ->
            val d = today.plusDays(idx.toLong())
            val active = idx == 0
            Column(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(if (active) palette.accent else palette.surfaceAlt).padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(d.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.getDefault()), style = MaterialTheme.typography.labelSmall, color = if (active) palette.surface else palette.inkMuted)
                Text(d.dayOfMonth.toString(), style = MaterialTheme.typography.titleLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold), color = if (active) palette.surface else palette.ink)
            }
        }
    }
}

@Composable
fun RemindersListPreview(palette: PixelPalette, settings: UserSettings, onToggle: ((String) -> Unit)? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.aspectRatio(1f).clip(RoundedCornerShape(26.dp)).background(palette.surface).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text("REMINDERS", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accent)
        settings.reminders.take(3).forEach { r ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.surfaceAlt)
                    .clickable(enabled = onToggle != null) { onToggle?.invoke(r.id) }
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(if (r.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                Text(r.text, style = MaterialTheme.typography.labelSmall, color = if (r.done) palette.inkMuted else palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun DailyNotePreview(palette: PixelPalette, settings: UserSettings, shapeId: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.aspectRatio(1f).clip(OrganicShapePaths.composeShapeFor(shapeId)).background(palette.surface).padding(16.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text("DAILY NOTE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.accent)
        Spacer(Modifier.height(6.dp))
        Text(settings.dailyNoteText, style = MaterialTheme.typography.bodySmall, color = palette.ink, maxLines = 4, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun QuickTogglesPreview(palette: PixelPalette, settings: UserSettings, onToggleTorch: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(50)).background(palette.surface).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        Icon(Icons.Outlined.FlashlightOn, contentDescription = "Torch", tint = if (settings.torchEnabled) palette.sunColor else palette.ink, modifier = Modifier.clickable { onToggleTorch?.invoke() })
        Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = "DND", tint = palette.ink)
        Icon(Icons.Outlined.VolumeUp, contentDescription = "Sound", tint = palette.ink)
        Icon(Icons.Outlined.Alarm, contentDescription = "Alarm", tint = palette.accent)
    }
}

@Composable
fun PhotoFramePreview(palette: PixelPalette, settings: UserSettings, shapeId: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bmp = remember(settings.photoFrameUri) {
        settings.photoFrameUri?.let { raw ->
            runCatching { context.contentResolver.openInputStream(Uri.parse(raw))?.use { BitmapFactory.decodeStream(it) } }.getOrNull()
        }
    }
    Box(
        modifier = modifier.aspectRatio(1f).clip(OrganicShapePaths.composeShapeFor(shapeId)).background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(bmp.asImageBitmap(), contentDescription = "Photo frame", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = palette.accent)
                Text("Pick Photo", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
            }
        }
    }
}
