package com.example.ui.shapes

import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** Safe-area & density metrics so content automatically refits inside every organic silhouette. */
data class ShapeSafeArea(
    /** Fraction of min(width, height) that stays safely inside the shape's pinched lobes. */
    val safeContentScale: Float,
    /** Horizontal inner padding multiplier (0.08..0.24). */
    val horizontalInsetRatio: Float,
    /** Vertical inner padding multiplier (0.08..0.24). */
    val verticalInsetRatio: Float,
    /** Recommended analog dial radius ratio relative to min(width, height). */
    val dialRadiusRatio: Float,
    /** True when the shape is narrow/tall or pinched enough to hide optional tertiary labels. */
    val isCompactContent: Boolean,
    /** True for wide pill/stadium shapes suited to horizontal layouts. */
    val isWideSilhouette: Boolean = false,
)

enum class WidgetShapeStyle(
    val id: String,
    val label: String,
    val safeArea: ShapeSafeArea,
) {
    SCALLOP("scallop", "Flower", ShapeSafeArea(0.76f, 0.14f, 0.14f, 0.34f, false)),
    CLOUD("cloud", "Cloud", ShapeSafeArea(0.76f, 0.15f, 0.14f, 0.33f, false)),
    PEBBLE("pebble", "Pebble", ShapeSafeArea(0.78f, 0.13f, 0.13f, 0.34f, false)),
    CLOVER("clover", "Clover", ShapeSafeArea(0.68f, 0.17f, 0.17f, 0.30f, true)),
    COOKIE("cookie", "Cookie", ShapeSafeArea(0.76f, 0.14f, 0.14f, 0.34f, false)),
    BURST("burst", "Starburst", ShapeSafeArea(0.66f, 0.18f, 0.18f, 0.29f, true)),
    ARCH("arch", "Arch", ShapeSafeArea(0.76f, 0.13f, 0.16f, 0.32f, false)),
    DOME("dome", "Dome", ShapeSafeArea(0.76f, 0.12f, 0.15f, 0.33f, false)),
    SQUIRCLE("squircle", "Squircle", ShapeSafeArea(0.86f, 0.10f, 0.10f, 0.39f, false)),
    PILL("pill", "Pill", ShapeSafeArea(0.72f, 0.15f, 0.12f, 0.32f, true)),
    STADIUM("stadium", "Stadium", ShapeSafeArea(0.84f, 0.11f, 0.10f, 0.35f, false, isWideSilhouette = true)),
    CAPSULE("capsule", "Capsule", ShapeSafeArea(0.82f, 0.12f, 0.10f, 0.34f, false, isWideSilhouette = true)),
    CIRCLE("circle", "Circle", ShapeSafeArea(0.74f, 0.15f, 0.15f, 0.36f, true)),
    GEM("gem", "Gem", ShapeSafeArea(0.66f, 0.18f, 0.18f, 0.29f, true)),
    SLANTED("slanted", "Slanted", ShapeSafeArea(0.78f, 0.14f, 0.12f, 0.34f, false)),
    TEARDROP("teardrop", "Drop", ShapeSafeArea(0.70f, 0.16f, 0.16f, 0.31f, true)),
    TRIANGLE("triangle", "Tri-Blob", ShapeSafeArea(0.64f, 0.19f, 0.20f, 0.28f, true)),
    HEXAGON("hexagon", "Hexagon", ShapeSafeArea(0.74f, 0.15f, 0.14f, 0.33f, false)),
    CUTOUT("cutout", "Notch", ShapeSafeArea(0.80f, 0.12f, 0.12f, 0.35f, false)),
    ROUNDED("rounded", "Rounded", ShapeSafeArea(0.88f, 0.09f, 0.09f, 0.40f, false));

    companion object {
        val allowedIds: Set<String> = entries.map { it.id }.toSet()
        fun fromId(id: String?): WidgetShapeStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROUNDED
        fun safeAreaFor(id: String?): ShapeSafeArea = fromId(id).safeArea
    }
}

object OrganicShapePaths {

    fun safeAreaFor(shapeId: String?): ShapeSafeArea = WidgetShapeStyle.safeAreaFor(shapeId)

    /**
     * Unified dispatcher producing an Android Path for Glance RemoteViews bitmaps.
     */
    fun buildAndroidPath(
        shapeId: String,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
    ): AndroidPath {
        val minDim = minOf(width, height)
        val r = minDim * 0.45f
        return when (WidgetShapeStyle.fromId(shapeId)) {
            WidgetShapeStyle.SCALLOP -> buildScallopAndroidPath(cx, cy, r * 0.94f, lobes = 12, depthFraction = 0.082f)
            WidgetShapeStyle.CLOUD -> buildScallopAndroidPath(cx, cy, r * 0.91f, lobes = 6, depthFraction = 0.115f, phaseRad = -PI / 2.0)
            WidgetShapeStyle.PEBBLE -> buildPebbleAndroidPath(cx, cy, width * 0.40f, height * 0.39f, -0.35)
            WidgetShapeStyle.CLOVER -> buildCloverAndroidPath(cx, cy, r * 0.92f, depthFraction = 0.145f)
            WidgetShapeStyle.COOKIE -> buildScallopAndroidPath(cx, cy, r * 0.93f, lobes = 9, depthFraction = 0.095f)
            WidgetShapeStyle.BURST -> buildScallopAndroidPath(cx, cy, r * 0.92f, lobes = 8, depthFraction = 0.165f)
            WidgetShapeStyle.ARCH -> buildArchAndroidPath(cx, cy, width * 0.84f, height * 0.88f)
            WidgetShapeStyle.DOME -> buildDomeAndroidPath(cx, cy, width * 0.86f, height * 0.88f)
            WidgetShapeStyle.SQUIRCLE -> buildSuperellipseAndroidPath(cx, cy, width * 0.44f, height * 0.44f, 3.8)
            WidgetShapeStyle.PILL -> buildRoundRectAndroidPath(cx, cy, width * 0.72f, height * 0.88f, minOf(width * 0.72f, height * 0.88f) / 2f)
            WidgetShapeStyle.STADIUM -> buildRoundRectAndroidPath(cx, cy, width * 0.92f, height * 0.76f, minOf(width * 0.92f, height * 0.76f) / 2f)
            WidgetShapeStyle.CAPSULE -> buildRoundRectAndroidPath(cx, cy, width * 0.90f, height * 0.82f, minOf(width * 0.90f, height * 0.82f) * 0.44f)
            WidgetShapeStyle.CIRCLE -> AndroidPath().apply { addCircle(cx, cy, r, AndroidPath.Direction.CW) }
            WidgetShapeStyle.GEM -> buildGemAndroidPath(cx, cy, r * 0.96f)
            WidgetShapeStyle.SLANTED -> buildSlantedAndroidPath(cx, cy, width * 0.86f, height * 0.80f)
            WidgetShapeStyle.TEARDROP -> buildTeardropAndroidPath(cx, cy, width * 0.84f, height * 0.86f)
            WidgetShapeStyle.TRIANGLE -> buildSoftPolygonAndroidPath(cx, cy, r * 0.94f, sides = 3, rotationRad = -PI / 2.0, roundness = 0.28f)
            WidgetShapeStyle.HEXAGON -> buildSoftPolygonAndroidPath(cx, cy, r * 0.94f, sides = 6, rotationRad = PI / 6.0, roundness = 0.22f)
            WidgetShapeStyle.CUTOUT -> buildCutoutAndroidPath(cx, cy, width * 0.88f, height * 0.88f)
            WidgetShapeStyle.ROUNDED -> buildRoundRectAndroidPath(cx, cy, width * 0.90f, height * 0.90f, minDim * 0.20f)
        }
    }

    /**
     * Unified Compose Shape factory for any widget across Home, Widgets Picker, and Studio.
     */
    fun composeShapeFor(shapeId: String): Shape = ExpressiveShape(WidgetShapeStyle.fromId(shapeId))

    fun buildScallopAndroidPath(
        cx: Float,
        cy: Float,
        baseRadius: Float,
        lobes: Int = 12,
        depthFraction: Float = 0.082f,
        phaseRad: Double = 0.0,
    ): AndroidPath {
        val path = AndroidPath()
        val steps = 180
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val r = baseRadius * (1.0 + depthFraction * cos(lobes * (theta - phaseRad))).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildPebbleAndroidPath(
        cx: Float,
        cy: Float,
        radiusX: Float,
        radiusY: Float,
        rotationRad: Double = -0.35,
    ): AndroidPath {
        val path = AndroidPath()
        val steps = 160
        val cosR = cos(rotationRad).toFloat()
        val sinR = sin(rotationRad).toFloat()
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val mod = 1.0 + 0.095 * cos(2.0 * theta + 0.5) + 0.065 * sin(3.0 * theta - 0.3)
            val lx = (radiusX * mod * cos(theta)).toFloat()
            val ly = (radiusY * mod * sin(theta)).toFloat()
            val x = cx + lx * cosR - ly * sinR
            val y = cy + lx * sinR + ly * cosR
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildCloverAndroidPath(
        cx: Float,
        cy: Float,
        baseRadius: Float,
        depthFraction: Float = 0.145f,
    ): AndroidPath = buildScallopAndroidPath(cx, cy, baseRadius, lobes = 4, depthFraction = depthFraction, phaseRad = PI / 4.0)

    fun buildSuperellipseAndroidPath(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        power: Double = 3.8,
    ): AndroidPath {
        val path = AndroidPath()
        val exp = 2.0 / power
        val steps = 160
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + (rx * sign(ct) * abs(ct).pow(exp)).toFloat()
            val y = cy + (ry * sign(st) * abs(st).pow(exp)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildArchAndroidPath(cx: Float, cy: Float, w: Float, h: Float): AndroidPath {
        val left = cx - w / 2f
        val top = cy - h / 2f
        val right = cx + w / 2f
        val bottom = cy + h / 2f
        val topR = w / 2f
        val botR = minOf(w, h) * 0.16f
        return AndroidPath().apply {
            addRoundRect(
                RectF(left, top, right, bottom),
                floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR),
                AndroidPath.Direction.CW,
            )
        }
    }

    fun buildDomeAndroidPath(cx: Float, cy: Float, w: Float, h: Float): AndroidPath {
        val left = cx - w / 2f
        val top = cy - h / 2f
        val right = cx + w / 2f
        val bottom = cy + h / 2f
        val topR = minOf(w, h) * 0.20f
        val botR = w / 2f
        return AndroidPath().apply {
            addRoundRect(
                RectF(left, top, right, bottom),
                floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR),
                AndroidPath.Direction.CW,
            )
        }
    }

    fun buildTeardropAndroidPath(cx: Float, cy: Float, w: Float, h: Float): AndroidPath {
        val left = cx - w / 2f
        val top = cy - h / 2f
        val right = cx + w / 2f
        val bottom = cy + h / 2f
        val roundR = minOf(w, h) * 0.50f
        val tipR = minOf(w, h) * 0.12f
        return AndroidPath().apply {
            addRoundRect(
                RectF(left, top, right, bottom),
                floatArrayOf(roundR, roundR, tipR, tipR, roundR, roundR, roundR, roundR),
                AndroidPath.Direction.CW,
            )
        }
    }

    fun buildCutoutAndroidPath(cx: Float, cy: Float, w: Float, h: Float): AndroidPath {
        val left = cx - w / 2f
        val top = cy - h / 2f
        val right = cx + w / 2f
        val bottom = cy + h / 2f
        val big = minOf(w, h) * 0.34f
        val sm = minOf(w, h) * 0.10f
        return AndroidPath().apply {
            addRoundRect(
                RectF(left, top, right, bottom),
                floatArrayOf(big, big, sm, sm, big, big, sm, sm),
                AndroidPath.Direction.CW,
            )
        }
    }

    fun buildSoftPolygonAndroidPath(
        cx: Float,
        cy: Float,
        radius: Float,
        sides: Int,
        rotationRad: Double,
        roundness: Float = 0.24f,
    ): AndroidPath {
        val pts = (0 until sides).map { i ->
            val angle = rotationRad + (i.toDouble() / sides) * 2.0 * PI
            (cx + radius * cos(angle).toFloat()) to (cy + radius * sin(angle).toFloat())
        }
        return AndroidPath().apply {
            for (i in pts.indices) {
                val prev = pts[(i + pts.size - 1) % pts.size]
                val curr = pts[i]
                val next = pts[(i + 1) % pts.size]
                val p1x = curr.first + (prev.first - curr.first) * roundness
                val p1y = curr.second + (prev.second - curr.second) * roundness
                val p2x = curr.first + (next.first - curr.first) * roundness
                val p2y = curr.second + (next.second - curr.second) * roundness
                if (i == 0) moveTo(p1x, p1y) else lineTo(p1x, p1y)
                quadTo(curr.first, curr.second, p2x, p2y)
            }
            close()
        }
    }

    fun buildGemAndroidPath(cx: Float, cy: Float, r: Float): AndroidPath {
        val path = AndroidPath()
        val steps = 160
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val mod = 1.0 + 0.08 * cos(4.0 * theta)
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + (r * mod * sign(ct) * abs(ct).pow(1.25)).toFloat()
            val y = cy + (r * mod * sign(st) * abs(st).pow(1.25)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildSlantedAndroidPath(cx: Float, cy: Float, w: Float, h: Float): AndroidPath {
        val hw = w / 2f
        val hh = h / 2f
        val skew = w * 0.10f
        return AndroidPath().apply {
            val pts = listOf(
                (cx - hw + skew) to (cy - hh),
                (cx + hw) to (cy - hh + h * 0.06f),
                (cx + hw - skew) to (cy + hh),
                (cx - hw) to (cy + hh - h * 0.06f),
            )
            for (i in pts.indices) {
                val prev = pts[(i + pts.size - 1) % pts.size]
                val curr = pts[i]
                val next = pts[(i + 1) % pts.size]
                val p1x = curr.first + (prev.first - curr.first) * 0.24f
                val p1y = curr.second + (prev.second - curr.second) * 0.24f
                val p2x = curr.first + (next.first - curr.first) * 0.24f
                val p2y = curr.second + (next.second - curr.second) * 0.24f
                if (i == 0) moveTo(p1x, p1y) else lineTo(p1x, p1y)
                quadTo(curr.first, curr.second, p2x, p2y)
            }
            close()
        }
    }

    fun buildRoundRectAndroidPath(cx: Float, cy: Float, w: Float, h: Float, r: Float): AndroidPath =
        AndroidPath().apply {
            addRoundRect(RectF(cx - w / 2f, cy - h / 2f, cx + w / 2f, cy + h / 2f), r, r, AndroidPath.Direction.CW)
        }

    // --- Compose Path Builders ---
    fun buildScallopComposePath(size: Size, lobes: Int = 12, depth: Float = 0.082f, phaseRad: Double = 0.0): Path {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r0 = (minOf(size.width, size.height) / 2f) / (1f + depth)
        val steps = 180
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val r = r0 * (1.0 + depth * cos(lobes * (theta - phaseRad))).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildPebbleComposePath(size: Size): Path {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.43f
        val ry = size.height * 0.42f
        val cosR = cos(-0.35).toFloat()
        val sinR = sin(-0.35).toFloat()
        val steps = 160
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val mod = 1.0 + 0.095 * cos(2.0 * theta + 0.5) + 0.065 * sin(3.0 * theta - 0.3)
            val lx = (rx * mod * cos(theta)).toFloat()
            val ly = (ry * mod * sin(theta)).toFloat()
            val x = cx + lx * cosR - ly * sinR
            val y = cy + lx * sinR + ly * cosR
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildCloverComposePath(size: Size): Path =
        buildScallopComposePath(size, lobes = 4, depth = 0.145f, phaseRad = PI / 4.0)

    fun buildSuperellipseComposePath(size: Size, power: Double = 3.8): Path {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width / 2f
        val ry = size.height / 2f
        val exp = 2.0 / power
        val steps = 160
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + (rx * sign(ct) * abs(ct).pow(exp)).toFloat()
            val y = cy + (ry * sign(st) * abs(st).pow(exp)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildArchComposePath(size: Size): Path = Path().apply {
        val topR = CornerRadius(size.width / 2f, size.width / 2f)
        val botR = CornerRadius(minOf(size.width, size.height) * 0.16f, minOf(size.width, size.height) * 0.16f)
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), topR, topR, botR, botR))
    }

    fun buildDomeComposePath(size: Size): Path = Path().apply {
        val topR = CornerRadius(minOf(size.width, size.height) * 0.20f, minOf(size.width, size.height) * 0.20f)
        val botR = CornerRadius(size.width / 2f, size.width / 2f)
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), topR, topR, botR, botR))
    }

    fun buildTeardropComposePath(size: Size): Path = Path().apply {
        val roundR = CornerRadius(minOf(size.width, size.height) * 0.50f, minOf(size.width, size.height) * 0.50f)
        val tipR = CornerRadius(minOf(size.width, size.height) * 0.12f, minOf(size.width, size.height) * 0.12f)
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), roundR, tipR, roundR, roundR))
    }

    fun buildCutoutComposePath(size: Size): Path = Path().apply {
        val big = CornerRadius(minOf(size.width, size.height) * 0.34f, minOf(size.width, size.height) * 0.34f)
        val sm = CornerRadius(minOf(size.width, size.height) * 0.10f, minOf(size.width, size.height) * 0.10f)
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), big, sm, big, sm))
    }

    fun buildSoftPolygonComposePath(size: Size, sides: Int, rotationRad: Double, roundness: Float = 0.24f): Path {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(size.width, size.height) * 0.49f
        val pts = (0 until sides).map { i ->
            val angle = rotationRad + (i.toDouble() / sides) * 2.0 * PI
            (cx + radius * cos(angle).toFloat()) to (cy + radius * sin(angle).toFloat())
        }
        return Path().apply {
            for (i in pts.indices) {
                val prev = pts[(i + pts.size - 1) % pts.size]
                val curr = pts[i]
                val next = pts[(i + 1) % pts.size]
                val p1x = curr.first + (prev.first - curr.first) * roundness
                val p1y = curr.second + (prev.second - curr.second) * roundness
                val p2x = curr.first + (next.first - curr.first) * roundness
                val p2y = curr.second + (next.second - curr.second) * roundness
                if (i == 0) moveTo(p1x, p1y) else lineTo(p1x, p1y)
                quadraticTo(curr.first, curr.second, p2x, p2y)
            }
            close()
        }
    }

    fun buildGemComposePath(size: Size): Path {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = minOf(size.width, size.height) * 0.50f
        val steps = 160
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val mod = 1.0 + 0.06 * cos(4.0 * theta)
            val ct = cos(theta)
            val st = sin(theta)
            val x = cx + (r * mod * sign(ct) * abs(ct).pow(1.22)).toFloat()
            val y = cy + (r * mod * sign(st) * abs(st).pow(1.22)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    fun buildSlantedComposePath(size: Size): Path {
        val w = size.width
        val h = size.height
        val skew = w * 0.09f
        val pts = listOf(
            skew to 0f,
            w to h * 0.06f,
            (w - skew) to h,
            0f to (h * 0.94f),
        )
        return Path().apply {
            for (i in pts.indices) {
                val prev = pts[(i + pts.size - 1) % pts.size]
                val curr = pts[i]
                val next = pts[(i + 1) % pts.size]
                val p1x = curr.first + (prev.first - curr.first) * 0.24f
                val p1y = curr.second + (prev.second - curr.second) * 0.24f
                val p2x = curr.first + (next.first - curr.first) * 0.24f
                val p2y = curr.second + (next.second - curr.second) * 0.24f
                if (i == 0) moveTo(p1x, p1y) else lineTo(p1x, p1y)
                quadraticTo(curr.first, curr.second, p2x, p2y)
            }
            close()
        }
    }

    fun buildPillComposePath(size: Size): Path = Path().apply {
        val r = CornerRadius(minOf(size.width, size.height) / 2f, minOf(size.width, size.height) / 2f)
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), r))
    }

    fun buildRoundedComposePath(size: Size, factor: Float = 0.22f): Path = Path().apply {
        val r = minOf(size.width, size.height) * factor
        addRoundRect(RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(r, r)))
    }
}

class ExpressiveShape(private val style: WidgetShapeStyle) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = when (style) {
            WidgetShapeStyle.SCALLOP -> OrganicShapePaths.buildScallopComposePath(size, 12, 0.082f)
            WidgetShapeStyle.CLOUD -> OrganicShapePaths.buildScallopComposePath(size, 6, 0.115f, -PI / 2.0)
            WidgetShapeStyle.PEBBLE -> OrganicShapePaths.buildPebbleComposePath(size)
            WidgetShapeStyle.CLOVER -> OrganicShapePaths.buildCloverComposePath(size)
            WidgetShapeStyle.COOKIE -> OrganicShapePaths.buildScallopComposePath(size, 9, 0.095f)
            WidgetShapeStyle.BURST -> OrganicShapePaths.buildScallopComposePath(size, 8, 0.165f)
            WidgetShapeStyle.ARCH -> OrganicShapePaths.buildArchComposePath(size)
            WidgetShapeStyle.DOME -> OrganicShapePaths.buildDomeComposePath(size)
            WidgetShapeStyle.SQUIRCLE -> OrganicShapePaths.buildSuperellipseComposePath(size, 3.8)
            WidgetShapeStyle.PILL -> OrganicShapePaths.buildPillComposePath(size)
            WidgetShapeStyle.STADIUM -> OrganicShapePaths.buildPillComposePath(size)
            WidgetShapeStyle.CAPSULE -> OrganicShapePaths.buildRoundedComposePath(size, 0.42f)
            WidgetShapeStyle.CIRCLE -> OrganicShapePaths.buildSuperellipseComposePath(size, 2.0)
            WidgetShapeStyle.GEM -> OrganicShapePaths.buildGemComposePath(size)
            WidgetShapeStyle.SLANTED -> OrganicShapePaths.buildSlantedComposePath(size)
            WidgetShapeStyle.TEARDROP -> OrganicShapePaths.buildTeardropComposePath(size)
            WidgetShapeStyle.TRIANGLE -> OrganicShapePaths.buildSoftPolygonComposePath(size, 3, -PI / 2.0, 0.28f)
            WidgetShapeStyle.HEXAGON -> OrganicShapePaths.buildSoftPolygonComposePath(size, 6, PI / 6.0, 0.22f)
            WidgetShapeStyle.CUTOUT -> OrganicShapePaths.buildCutoutComposePath(size)
            WidgetShapeStyle.ROUNDED -> OrganicShapePaths.buildRoundedComposePath(size, 0.22f)
        }
        return Outline.Generic(path)
    }
}

class ScallopShape(private val lobes: Int = 12) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(OrganicShapePaths.buildScallopComposePath(size, lobes))
}

class PebbleShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(OrganicShapePaths.buildPebbleComposePath(size))
}

class CloverShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(OrganicShapePaths.buildCloverComposePath(size))
}
