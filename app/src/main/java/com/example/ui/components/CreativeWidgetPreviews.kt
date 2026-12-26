package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.Image
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.connectors.CompassTorchManager
import com.example.connectors.DailyQuotesDeck
import com.example.connectors.NowPlayingSnapshot
import com.example.core.model.BindingValue
import com.example.core.model.WidgetSpec
import com.example.data.local.UserSettings
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import com.example.ui.shapes.WidgetShapeStyle
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun NowPlayingPreview(
    palette: PixelPalette,
    nowPlaying: NowPlayingSnapshot,
    modifier: Modifier = Modifier,
    shapeId: String = "pill",
    onMediaAction: ((String) -> Unit)? = null,
) {
    val shape = RoundedCornerShape(28.dp)
    var tickMs by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    LaunchedEffect(nowPlaying.isPlaying, nowPlaying.positionMs) {
        tickMs = android.os.SystemClock.elapsedRealtime()
        while (nowPlaying.isPlaying) {
            delay(1000L)
            tickMs = android.os.SystemClock.elapsedRealtime()
        }
    }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveProgress = if (dragging) dragFraction else nowPlaying.estimatedProgressRatio(tickMs)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(shape)
            .background(palette.surface),
    ) {
        // Full-bleed album art or stylized vinyl gradient backdrop
        if (nowPlaying.albumArt != null) {
            Image(
                bitmap = nowPlaying.albumArt.asImageBitmap(),
                contentDescription = nowPlaying.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x7A0A0C10),
                                Color(0x9E0A0C10),
                                Color(0xDE080A0E),
                            ),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.accent, palette.surface.copy(alpha = 0.9f)),
                        ),
                    ),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val vx = size.width * 0.85f
                val vy = size.height * 0.48f
                for (r in listOf(28.dp, 46.dp, 64.dp, 82.dp)) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = r.toPx(),
                        center = Offset(vx, vy),
                        style = Stroke(width = 1.5.dp.toPx()),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0x33000000), Color(0xB8000000)))),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: note badge + timestamp + source device pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.30f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = "Now playing",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    text = if (nowPlaying.durationMs > 0L) "${nowPlaying.positionLabel(tickMs)} / ${nowPlaying.durationLabel()}" else "",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.32f))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = if (nowPlaying.hasSession) nowPlaying.sourceLabel() else "This phone",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }

            // Track info
            Column {
                Text(
                    text = nowPlaying.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = nowPlaying.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Draggable live seek slider
            Slider(
                value = liveProgress.coerceIn(0f, 1f),
                onValueChange = { v ->
                    dragging = true
                    dragFraction = v
                },
                onValueChangeFinished = {
                    onMediaAction?.invoke("seek:$dragFraction")
                    dragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.34f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
            )

            // Vector transport + -15/+15 jump pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MediaIconPill(Icons.Outlined.SkipPrevious, "Previous track", Color.Black.copy(alpha = 0.32f), Color.White) {
                    onMediaAction?.invoke("prev")
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.32f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                        .clickable { onMediaAction?.invoke("rewind15") }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("−15", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = OutfitFontFamily)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .width(54.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.accent)
                        .clickable { onMediaAction?.invoke("toggle") },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (nowPlaying.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = if (nowPlaying.isPlaying) "Pause" else "Play",
                        tint = palette.surface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.32f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                        .clickable { onMediaAction?.invoke("forward15") }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+15", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = OutfitFontFamily)
                }
                Spacer(modifier = Modifier.width(6.dp))
                MediaIconPill(Icons.Outlined.SkipNext, "Next track", Color.Black.copy(alpha = 0.32f), Color.White) {
                    onMediaAction?.invoke("next")
                }
            }
        }
    }
}

@Composable
private fun MediaIconPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    bg: Color,
    fg: Color,
    sizeDp: Int = 32,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = fg, modifier = Modifier.size((sizeDp * 0.54f).dp))
    }
}

@Composable
fun StepsRingPreview(
    palette: PixelPalette,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "circle",
) {
    val stepsRaw = bindings["health.steps"]?.numericValue?.toInt() ?: 0
    val goal = settings.stepsGoal.coerceAtLeast(1)
    val ratio = (stepsRaw.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val stroke = 11.dp.toPx()
            val inset = stroke / 2f
            drawArc(
                color = palette.surfaceAlt,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = palette.accent,
                startAngle = 135f,
                sweepAngle = 270f * ratio.coerceAtLeast(0.06f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - stroke, size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.DirectionsWalk,
                contentDescription = "Steps",
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (stepsRaw > 0) String.format("%,d", stepsRaw) else "0",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.ink,
            )
            Text(
                text = "${(ratio * 100).roundToInt()}% goal",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkMuted,
            )
        }
    }
}

@Composable
fun CalendarCountdownPreview(
    palette: PixelPalette,
    bindings: Map<String, BindingValue>,
    modifier: Modifier = Modifier,
    shapeId: String = "arch",
) {
    val nextEvent = bindings["calendar.today"]?.listItems?.firstOrNull()
        ?: "No upcoming events"
    val timeLabel = bindings["calendar.today"]?.secondaryText?.takeIf { it.isNotBlank() } ?: "Calendar ready"

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.accentSecondary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = "Next event", tint = palette.ink, modifier = Modifier.size(15.dp))
            }
            Text(
                text = "NEXT UP",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = palette.accent,
            )
            Text(
                text = nextEvent,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold),
                color = palette.ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun LiquidBubblePreview(
    palette: PixelPalette,
    label: String,
    valueText: String,
    subText: String,
    fillFraction: Float,
    liquidColor: Color,
    modifier: Modifier = Modifier,
    shapeId: String = "pebble",
) {
    val transition = rememberInfiniteTransition(label = "liquidWave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavePhaseFront",
    )
    val bubbleShift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "risingBubbles",
    )
    val clamped = fillFraction.coerceIn(0.14f, 0.90f)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val waterTop = size.height * (1f - clamped)
            val backAmp = 11.dp.toPx()
            val frontAmp = 12.dp.toPx()

            // Opposite-phase back wave for unmistakable liquid depth
            val backPath = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, waterTop)
                var x = 0f
                val step = 6f
                while (x <= size.width + step) {
                    val y = waterTop - 4.dp.toPx() + sin((x / size.width) * Math.PI * 2.1 - phase).toFloat() * backAmp
                    lineTo(x, y)
                    x += step
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path = backPath, color = liquidColor.copy(alpha = 0.28f))

            // Primary front sloshing wave
            val frontPath = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, waterTop)
                var x = 0f
                val step = 6f
                while (x <= size.width + step) {
                    val y = waterTop + sin((x / size.width) * Math.PI * 2.0 + phase).toFloat() * frontAmp
                    lineTo(x, y)
                    x += step
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path = frontPath, color = liquidColor.copy(alpha = 0.46f))

            // Rising translucent micro-bubbles inside the liquid
            val maxRise = (size.height - waterTop).coerceAtLeast(24f)
            val seeds = listOf(0.22f to 0.0f, 0.48f to 0.34f, 0.72f to 0.67f, 0.84f to 0.18f)
            seeds.forEachIndexed { idx, (xFrac, offset) ->
                val t = (bubbleShift + offset) % 1f
                val by = size.height - t * maxRise * 0.92f
                val bx = size.width * xFrac + sin((t * Math.PI * 2 + idx).toDouble()).toFloat() * 4.dp.toPx()
                val br = (2.8f + (idx % 2) * 1.8f).dp.toPx()
                drawCircle(
                    color = Color.White.copy(alpha = (1f - t) * 0.36f),
                    radius = br,
                    center = Offset(bx, by),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                ),
                color = palette.inkMuted,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.ink,
                maxLines = 1,
            )
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DailyQuotePreview(
    palette: PixelPalette,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "cookie",
    onShuffleQuote: (() -> Unit)? = null,
) {
    val quote = remember(settings.quoteIndex) { DailyQuotesDeck.at(settings.quoteIndex) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(118.dp)
            .clip(OrganicShapePaths.composeShapeFor(if (shapeId == "cookie") "squircle" else shapeId))
            .background(palette.surface)
            .let { if (onShuffleQuote != null) it.clickable { onShuffleQuote() } else it }
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.FormatQuote, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                Text(
                    text = if (onShuffleQuote != null) "Tap to shuffle" else quote.author,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = palette.inkMuted,
                )
            }
            Text(
                text = "\"${quote.text}\"",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = OutfitFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                ),
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "— ${quote.author}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.accent,
            )
        }
    }
}

@Composable
fun CompassToolsPreview(
    palette: PixelPalette,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    shapeId: String = "burst",
    onToggleTorch: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val azimuth by remember(context) { CompassTorchManager.azimuthFlow(context) }
        .collectAsStateWithLifecycle(initialValue = 0f)
    val cardinal = CompassTorchManager.cardinalDirection(azimuth)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(OrganicShapePaths.composeShapeFor(shapeId))
            .background(palette.surface),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = minOf(cx, cy) * 0.92f
            drawCircle(color = palette.ink.copy(alpha = 0.14f), radius = r, style = Stroke(width = 2.5.dp.toPx()))
            for (i in 0 until 12) {
                val a = Math.toRadians(i * 30.0)
                val major = i % 3 == 0
                val inner = r - (if (major) 7.dp.toPx() else 4.dp.toPx())
                drawLine(
                    color = if (i == 9) palette.accent else palette.inkMuted.copy(alpha = if (major) 0.7f else 0.35f),
                    start = Offset(cx + (inner * cos(a)).toFloat(), cy + (inner * sin(a)).toFloat()),
                    end = Offset(cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat()),
                    strokeWidth = if (major) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            val rad = Math.toRadians((-azimuth - 90f).toDouble())
            val nx = cx + (r * 0.72f * cos(rad)).toFloat()
            val ny = cy + (r * 0.72f * sin(rad)).toFloat()
            drawLine(
                color = palette.accent,
                start = Offset(cx, cy),
                end = Offset(nx, ny),
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val sx = cx - (r * 0.45f * cos(rad)).toFloat()
            val sy = cy - (r * 0.45f * sin(rad)).toFloat()
            drawLine(
                color = palette.inkMuted.copy(alpha = 0.55f),
                start = Offset(cx, cy),
                end = Offset(sx, sy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = palette.ink, radius = 4.dp.toPx(), center = Offset(cx, cy))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
        ) {
            val pulse by rememberInfiniteTransition(label = "compassPulse").animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                label = "pulseAlpha",
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = pulse)),
            )
            Text(
                text = "$cardinal ${azimuth.roundToInt()}°",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.ink,
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .clip(RoundedCornerShape(50))
                .background(if (settings.torchEnabled) palette.accent else palette.surfaceAlt)
                .clickable(enabled = onToggleTorch != null) { onToggleTorch?.invoke() }
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(
                    imageVector = if (settings.torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                    contentDescription = if (settings.torchEnabled) "Turn torch off" else "Turn torch on",
                    tint = if (settings.torchEnabled) palette.surface else palette.ink,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = if (settings.torchEnabled) "ON" else "Torch",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = if (settings.torchEnabled) palette.surface else palette.ink,
                )
            }
        }
    }
}

/**
 * Floating organic silhouette widget renderer for AI-generated WidgetSpecs.
 * Replaces rectangular WidgetSpecCard across Home and Create Studio!
 */
@Composable
fun FloatingWidgetSpecPreview(
    spec: WidgetSpec,
    bindings: Map<String, BindingValue>,
    palette: PixelPalette,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val shapeId = spec.appearance.shape.ifBlank { "pebble" }
    val shapeLabel = WidgetShapeStyle.fromId(shapeId).label
    val primaryBlock = spec.blocks.firstOrNull()
    val primaryVal = primaryBlock?.let { bindings[it.bind] }
    val secondaryBlock = spec.blocks.getOrNull(1)
    val secondaryVal = secondaryBlock?.let { bindings[it.bind] }
    val useOrganicAspect = shapeId in setOf("circle", "scallop", "cookie", "clover", "burst", "pebble", "gem", "arch")
    val tintColor = if (spec.appearance.useDynamicColor) palette.surface
    else parseHexColorOrDefault(spec.appearance.tintHex, palette.surface)
    val bgColor = tintColor.copy(alpha = spec.appearance.opacity.coerceIn(0.68f, 1f))

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .let { if (useOrganicAspect) it.aspectRatio(1.02f) else it.height(148.dp) }
                .clip(OrganicShapePaths.composeShapeFor(shapeId))
                .background(bgColor)
                .border(1.dp, palette.accent.copy(alpha = 0.28f), OrganicShapePaths.composeShapeFor(shapeId))
                .let { if (onClick != null) it.clickable { onClick() } else it }
                .padding(horizontal = 20.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = spec.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = primaryVal?.displayValue ?: "Live",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (primaryBlock != null) {
                    Text(
                        text = primaryBlock.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                    )
                }
                if (secondaryBlock != null && secondaryVal != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${secondaryBlock.label}: ${secondaryVal.displayValue}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.ink.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Auto-shape badge & reason pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(palette.surfaceAlt.copy(alpha = 0.78f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = if (spec.shapeReason.isNotBlank()) "$shapeLabel · ${spec.shapeReason}" else shapeLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
