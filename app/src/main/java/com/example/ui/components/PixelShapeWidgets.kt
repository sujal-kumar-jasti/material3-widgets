package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Message
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.connectors.QuickContact
import com.example.core.model.BindingValue
import com.example.data.local.UserSettings
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.WidgetShapeStyle
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

data class PixelShowcaseItem(
    val glanceKind: String,
    val title: String,
    val gridSize: String,
    val category: String,
    val description: String,
    val permissionHint: String? = null,
)

object PixelWidgetCatalog {
    val all: List<PixelShowcaseItem> = listOf(
        PixelShowcaseItem(
            glanceKind = "scallop_clock",
            title = "Analog Clock",
            gridSize = "2 × 2",
            category = "Clock",
            description = "Expressive analog clock with date label, capsule hands, and pulsing second dot.",
        ),
        PixelShowcaseItem(
            glanceKind = "pebble_weather",
            title = "Live Weather",
            gridSize = "2 × 2",
            category = "Weather",
            description = "Auto-updates with your city name, real weather condition icon, and one-tap refresh.",
        ),
        PixelShowcaseItem(
            glanceKind = "stacked_clock",
            title = "Stacked Clock",
            gridSize = "2 × 2",
            category = "Clock",
            description = "Bold vertical digital clock styled with any of the 12 organic Material shapes.",
        ),
        PixelShowcaseItem(
            glanceKind = "clover_capture",
            title = "Quick Hub",
            gridSize = "3 × 2",
            category = "Routine",
            description = "One-tap Water, Focus, and Habit capture hub that updates your live logs immediately.",
        ),
        PixelShowcaseItem(
            glanceKind = "focus_timer",
            title = "Focus Timer",
            gridSize = "3 × 2",
            category = "Focus",
            description = "Orbital focus stopwatch ring with live Start, Pause, and Reset pill controls.",
        ),
        PixelShowcaseItem(
            glanceKind = "world_clock",
            title = "World Clock",
            gridSize = "4 × 2",
            category = "Clock",
            description = "Side-by-side local and global city tiles matching your selected shape and wallpaper.",
        ),
        PixelShowcaseItem(
            glanceKind = "dot_matrix",
            title = "Dot-Matrix Streak",
            gridSize = "2 × 2",
            category = "Device",
            description = "Expressive dot grid showing daily hydration & habit streak alongside battery level.",
        ),
        PixelShowcaseItem(
            glanceKind = "people_contacts",
            title = "People & Messages",
            gridSize = "4 × 2",
            category = "People",
            description = "Starred contacts with instant Call and SMS composer shortcuts (Play-policy safe).",
            permissionHint = "Contacts",
        ),
        PixelShowcaseItem(
            glanceKind = "now_playing",
            title = "Now Playing",
            gridSize = "4 × 2",
            category = "Media",
            description = "Universal live media pill with Play/Pause, Next, and Previous track controls.",
            permissionHint = "Notif Access",
        ),
        PixelShowcaseItem(
            glanceKind = "steps_ring",
            title = "Steps Orbital Ring",
            gridSize = "2 × 2",
            category = "Health",
            description = "Arc progress ring linked directly to Health Connect daily steps.",
            permissionHint = "Health",
        ),
        PixelShowcaseItem(
            glanceKind = "calendar_countdown",
            title = "Next Event",
            gridSize = "2 × 2",
            category = "Daily",
            description = "Arch countdown showing your next calendar event right on the wallpaper.",
            permissionHint = "Calendar",
        ),
        PixelShowcaseItem(
            glanceKind = "screen_bubble",
            title = "Screen Time Bubble",
            gridSize = "2 × 2",
            category = "Health",
            description = "Animated liquid wave bubble tracking today's screen time balance.",
            permissionHint = "Usage Access",
        ),
        PixelShowcaseItem(
            glanceKind = "battery_bubble",
            title = "Battery & Gear",
            gridSize = "2 × 2",
            category = "Utility",
            description = "Liquid battery orb showing phone charge plus connected Bluetooth earbuds/watch.",
            permissionHint = "Bluetooth",
        ),
        PixelShowcaseItem(
            glanceKind = "daily_quote",
            title = "Daily Quote",
            gridSize = "4 × 2",
            category = "Daily",
            description = "Offline uplifting note and focus affirmation — tap to shuffle anytime.",
        ),
        PixelShowcaseItem(
            glanceKind = "compass_tools",
            title = "Compass & Torch",
            gridSize = "2 × 2",
            category = "Utility",
            description = "Dark-bezel compass with one-shot heading refresh, torch toggle & live 60Hz view.",
        ),
        PixelShowcaseItem(
            glanceKind = "split_clock",
            title = "Split Pill Clock",
            gridSize = "3 × 1",
            category = "Clock",
            description = "Live ticking native TextClock with split hours, minutes & seconds.",
        ),
        PixelShowcaseItem(
            glanceKind = "day_clock_pill",
            title = "Day & Time Pill",
            gridSize = "4 × 1",
            category = "Clock",
            description = "Stadium pill showing live day name paired with ticking hour & minute badges.",
        ),
        PixelShowcaseItem(
            glanceKind = "calendar_clock_combo",
            title = "Month & Analog Clock",
            gridSize = "4 × 2",
            category = "Daily",
            description = "Live ticking AnalogClock paired beside this month's calendar grid & event dots.",
            permissionHint = "Calendar",
        ),
        PixelShowcaseItem(
            glanceKind = "wide_weather",
            title = "Wide Weather Strip",
            gridSize = "4 × 2",
            category = "Weather",
            description = "Multi-metric strip with High/Low, Feels Like, Wind, and Humidity.",
        ),
        PixelShowcaseItem(
            glanceKind = "uv_dial",
            title = "UV Index Dial",
            gridSize = "2 × 2",
            category = "Weather",
            description = "Scalloped UV level dial with risk indicator dots.",
        ),
        PixelShowcaseItem(
            glanceKind = "sun_arc",
            title = "Sunrise & Sunset",
            gridSize = "4 × 1",
            category = "Weather",
            description = "Live sun progress arc between today's sunrise and sunset.",
        ),
        PixelShowcaseItem(
            glanceKind = "device_rings",
            title = "Device Stats 4-Ring",
            gridSize = "4 × 2",
            category = "Utility",
            description = "Four live arc rings for Phone, Buds, Storage GB, and RAM GB.",
        ),
        PixelShowcaseItem(
            glanceKind = "battery_pill",
            title = "Battery Pill",
            gridSize = "2 × 1",
            category = "Utility",
            description = "Compact horizontal battery pill with charging bolt & temperature.",
        ),
        PixelShowcaseItem(
            glanceKind = "battery_blocks",
            title = "Battery Blocks",
            gridSize = "2 × 2",
            category = "Utility",
            description = "Expressive geometric M3 block battery indicator.",
        ),
        PixelShowcaseItem(
            glanceKind = "single_contact",
            title = "Single Contact",
            gridSize = "2 × 2",
            category = "People",
            description = "Pick any individual person for instant Call & SMS from your home screen.",
            permissionHint = "Contacts",
        ),
        PixelShowcaseItem(
            glanceKind = "calendar_tearoff",
            title = "Tear-Off Day",
            gridSize = "2 × 2",
            category = "Daily",
            description = "Bold calendar tear-off dome card displaying today's month and day.",
        ),
        PixelShowcaseItem(
            glanceKind = "calendar_three_day",
            title = "3-Day Strip",
            gridSize = "4 × 1",
            category = "Daily",
            description = "Horizontal 3-day outlook with live event count badges.",
            permissionHint = "Calendar",
        ),
        PixelShowcaseItem(
            glanceKind = "reminders_list",
            title = "Reminders Checklist",
            gridSize = "2 × 2",
            category = "Focus",
            description = "Interactive check-off tasks synced directly on your home screen.",
        ),
        PixelShowcaseItem(
            glanceKind = "daily_note",
            title = "Daily Note",
            gridSize = "2 × 2",
            category = "Daily",
            description = "Editable quick note card inside any organic silhouette.",
        ),
        PixelShowcaseItem(
            glanceKind = "quick_toggles",
            title = "Quick Toggles",
            gridSize = "4 × 1",
            category = "Utility",
            description = "One-tap Torch, Do Not Disturb, Sound settings & live sync pill.",
        ),
        PixelShowcaseItem(
            glanceKind = "photo_frame",
            title = "Photo Frame",
            gridSize = "2 × 2",
            category = "Daily",
            description = "Display any photo in an organic frame via zero-permission Photo Picker.",
        ),
    )

    val categories: List<String> = listOf("All", "Clock", "Weather", "Media", "Health", "Focus", "Daily", "Utility", "People")
}

@Composable
fun ShapeSelectorRow(
    selectedShapeId: String,
    palette: PixelPalette,
    onSelectShape: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(WidgetShapeStyle.entries, key = { it.id }) { style ->
            val isSelected = selectedShapeId.equals(style.id, ignoreCase = true)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onSelectShape(style.id) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("shape_chip_${style.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(OrganicShapePaths.composeShapeFor(style.id))
                        .background(if (isSelected) palette.accent else palette.surfaceAlt),
                )
                Text(
                    text = style.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun PaletteSelectorRow(
    selectedPaletteId: String,
    onSelectPalette: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(com.example.ui.shapes.PixelPalettes.all, key = { it.id }) { p ->
            val isSelected = selectedPaletteId.equals(p.id, ignoreCase = true)
            val swatch = remember(p.id, context) { com.example.ui.shapes.PixelPalettes.resolve(p.id, context) }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerLow
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(16.dp),
                    )
                    .clickable { onSelectPalette(p.id) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("widget_color_chip_${p.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(swatch.surface)
                        .border(2.5.dp, swatch.accent, CircleShape),
                )
                Text(
                    text = if (p.id == "system") "Wallpaper" else p.label.substringAfter(' '),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun weatherIconForCode(code: Int, isDay: Boolean = true): ImageVector = when (code) {
    0 -> if (isDay) Icons.Outlined.WbSunny else Icons.Outlined.DarkMode
    1, 2 -> if (isDay) Icons.Outlined.WbCloudy else Icons.Outlined.NightsStay
    3 -> Icons.Outlined.Cloud
    45, 48 -> Icons.Outlined.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Outlined.Grain
    71, 73, 75 -> Icons.Outlined.AcUnit
    95, 96, 99 -> Icons.Outlined.Thunderstorm
    else -> if (isDay) Icons.Outlined.WbCloudy else Icons.Outlined.NightsStay
}

@Composable
fun PixelWidgetPreview(
    glanceKind: String,
    palette: PixelPalette,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    contacts: List<QuickContact>,
    modifier: Modifier = Modifier,
    shapeOverride: String? = null,
    nowPlaying: com.example.connectors.NowPlayingSnapshot = com.example.connectors.NowPlayingSnapshot(),
    onQuickLog: ((String, Double, String) -> Unit)? = null,
    onToggleTimer: (() -> Unit)? = null,
    onResetTimer: (() -> Unit)? = null,
    onRefreshWeather: (() -> Unit)? = null,
    onMediaAction: ((String) -> Unit)? = null,
    onToggleTorch: (() -> Unit)? = null,
    onShuffleQuote: (() -> Unit)? = null,
    onCallContact: ((QuickContact) -> Unit)? = null,
    onSmsContact: ((QuickContact) -> Unit)? = null,
) {
    val activeShape = shapeOverride ?: settings.shapeForWidget(glanceKind)
    when (glanceKind) {
        "scallop_clock" -> ScallopedAnalogClockPreview(palette, modifier, shapeId = activeShape)
        "stacked_clock" -> StackedPillClockPreview(palette, modifier, shapeId = activeShape)
        "pebble_weather" -> PebbleWeatherPreview(palette, bindings, settings, modifier, shapeId = activeShape, onRefreshWeather = onRefreshWeather)
        "clover_capture" -> CloverCapturePreview(palette, modifier, shapeId = activeShape, onQuickLog = onQuickLog)
        "focus_timer" -> FocusTimerPreview(palette, settings, modifier, shapeId = activeShape, onToggleTimer = onToggleTimer, onResetTimer = onResetTimer)
        "world_clock" -> WorldClockPreview(palette, settings, modifier, shapeId = activeShape)
        "dot_matrix" -> DotMatrixPreview(palette, bindings, settings, modifier, shapeId = activeShape)
        "people_contacts" -> PeopleContactsPreview(palette, contacts, modifier, shapeId = activeShape, onCallContact = onCallContact, onSmsContact = onSmsContact)
        "now_playing" -> NowPlayingPreview(palette, nowPlaying, modifier, shapeId = activeShape, onMediaAction = onMediaAction)
        "steps_ring" -> StepsRingPreview(palette, bindings, settings, modifier, shapeId = activeShape)
        "calendar_countdown" -> CalendarCountdownPreview(palette, bindings, modifier, shapeId = activeShape)
        "screen_bubble" -> {
            val mins = (bindings["usage.screen_time"]?.numericValue ?: 0.0).toInt()
            val label = if (mins > 0) "${mins / 60}h ${mins % 60}m" else "0m"
            LiquidBubblePreview(
                palette = palette,
                label = "Screen",
                valueText = label,
                subText = "Today's focus",
                fillFraction = (mins / 240f).coerceIn(0.10f, 0.94f),
                liquidColor = palette.accentSecondary,
                modifier = modifier,
                shapeId = activeShape,
            )
        }
        "battery_bubble" -> {
            val pct = (bindings["device.battery"]?.numericValue ?: 84.0).toInt()
            val gear = bindings["bluetooth.devices"]?.secondaryText?.takeIf { it.isNotBlank() && it != "Allow Bluetooth Connect" } ?: "Phone charge"
            LiquidBubblePreview(
                palette = palette,
                label = "Battery",
                valueText = "$pct%",
                subText = gear,
                fillFraction = (pct / 100f).coerceIn(0.10f, 0.95f),
                liquidColor = palette.accent,
                modifier = modifier,
                shapeId = activeShape,
            )
        }
        "daily_quote" -> DailyQuotePreview(palette, settings, modifier, shapeId = activeShape, onShuffleQuote = onShuffleQuote)
        "compass_tools" -> CompassToolsPreview(palette, settings, modifier, shapeId = activeShape, onToggleTorch = onToggleTorch)
        "split_clock" -> SplitClockPreview(palette, activeShape, modifier)
        "day_clock_pill" -> DayClockPillPreview(palette, activeShape, modifier)
        "calendar_clock_combo" -> CalendarClockComboPreview(palette, activeShape, modifier)
        "wide_weather" -> WideWeatherPreview(palette, settings, modifier)
        "uv_dial" -> UvDialPreview(palette, settings, activeShape, modifier)
        "sun_arc" -> SunArcPreview(palette, settings, modifier)
        "device_rings" -> DeviceRingsPreview(palette, bindings, modifier)
        "battery_pill" -> BatteryPillPreview(palette, bindings, modifier)
        "battery_blocks" -> BatteryBlocksPreview(palette, bindings, activeShape, modifier)
        "single_contact" -> SingleContactPreview(palette, settings, activeShape, modifier)
        "calendar_tearoff" -> CalendarTearOffPreview(palette, activeShape, modifier)
        "calendar_three_day" -> CalendarThreeDayPreview(palette, modifier)
        "reminders_list" -> RemindersListPreview(palette, settings, modifier = modifier)
        "daily_note" -> DailyNotePreview(palette, settings, activeShape, modifier)
        "quick_toggles" -> QuickTogglesPreview(palette, settings, onToggleTorch = onToggleTorch, modifier = modifier)
        "photo_frame" -> PhotoFramePreview(palette, settings, activeShape, modifier)
        else -> ScallopedAnalogClockPreview(palette, modifier, shapeId = activeShape)
    }
}

@Composable
fun ScallopedAnalogClockPreview(
    palette: PixelPalette,
    modifier: Modifier = Modifier,
    shapeId: String = "scallop",
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val dateLabel = remember(nowMs / 60_000L) {
        SimpleDateFormat("EEE d", Locale.getDefault()).format(Date(nowMs))
    }
    val hour = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)

    val secAngleDeg = second * 6.0 - 90.0
    val context = androidx.compose.ui.platform.LocalContext.current
    val dateTypeface = remember(context) {
        runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, com.example.R.font.outfit) }.getOrNull()
            ?: android.graphics.Typeface.DEFAULT_BOLD
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(size.width, size.height) * 0.42f

            val hourAngle = Math.toRadians((hour + minute / 60.0) * 30.0 - 90.0)
            drawLine(
                color = palette.accent,
                start = Offset(cx, cy),
                end = Offset(
                    cx + (r * 0.46f * cos(hourAngle)).toFloat(),
                    cy + (r * 0.46f * sin(hourAngle)).toFloat(),
                ),
                strokeWidth = r * 0.145f,
                cap = StrokeCap.Round,
            )

            val minAngle = Math.toRadians((minute + second / 60.0) * 6.0 - 90.0)
            drawLine(
                color = palette.ink,
                start = Offset(cx, cy),
                end = Offset(
                    cx + (r * 0.68f * cos(minAngle)).toFloat(),
                    cy + (r * 0.68f * sin(minAngle)).toFloat(),
                ),
                strokeWidth = r * 0.095f,
                cap = StrokeCap.Round,
            )

            val orbitR = r * 0.88f
            val secAngle = Math.toRadians(secAngleDeg)
            drawCircle(
                color = palette.accentSecondary,
                radius = r * 0.095f,
                center = Offset(
                    cx + (orbitR * cos(secAngle)).toFloat(),
                    cy + (orbitR * sin(secAngle)).toFloat(),
                ),
            )

            // Curved date badge orbiting 180° opposite the seconds dot, always parallel to the rim
            val nativeCanvas = drawContext.canvas.nativeCanvas
            nativeCanvas.save()
            nativeCanvas.rotate(second * 6f, cx, cy)
            val text = dateLabel.uppercase(Locale.getDefault()).take(7)
            val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(
                    (palette.ink.alpha * 255).toInt(),
                    (palette.ink.red * 255).toInt(),
                    (palette.ink.green * 255).toInt(),
                    (palette.ink.blue * 255).toInt(),
                )
                textSize = (r * 0.15f).coerceAtLeast(10f)
                letterSpacing = 0.08f
                typeface = dateTypeface
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val textW = textPaint.measureText(text)
            val sweepDeg = (Math.toDegrees((textW / orbitR).toDouble()).toFloat() + 10f).coerceIn(26f, 70f)
            val startAngle = 90f + sweepDeg / 2f
            val arcRect = android.graphics.RectF(cx - orbitR, cy - orbitR, cx + orbitR, cy + orbitR)
            val pillPath = android.graphics.Path().apply { addArc(arcRect, startAngle, -sweepDeg) }

            nativeCanvas.drawPath(
                pillPath,
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(
                        225,
                        (palette.surfaceAlt.red * 255).toInt(),
                        (palette.surfaceAlt.green * 255).toInt(),
                        (palette.surfaceAlt.blue * 255).toInt(),
                    )
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = r * 0.24f
                    strokeCap = android.graphics.Paint.Cap.ROUND
                },
            )
            nativeCanvas.drawPath(
                pillPath,
                android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb(
                        135,
                        (palette.accent.red * 255).toInt(),
                        (palette.accent.green * 255).toInt(),
                        (palette.accent.blue * 255).toInt(),
                    )
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 2f
                    strokeCap = android.graphics.Paint.Cap.ROUND
                },
            )
            val textR = orbitR + r * 0.052f
            val textPath = android.graphics.Path().apply {
                addArc(android.graphics.RectF(cx - textR, cy - textR, cx + textR, cy + textR), startAngle, -sweepDeg)
            }
            nativeCanvas.drawTextOnPath(text, textPath, 0f, 0f, textPaint)
            nativeCanvas.restore()

            drawCircle(color = palette.surface, radius = r * 0.055f, center = Offset(cx, cy))
        }
    }
}

@Composable
fun StackedPillClockPreview(
    palette: PixelPalette,
    modifier: Modifier = Modifier,
    shapeId: String = "pill",
) {
    val now = remember { Calendar.getInstance() }
    val hh = remember { String.format(Locale.US, "%02d", now.get(Calendar.HOUR_OF_DAY)) }
    val mm = remember { String.format(Locale.US, "%02d", now.get(Calendar.MINUTE)) }
    val dayStr = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date()) }

    Box(
        modifier = modifier
            .aspectRatio(if (shapeId == "pill") 0.82f else 1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dayStr.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.8.sp),
                color = palette.inkMuted,
                maxLines = 1,
            )
            Text(
                text = hh,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 42.sp,
                ),
                color = palette.accent,
            )
            Text(
                text = mm,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 42.sp,
                ),
                color = palette.ink,
            )
        }
    }
}

@Composable
fun PebbleWeatherPreview(
    palette: PixelPalette,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "pebble",
    onRefreshWeather: (() -> Unit)? = null,
) {
    val tempRaw = bindings["weather.temperature"]?.displayValue ?: "—"
    val temp = tempRaw.replace("C", "").replace("F", "")
    val city = if (settings.hasRawCoordsCityName) "Updating…" else settings.weatherCityName.substringBefore(',')
    val isDay = settings.weatherIsDay
    val condIcon = remember(settings.weatherConditionCode, isDay) { weatherIconForCode(settings.weatherConditionCode, isDay) }
    val badgeColor = if (!isDay && settings.weatherConditionCode in 0..2) Color(0xFFB3C7FF)
    else palette.sunColor.copy(alpha = if (settings.weatherConditionCode == 0) 1f else 0.85f)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface)
            .let { if (onRefreshWeather != null) it.clickable { onRefreshWeather() } else it },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(14.dp),
        ) {
            Text(
                text = temp,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.ink,
                maxLines = 1,
            )
            Text(
                text = city,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = condIcon,
                        contentDescription = settings.weatherConditionLabel,
                        tint = if (!isDay && settings.weatherConditionCode in 0..2) Color(0xFF171E3E) else Color(0xFF281D2E),
                        modifier = Modifier.size(13.dp),
                    )
                }
                Text(
                    text = settings.weatherConditionLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun CloverCapturePreview(
    palette: PixelPalette,
    modifier: Modifier = Modifier,
    shapeId: String = "clover",
    onQuickLog: ((String, Double, String) -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .aspectRatio(1.05f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CloverActionBubble(
                    icon = Icons.Outlined.WaterDrop,
                    label = "+250",
                    bg = palette.accentSecondary,
                    fg = palette.ink,
                    onClick = { onQuickLog?.invoke("manual.water", 250.0, "Water (+250 ml)") },
                )
                CloverActionBubble(
                    icon = Icons.Outlined.GraphicEq,
                    label = "Focus",
                    bg = palette.accentSecondary,
                    fg = palette.ink,
                    onClick = { onQuickLog?.invoke("manual.focus", 25.0, "Focus (+25 min)") },
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.accent)
                    .clickable(enabled = onQuickLog != null) {
                        onQuickLog?.invoke("manual.water", 250.0, "Quick Water (+250 ml)")
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "Quick capture",
                    tint = palette.surface,
                    modifier = Modifier.size(18.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CloverActionBubble(
                    icon = Icons.Outlined.CheckCircle,
                    label = "Habit",
                    bg = palette.accentSecondary,
                    fg = palette.ink,
                    onClick = { onQuickLog?.invoke("manual.habit", 1.0, "Habit check-in") },
                )
                CloverActionBubble(
                    icon = Icons.Outlined.Add,
                    label = "Log",
                    bg = palette.surfaceAlt,
                    fg = palette.ink,
                    onClick = { onQuickLog?.invoke("manual.habit", 1.0, "Daily note log") },
                )
            }
        }
    }
}

@Composable
private fun CloverActionBubble(
    icon: ImageVector,
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(horizontal = 7.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(11.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun FocusTimerPreview(
    palette: PixelPalette,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "circle",
    onToggleTimer: (() -> Unit)? = null,
    onResetTimer: (() -> Unit)? = null,
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(settings.timerRunning) {
        while (settings.timerRunning) {
            nowMs = System.currentTimeMillis()
            delay(500L)
        }
    }
    val totalMs = settings.timerAccumulatedMs +
        if (settings.timerRunning && settings.timerStartedAtMs > 0L) {
            (nowMs - settings.timerStartedAtMs).coerceAtLeast(0L)
        } else 0L
    val mins = (totalMs / 60_000L).toInt()
    val secs = ((totalMs / 1000L) % 60L).toInt()
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = modifier.aspectRatio(1.08f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.88f)
                .clip(OrganicShapePaths.composeShapeFor(shapeId))
                .background(palette.surface)
                .border(
                    width = 4.dp,
                    color = if (settings.timerRunning) palette.accent else palette.accent.copy(alpha = 0.25f),
                    shape = OrganicShapePaths.composeShapeFor(shapeId),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (settings.timerRunning) "FOCUS" else "TIMER",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = palette.inkMuted,
                )
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.ink,
                )
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.accent)
                    .clickable(enabled = onToggleTimer != null) { onToggleTimer?.invoke() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (settings.timerRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = if (settings.timerRunning) "Pause timer" else "Start timer",
                    tint = palette.surface,
                    modifier = Modifier.size(16.dp),
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.surfaceAlt)
                    .clickable(enabled = onResetTimer != null) { onResetTimer?.invoke() }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Reset timer",
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun WorldClockPreview(
    palette: PixelPalette,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "squircle",
) {
    val localCity = if (settings.hasRawCoordsCityName) "Local" else settings.weatherCityName.substringBefore(',')
    val worldCity = settings.worldCityName
    val worldZone = remember(settings.worldZoneId) {
        runCatching { ZoneId.of(settings.worldZoneId) }.getOrDefault(ZoneId.of("Europe/London"))
    }
    val fmtTime = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val fmtDay = remember { DateTimeFormatter.ofPattern("EEE") }
    val nowLocal = remember { ZonedDateTime.now() }
    val nowWorld = remember(settings.worldZoneId) { ZonedDateTime.now(worldZone) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(106.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WorldTile(
            city = localCity,
            time = nowLocal.format(fmtTime),
            day = nowLocal.format(fmtDay),
            bg = palette.surface,
            fg = palette.ink,
            muted = palette.inkMuted,
            shapeId = shapeId,
            modifier = Modifier.weight(1f),
        )
        WorldTile(
            city = worldCity,
            time = nowWorld.format(fmtTime),
            day = nowWorld.format(fmtDay),
            bg = palette.surfaceAlt,
            fg = palette.accent,
            muted = palette.inkMuted,
            shapeId = shapeId,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun WorldTile(
    city: String,
    time: String,
    day: String,
    bg: Color,
    fg: Color,
    muted: Color,
    shapeId: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(bg)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = city,
            style = MaterialTheme.typography.labelSmall,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = time,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = fg,
        )
        Text(
            text = day,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = muted,
        )
    }
}

@Composable
fun DotMatrixPreview(
    palette: PixelPalette,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "cookie",
) {
    val battPct = bindings["device.battery"]?.numericValue?.toInt() ?: 84
    val habitDone = (bindings["manual.habit"]?.numericValue ?: 0.0).toInt()
    val waterRatio = (bindings["manual.water"]?.numericValue ?: 0.0) / settings.waterGoalMl.coerceAtLeast(1)
    val filled = (habitDone * 3 + (waterRatio * 14).toInt()).coerceIn(3, 21)

    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "STREAK",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = palette.accent,
            )
            Text(
                text = "$battPct%",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.ink,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(7) { col ->
                        val idx = row * 7 + col
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (idx < filled) palette.accent else palette.surfaceAlt)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PeopleContactsPreview(
    palette: PixelPalette,
    contacts: List<QuickContact>,
    modifier: Modifier = Modifier,
    shapeId: String = "rounded",
    onCallContact: ((QuickContact) -> Unit)? = null,
    onSmsContact: ((QuickContact) -> Unit)? = null,
) {
    val corner = when (shapeId) {
        "pill" -> 42.dp
        "circle", "scallop", "cookie", "clover", "burst" -> 34.dp
        "squircle", "arch" -> 28.dp
        else -> 22.dp
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner))
            .background(palette.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "PEOPLE & MESSAGES",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = palette.accent,
            )
            Text(
                text = if (contacts.isEmpty()) "Grant Contacts" else "Call / SMS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkMuted,
            )
        }

        if (contacts.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surfaceAlt)
                    .padding(12.dp),
            ) {
                Text(
                    text = "Allow Contacts in Settings to display your favorite people with instant Call & SMS buttons.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.ink,
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                contacts.take(3).forEach { person ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(OrganicShapePaths.composeShapeFor(if (shapeId == "rounded") "circle" else shapeId))
                                .background(palette.accent)
                                .clickable(enabled = onCallContact != null) { onCallContact?.invoke(person) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = person.initials,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.surface,
                            )
                        }
                        Text(
                            text = person.name.substringBefore(' '),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceAlt)
                                    .clickable(enabled = onCallContact != null) { onCallContact?.invoke(person) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Call, contentDescription = "Call ${person.name}", tint = palette.ink, modifier = Modifier.size(12.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(palette.surfaceAlt)
                                    .clickable(enabled = onSmsContact != null) { onSmsContact?.invoke(person) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Icon(Icons.Outlined.Message, contentDescription = "Text ${person.name}", tint = palette.ink, modifier = Modifier.size(12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreenMockupPreview(
    selectedItem: PixelShowcaseItem,
    palette: PixelPalette,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    contacts: List<QuickContact>,
    modifier: Modifier = Modifier,
) {
    val dateHeader = remember {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
    }
    val tempShort = bindings["weather.temperature"]?.displayValue ?: "—"
    val cityShort = if (settings.hasRawCoordsCityName) "Updating…" else settings.weatherCityName.substringBefore(',')

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .border(1.5.dp, palette.ink.copy(alpha = 0.08f), RoundedCornerShape(30.dp)),
        shape = RoundedCornerShape(30.dp),
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.wallpaperTop,
                            palette.wallpaperMid,
                            palette.wallpaperBottom,
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$dateHeader  ·  $cityShort $tempShort",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink.copy(alpha = 0.85f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "${WidgetShapeStyle.fromId(settings.shapeForWidget(selectedItem.glanceKind)).label} · ${selectedItem.gridSize}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.ink,
                    )
                }
            }

            val widgetBoxWidth: Dp = when (selectedItem.glanceKind) {
                "world_clock", "people_contacts", "now_playing", "daily_quote",
                "split_clock", "day_clock_pill", "calendar_clock_combo",
                "wide_weather", "sun_arc", "device_rings",
                "calendar_three_day", "quick_toggles",
                -> 296.dp
                "clover_capture", "focus_timer", "compass_tools", "battery_pill" -> 168.dp
                else -> 144.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 26.dp)
                    .width(widgetBoxWidth),
                contentAlignment = Alignment.Center,
            ) {
                PixelWidgetPreview(
                    glanceKind = selectedItem.glanceKind,
                    palette = palette,
                    bindings = bindings,
                    settings = settings,
                    contacts = contacts,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(0.76f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.surface.copy(alpha = 0.55f)),
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (settings.colorForWidget(selectedItem.glanceKind) == "system") "System Wallpaper Preview" else "Home Screen Preview",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.inkMuted,
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                    )
                }
            }
        }
    }
}
