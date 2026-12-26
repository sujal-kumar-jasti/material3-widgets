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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.model.BindingValue
import com.example.core.model.BlockType
import com.example.core.model.DataAvailability
import com.example.core.model.WidgetBlock
import com.example.core.model.WidgetSize
import com.example.core.model.WidgetSpec
import com.example.data.local.UserSettings
import com.example.ui.theme.OutfitFontFamily

@Composable
fun WidgetSpecCard(
    spec: WidgetSpec,
    bindings: Map<String, BindingValue>,
    settings: UserSettings,
    modifier: Modifier = Modifier,
    sizeOverride: WidgetSize? = null,
    onCardClick: (() -> Unit)? = null,
    onQuickLog: ((String) -> Unit)? = null,
    onUnlockClick: ((String) -> Unit)? = null,
) {
    val activeSize = sizeOverride ?: spec.size
    val useSystemWallpaper = settings.widgetPalette == "system" || (settings.useDynamicColor && spec.appearance.useDynamicColor)
    val baseCorner = (if (settings.useDynamicColor) settings.globalCornerRadiusDp else spec.appearance.cornerRadiusDp)
        .coerceIn(10, 34)
    val corner = when (spec.appearance.shape) {
        "pill" -> 42.dp
        "circle", "scallop", "cookie", "clover", "burst", "pebble" -> 34.dp
        "squircle", "arch" -> 28.dp
        else -> baseCorner.dp
    }
    val opacity = settings.globalOpacity.coerceIn(0.45f, 1.0f)
    val baseTint = if (useSystemWallpaper) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        parseHexColorOrDefault(spec.appearance.tintHex, MaterialTheme.colorScheme.primaryContainer)
    }
    val frostUri = spec.appearance.frostImageUri ?: settings.frostImageUri
    val isDarkTint = baseTint.luminance() < 0.45f
    val fgPrimary = if (useSystemWallpaper) MaterialTheme.colorScheme.onSecondaryContainer else if (isDarkTint) Color(0xFFF6FBFB) else Color(0xFF102224)
    val fgMuted = if (useSystemWallpaper) MaterialTheme.colorScheme.onSurfaceVariant else if (isDarkTint) Color(0xFFCDE2E1) else Color(0xFF3E585A)
    val accent = if (useSystemWallpaper) MaterialTheme.colorScheme.primary else if (isDarkTint) Color(0xFF7CE0C3) else MaterialTheme.colorScheme.primary
    val accentWarm = if (useSystemWallpaper) MaterialTheme.colorScheme.tertiary else if (isDarkTint) Color(0xFFF6C177) else MaterialTheme.colorScheme.tertiary
    val cardBorder = fgPrimary.copy(alpha = 0.14f)
    val maskAll = settings.privacyMaskAll || spec.appearance.privacyMasked

    val minHeight = when (activeSize) {
        WidgetSize.SMALL -> 136.dp
        WidgetSize.MEDIUM -> 176.dp
        WidgetSize.LARGE -> 236.dp
    }

    val shape = RoundedCornerShape(corner)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, cardBorder, shape)
            .let { if (onCardClick != null) it.clickable { onCardClick() } else it },
        shape = shape,
        color = Color.Transparent,
        tonalElevation = 2.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Optional user-chosen simulated frost photo backdrop (honest Android blur alternative)
            if (!frostUri.isNullOrBlank()) {
                AsyncImage(
                    model = frostUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .blur(18.dp)
                        .alpha(0.55f),
                )
            }
            // Translucent layered glass gradient
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                baseTint.copy(alpha = opacity),
                                baseTint.copy(alpha = (opacity - 0.12f).coerceAtLeast(0.35f)),
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(minHeight.takeIf { activeSize == WidgetSize.SMALL } ?: androidx.compose.ui.unit.Dp.Unspecified),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.title.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (spec.subtitle.isNotBlank() && activeSize != WidgetSize.SMALL) {
                            Text(
                                text = spec.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = fgMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    val hasManual = spec.blocks.any { it.bind in setOf("manual.water", "manual.focus", "manual.habit") }
                    if (hasManual && onQuickLog != null) {
                        val manualBind = spec.blocks.first { it.bind.startsWith("manual.") }.bind
                        IconButton(
                            onClick = { onQuickLog(manualBind) },
                            modifier = Modifier.testTag("widget_quick_log_${manualBind.replace('.', '_')}"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Quick log +1",
                                    tint = if (isDarkTint) Color(0xFF06252B) else Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else if (maskAll) {
                        Icon(
                            imageVector = Icons.Outlined.VisibilityOff,
                            contentDescription = "Private values masked",
                            tint = fgMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Body blocks (adapted to widget size)
                val visibleBlocks = when (activeSize) {
                    WidgetSize.SMALL -> spec.blocks.take(2)
                    WidgetSize.MEDIUM -> spec.blocks.take(3)
                    WidgetSize.LARGE -> spec.blocks.take(5)
                }

                visibleBlocks.forEach { block ->
                    val bv = bindings[block.bind]
                    val shouldMask = maskAll && (block.maskWhenPrivate || bv?.isMaskedSensitive == true)
                    WidgetBlockView(
                        block = block,
                        value = bv,
                        fgPrimary = fgPrimary,
                        fgMuted = fgMuted,
                        accent = accent,
                        accentWarm = accentWarm,
                        masked = shouldMask,
                        onUnlockClick = onUnlockClick,
                    )
                }

                // Footer freshness row
                val latestTs = visibleBlocks.mapNotNull { bindings[it.bind]?.updatedAtMs }.maxOrNull()
                val anyStale = visibleBlocks.any { bindings[it.bind]?.isStale == true }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = fgMuted.copy(alpha = 0.8f),
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (anyStale) "Stale · ${formatRelativeTime(latestTs)}" else "Updated ${formatRelativeTime(latestTs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (anyStale) accentWarm else fgMuted.copy(alpha = 0.85f),
                        )
                    }
                    Text(
                        text = "${com.example.ui.shapes.WidgetShapeStyle.fromId(spec.appearance.shape).label} · ${activeSize.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = fgMuted.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetBlockView(
    block: WidgetBlock,
    value: BindingValue?,
    fgPrimary: Color,
    fgMuted: Color,
    accent: Color,
    accentWarm: Color,
    masked: Boolean,
    onUnlockClick: ((String) -> Unit)?,
) {
    // Handle locked / error / empty states cleanly
    if (value?.availability == DataAvailability.NEEDS_PERMISSION ||
        value?.availability == DataAvailability.NEEDS_SETUP ||
        value?.availability == DataAvailability.UNAVAILABLE
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(fgPrimary.copy(alpha = 0.08f))
                .let { if (onUnlockClick != null) it.clickable { onUnlockClick(block.bind) } else it }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Permission needed",
                tint = accentWarm,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = fgPrimary,
                )
                Text(
                    text = value.secondaryText.ifBlank { value.displayValue },
                    style = MaterialTheme.typography.bodySmall,
                    color = fgMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    if (value?.availability == DataAvailability.ERROR) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(fgPrimary.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = "Data error",
                tint = accentWarm,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${block.label}: ${value.secondaryText.ifBlank { value.displayValue }}",
                style = MaterialTheme.typography.bodySmall,
                color = fgMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val display = if (masked) "••••" else (value?.displayValue ?: "—")
    val sub = if (masked) "Hidden for privacy" else (value?.secondaryText ?: "Waiting for sync")
    val num = value?.numericValue ?: 0.0
    val goal = (block.goal ?: value?.goalValue ?: 100.0).coerceAtLeast(1.0)
    val progress = (num / goal).toFloat().coerceIn(0f, 1f)

    when (block.type) {
        BlockType.CLOCK, BlockType.NUMBER, BlockType.COUNTDOWN -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = block.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = fgMuted,
                    )
                    Text(
                        text = display,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = fgPrimary,
                        maxLines = 1,
                    )
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.bodySmall,
                    color = fgMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }

        BlockType.RING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 6.dp.toPx()
                        val pad = stroke / 2f
                        drawArc(
                            color = fgPrimary.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = fgPrimary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(block.label, style = MaterialTheme.typography.labelMedium, color = fgMuted)
                    Text(
                        text = display,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = OutfitFontFamily),
                        color = fgPrimary,
                    )
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = fgMuted,
                        maxLines = 1,
                    )
                }
            }
        }

        BlockType.BAR -> {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(block.label, style = MaterialTheme.typography.labelMedium, color = fgMuted)
                    Text(
                        text = display,
                        style = MaterialTheme.typography.labelLarge,
                        color = fgPrimary,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = fgPrimary.copy(alpha = 0.16f),
                )
                Text(sub, style = MaterialTheme.typography.labelSmall, color = fgMuted, maxLines = 1)
            }
        }

        BlockType.LINE_CHART -> {
            val pts = value?.trendPoints.orEmpty()
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(block.label, style = MaterialTheme.typography.labelSmall, color = fgMuted)
                    Text(display, style = MaterialTheme.typography.labelMedium, color = fgPrimary)
                }
                if (pts.size >= 2 && !masked) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                    ) {
                        val minV = pts.minOrNull() ?: 0f
                        val maxV = (pts.maxOrNull() ?: 1f).coerceAtLeast(minV + 1f)
                        val stepX = size.width / (pts.size - 1).coerceAtLeast(1)
                        val path = Path()
                        pts.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val norm = (v - minV) / (maxV - minV)
                            val y = size.height - (norm * (size.height - 8.dp.toPx())) - 4.dp.toPx()
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(path, color = accentWarm, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                    }
                } else {
                    Text(
                        text = if (masked) "Trend hidden" else "Log a few days to draw your trend line",
                        style = MaterialTheme.typography.bodySmall,
                        color = fgMuted,
                    )
                }
            }
        }

        BlockType.LIST, BlockType.CHECKLIST, BlockType.TIMELINE -> {
            val items = if (masked) listOf("Private items hidden") else value?.listItems.orEmpty().take(block.maxItems)
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(block.label, style = MaterialTheme.typography.labelSmall, color = fgMuted)
                if (items.isEmpty()) {
                    Text(
                        text = sub.ifBlank { "No items yet" },
                        style = MaterialTheme.typography.bodySmall,
                        color = fgMuted,
                    )
                } else {
                    items.forEach { item ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (block.type == BlockType.CHECKLIST) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (block.type == BlockType.TIMELINE) accentWarm else accent)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodySmall,
                                color = fgPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        BlockType.STATUS_CARD, BlockType.TOGGLE, BlockType.BUTTON_GRID, BlockType.PHOTO -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(fgPrimary.copy(alpha = 0.08f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(block.label, style = MaterialTheme.typography.labelSmall, color = fgMuted)
                    Text(
                        text = display,
                        style = MaterialTheme.typography.titleSmall,
                        color = fgPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                )
            }
        }
    }
}
