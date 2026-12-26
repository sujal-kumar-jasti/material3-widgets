package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.connectors.CompassTorchManager
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-contrast transparent canvas overlays layered on top of native XML wallpaper-reactive shapes.
 * Zero solid card background is drawn in "system" mode so Android re-tints widgets in 0 ms.
 */
object WidgetArt {
    private const val SIZE = 360

    private fun outfit(context: Context): Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.outfit) }.getOrNull() ?: Typeface.DEFAULT_BOLD

    private fun fitTextSize(text: String, baseSize: Float, minSize: Float, maxWidth: Float, paint: Paint): Float {
        var s = baseSize
        paint.textSize = s
        while (s > minSize && paint.measureText(text) > maxWidth) {
            s -= 2f
            paint.textSize = s
        }
        return s
    }

    /**
     * Liquid wave bubble with crisp translucent legibility backing behind text so figures remain
     * unmistakably readable at every fill percentage (0%–100%).
     */
    fun liquidBubbleOverlay(
        context: Context,
        palette: PixelPalette,
        topLabel: String,
        bigValue: String,
        subLabel: String,
        fillRatio: Float,
        shapeId: String,
        drawCardBg: Boolean,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE / 2f
        val safe = OrganicShapePaths.safeAreaFor(shapeId)
        val clipPath = OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, SIZE.toFloat(), SIZE.toFloat())

        c.save()
        c.clipPath(clipPath)
        if (drawCardBg) c.drawColor(palette.surface.toArgb())

        val levelY = SIZE * (1f - fillRatio.coerceIn(0.10f, 0.88f))
        val waveBack = Path().apply {
            moveTo(0f, SIZE.toFloat())
            lineTo(0f, levelY)
            for (x in 0..SIZE step 16) {
                lineTo(x.toFloat(), levelY + sin((x / 52f) * PI).toFloat() * 14f)
            }
            lineTo(SIZE.toFloat(), SIZE.toFloat())
            close()
        }
        c.drawPath(waveBack, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb(); alpha = 95 })

        val waveFront = Path().apply {
            moveTo(0f, SIZE.toFloat())
            lineTo(0f, levelY + 12f)
            for (x in 0..SIZE step 16) {
                lineTo(x.toFloat(), levelY + 12f + cos((x / 58f) * PI).toFloat() * 10f)
            }
            lineTo(SIZE.toFloat(), SIZE.toFloat())
            close()
        }
        c.drawPath(waveFront, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentSecondary.toArgb(); alpha = 128 })
        c.restore()

        val tf = outfit(context)
        val maxW = SIZE * safe.safeContentScale * 0.82f

        // Subtle translucent surface halo keeps text high-contrast when waves cross behind it.
        val haloW = maxW * 0.96f
        val haloH = 136f * safe.safeContentScale + 24f
        c.drawRoundRect(
            RectF(cx - haloW / 2f, cy - haloH / 2f - 4f, cx + haloW / 2f, cy + haloH / 2f + 4f),
            36f,
            36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.surface.toArgb()
                alpha = 148
            },
        )

        val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb()
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        topPaint.textSize = fitTextSize(topLabel.uppercase(), 18f, 12f, maxW, topPaint)
        c.drawText(topLabel.uppercase().take(14), cx, cy - 40f * safe.safeContentScale - 4f, topPaint)

        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        bigPaint.textSize = fitTextSize(bigValue, 62f * safe.safeContentScale + 8f, 28f, maxW, bigPaint)
        c.drawText(bigValue.take(10), cx, cy + 16f, bigPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val cleanSub = if (subLabel.length > 22) subLabel.take(21) + "…" else subLabel
        subPaint.textSize = fitTextSize(cleanSub, 19f, 12f, maxW, subPaint)
        c.drawText(cleanSub, cx, cy + 54f * safe.safeContentScale + 6f, subPaint)
        return bmp
    }

    /**
     * Generates a seamless 0..2π loop of transparent wave-only frames clipped to [shapeId]
     * for home-screen `ViewFlipper` animation. Sized at 120×120 ARGB_8888 so 6 frames total
     * ~337 KB — safely below Android's 1 MB Binder IPC limit while keeping text & shape bg native XML.
     */
    fun liquidWaveFrames(
        palette: PixelPalette,
        fillRatio: Float,
        shapeId: String,
        frameCount: Int = 6,
        size: Int = 120,
        isCharging: Boolean = false,
        @Suppress("UNUSED_PARAMETER") drawSurfaceHalo: Boolean = false,
    ): List<Bitmap> {
        val count = frameCount.coerceAtLeast(2)
        val dim = size.coerceIn(64, 160)
        val cx = dim / 2f
        val cy = dim / 2f
        val clipPath = OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, dim.toFloat(), dim.toFloat())
        val levelY = dim * (1f - fillRatio.coerceIn(0.16f, 0.86f))

        val backColor = if (isCharging) palette.sunColor.toArgb() else palette.accent.toArgb()
        val frontColor = if (isCharging) palette.accent.toArgb() else palette.accentSecondary.toArgb()

        val backPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = backColor
            alpha = 74
        }
        val frontPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = frontColor
            alpha = 122
        }
        val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            alpha = if (isCharging) 110 else 86
        }

        // Fixed bubble seeds so motion loops seamlessly over 0..1 across frameCount frames
        val bubbles = listOf(
            Triple(0.24f, 0.0f, 2.8f),
            Triple(0.46f, 0.33f, 2.2f),
            Triple(0.68f, 0.61f, 3.0f),
            Triple(0.80f, 0.18f, 2.0f),
        )

        return (0 until count).map { i ->
            val phase = (i.toDouble() / count.toDouble()) * (2.0 * PI)
            val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.save()
            c.clipPath(clipPath)

            // Back wave (counter-phase for organic sloshing depth)
            val backPath = Path().apply {
                moveTo(0f, dim.toFloat())
                val firstY = levelY - 2f + sin(-phase).toFloat() * 8.5f
                lineTo(0f, firstY)
                var x = 4
                while (x <= dim) {
                    val y = levelY - 2f + sin((x.toDouble() / dim) * 2.0 * PI - phase).toFloat() * 8.5f
                    lineTo(x.toFloat(), y)
                    x += 4
                }
                lineTo(dim.toFloat(), dim.toFloat())
                close()
            }
            c.drawPath(backPath, backPaint)

            // Soft minimal front wave (no harsh stroke or opaque box so floating text stays clean)
            val frontBaseY = levelY + 4f
            val frontPath = Path().apply {
                moveTo(0f, dim.toFloat())
                lineTo(0f, frontBaseY + sin(phase + 1.0).toFloat() * 7.5f)
                var x = 4
                while (x <= dim) {
                    val y = frontBaseY + sin((x.toDouble() / dim) * 2.0 * PI + phase + 1.0).toFloat() * 7.5f
                    lineTo(x.toFloat(), y)
                    x += 4
                }
                lineTo(dim.toFloat(), dim.toFloat())
                close()
            }
            c.drawPath(frontPath, frontPaint)

            // Gentle rising micro-bubbles confined inside the liquid
            val liquidDepth = (dim - frontBaseY).coerceAtLeast(18f)
            for ((bxRatio, seed, radius) in bubbles) {
                val t = ((i.toFloat() / count.toFloat()) + seed) % 1f
                val by = dim - 4f - t * (liquidDepth - 4f)
                val bx = dim * bxRatio + sin((t * 2.0 * PI) + seed * 6.0).toFloat() * 3.0f
                c.drawCircle(bx, by, radius, bubblePaint)
            }
            c.restore()
            bmp
        }
    }

    /**
     * High-contrast compass dial drawn directly onto the bright/dynamic wallpaper surface.
     * Leaves the bottom safe zone clear for the interactive Torch pill button.
     */
    fun compassDialOverlay(
        context: Context,
        palette: PixelPalette,
        degrees: Float,
        torchOn: Boolean,
        shapeId: String,
        drawCardBg: Boolean,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE * 0.45f
        val safe = OrganicShapePaths.safeAreaFor(shapeId)

        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, SIZE / 2f, SIZE / 2f, SIZE.toFloat(), SIZE.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }

        val tf = outfit(context)
        val outerR = SIZE * (safe.dialRadiusRatio * 0.90f) + 6f

        // Subtle dial bezel ring
        c.drawCircle(
            cx, cy, outerR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                alpha = 32
                style = Paint.Style.STROKE
                strokeWidth = 6f
            },
        )

        // 24 degree ticks (major cardinals stronger)
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb()
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 24) {
            val a = Math.toRadians(i * 15.0)
            val isMajor = i % 6 == 0
            val rIn = outerR - if (isMajor) 16f else 9f
            tickPaint.strokeWidth = if (isMajor) 4.2f else 2.2f
            tickPaint.alpha = if (isMajor) 215 else 95
            c.drawLine(
                cx + rIn * cos(a).toFloat(),
                cy + rIn * sin(a).toFloat(),
                cx + outerR * cos(a).toFloat(),
                cy + outerR * sin(a).toFloat(),
                tickPaint,
            )
        }

        val labelR = outerR - 30f
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            alpha = 220
            textSize = 21f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val northPaint = Paint(labelPaint).apply {
            color = palette.accent.toArgb()
            alpha = 255
        }
        c.drawText("N", cx, cy - labelR + 7f, northPaint)
        c.drawText("S", cx, cy + labelR + 8f, labelPaint)
        c.drawText("E", cx + labelR, cy + 7f, labelPaint)
        c.drawText("W", cx - labelR, cy + 7f, labelPaint)

        // Needle rotates by -degrees so N points toward true magnetic north.
        val rad = Math.toRadians((-degrees - 90f).toDouble())
        val tipR = labelR - 16f
        val tailR = labelR * 0.42f
        val nx = cx + tipR * cos(rad).toFloat()
        val ny = cy + tipR * sin(rad).toFloat()
        val sx = cx - tailR * cos(rad).toFloat()
        val sy = cy - tailR * sin(rad).toFloat()

        c.drawLine(
            cx, cy, sx, sy,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.inkMuted.toArgb()
                alpha = 180
                strokeWidth = 9f
                strokeCap = Paint.Cap.ROUND
            },
        )
        c.drawLine(
            cx, cy, nx, ny,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                strokeWidth = 13f
                strokeCap = Paint.Cap.ROUND
            },
        )
        c.drawCircle(
            cx, cy, 12f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (torchOn) palette.sunColor.toArgb() else palette.ink.toArgb()
            },
        )

        // Crisp heading pill badge sitting above the Torch button
        val normDeg = CompassTorchManager.normalizeDegrees(degrees).toInt()
        val headingText = "$normDeg° ${CompassTorchManager.cardinalDirection(degrees)}"
        val badgeRect = RectF(cx - 58f, cy + labelR * 0.42f - 14f, cx + 58f, cy + labelR * 0.42f + 18f)
        c.drawRoundRect(
            badgeRect, 16f, 16f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surfaceAlt.toArgb(); alpha = 230 },
        )
        c.drawText(
            headingText,
            cx,
            badgeRect.centerY() + 7f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                textSize = 20f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        return bmp
    }

    /**
     * Full-bleed edge-to-edge album art backdrop with rounded corners and rich dark gradient scrim
     * so white track metadata and vector transport icons remain razor-sharp on any cover.
     * Falls back to a stylized tonal vinyl/wave backdrop when no album art is available.
     */
    fun fullBleedMediaBackdrop(
        palette: PixelPalette,
        albumArt: Bitmap?,
        width: Int = 440,
        height: Int = 220,
        cornerRadius: Float = 42f,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val clipPath = Path().apply {
            addRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), cornerRadius, cornerRadius, Path.Direction.CW)
        }
        c.save()
        c.clipPath(clipPath)

        if (albumArt != null && !albumArt.isRecycled) {
            val scale = maxOf(
                width.toFloat() / albumArt.width.coerceAtLeast(1),
                height.toFloat() / albumArt.height.coerceAtLeast(1),
            )
            val drawW = albumArt.width * scale
            val drawH = albumArt.height * scale
            val left = (width - drawW) / 2f
            val top = (height - drawH) / 2f
            c.drawBitmap(
                albumArt,
                null,
                RectF(left, top, left + drawW, top + drawH),
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
            )
            // Pixel-style dark scrim for effortless text legibility over bright or busy covers
            val scrim = android.graphics.LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    android.graphics.Color.argb(125, 10, 12, 16),
                    android.graphics.Color.argb(155, 10, 12, 16),
                    android.graphics.Color.argb(215, 8, 10, 14),
                ),
                floatArrayOf(0f, 0.52f, 1f),
                android.graphics.Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = scrim })
        } else {
            val baseDark = android.graphics.Color.rgb(
                (android.graphics.Color.red(palette.surface.toArgb()) * 0.45f).toInt(),
                (android.graphics.Color.green(palette.surface.toArgb()) * 0.45f).toInt(),
                (android.graphics.Color.blue(palette.surface.toArgb()) * 0.45f).toInt(),
            )
            val grad = android.graphics.LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(palette.accent.toArgb(), baseDark),
                null,
                android.graphics.Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = grad })
            // Subtle decorative concentric vinyl rings on right side
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = 26
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            val vx = width * 0.82f
            val vy = height * 0.46f
            for (r in listOf(64f, 94f, 124f, 154f, 184f)) {
                c.drawCircle(vx, vy, r, ringPaint)
            }
            val shade = android.graphics.LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(android.graphics.Color.argb(60, 0, 0, 0), android.graphics.Color.argb(175, 0, 0, 0)),
                null,
                android.graphics.Shader.TileMode.CLAMP,
            )
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), Paint().apply { shader = shade })
        }
        c.restore()
        return bmp
    }

    /**
     * Crisp white wavy scrubber bar drawn over full-bleed album art.
     */
    fun wavyMediaBar(
        progress: Float,
        isPlaying: Boolean,
        width: Int = 560,
        height: Int = 40,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val midY = height / 2f
        val pad = 14f
        val usableW = width - pad * 2f
        val splitX = pad + usableW * progress.coerceIn(0.02f, 0.98f)

        // Inactive track
        c.drawLine(
            splitX, midY, width - pad, midY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = 95
                strokeWidth = 6f
                strokeCap = Paint.Cap.ROUND
            },
        )

        // Active line (gentle wave while playing, taut straight line while paused)
        val amp = if (isPlaying) 6.5f else 0f
        val active = Path().apply {
            moveTo(pad, midY)
            var x = pad
            while (x <= splitX) {
                val y = midY + sin(((x - pad) / 24f) * PI).toFloat() * amp
                lineTo(x, y)
                x += 4f
            }
        }
        c.drawPath(
            active,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 7f
                strokeCap = Paint.Cap.ROUND
            },
        )

        // Crisp pill playhead handle (matches Pixel System UI)
        c.drawRoundRect(
            RectF(splitX - 4.5f, midY - 12f, splitX + 4.5f, midY + 12f),
            4.5f,
            4.5f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE },
        )
        return bmp
    }

    /**
     * Seamless 6-frame phase-shifted wavy scrubber frames for the Now Playing ViewFlipper.
     * Sized at 240×20 ARGB_8888 (~112 KB total) so backdrop + animated wave stay well under 1 MB IPC.
     */
    fun wavyMediaBarFrames(
        progress: Float,
        isPlaying: Boolean,
        frameCount: Int = 6,
        width: Int = 240,
        height: Int = 20,
    ): List<Bitmap> {
        val count = frameCount.coerceAtLeast(2)
        val w = width.coerceIn(120, 320)
        val h = height.coerceIn(16, 32)
        val midY = h / 2f
        val pad = 8f
        val usableW = w - pad * 2f
        val splitX = pad + usableW * progress.coerceIn(0.03f, 0.97f)
        val amp = if (isPlaying) 3.6f else 0f

        val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            alpha = 90
            strokeWidth = 3f
            strokeCap = Paint.Cap.ROUND
        }
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
        }
        val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }

        return (0 until count).map { i ->
            val phase = (i.toDouble() / count.toDouble()) * (2.0 * PI)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawLine(splitX, midY, w - pad, midY, inactivePaint)
            val active = Path().apply {
                moveTo(pad, midY + sin(-phase).toFloat() * amp)
                var x = pad
                while (x <= splitX) {
                    val y = midY + sin(((x - pad) / 14f) * PI - phase).toFloat() * amp
                    lineTo(x, y)
                    x += 3f
                }
            }
            c.drawPath(active, activePaint)
            c.drawRoundRect(RectF(splitX - 2.6f, midY - 6.5f, splitX + 2.6f, midY + 6.5f), 2.6f, 2.6f, handlePaint)
            bmp
        }
    }

    /**
     * Seamless 6-frame animated water-drop gauge frames for Hydration Quick Log ViewFlipper.
     * Sized at 96×96 ARGB_8888 (~216 KB total) for zero-wakeup home-screen & lock-screen ripples.
     */
    fun hydrationDropFrames(
        context: Context,
        palette: PixelPalette,
        fillRatio: Float,
        mlValue: Int,
        frameCount: Int = 6,
        size: Int = 96,
    ): List<Bitmap> {
        val count = frameCount.coerceAtLeast(2)
        val dim = size.coerceIn(64, 128)
        val cx = dim / 2f
        val drop = Path().apply {
            moveTo(cx, dim * 0.08f)
            cubicTo(cx + dim * 0.13f, dim * 0.29f, dim * 0.86f, dim * 0.46f, dim * 0.86f, dim * 0.64f)
            cubicTo(dim * 0.86f, dim * 0.83f, cx + dim * 0.17f, dim * 0.93f, cx, dim * 0.93f)
            cubicTo(cx - dim * 0.17f, dim * 0.93f, dim * 0.14f, dim * 0.83f, dim * 0.14f, dim * 0.64f)
            cubicTo(dim * 0.14f, dim * 0.46f, cx - dim * 0.13f, dim * 0.29f, cx, dim * 0.08f)
            close()
        }
        val bgDropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink.toArgb(); alpha = 24 }
        val backWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb(); alpha = 95 }
        val frontWavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb(); alpha = 155 }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            alpha = 150
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        val tf = outfit(context)
        val label = if (mlValue >= 1000) String.format(java.util.Locale.US, "%.1fL", mlValue / 1000f) else "$mlValue"
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            textSize = dim * 0.20f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val clamped = fillRatio.coerceIn(0.14f, 0.92f)
        val waterTop = dim - (dim * 0.82f) * clamped

        return (0 until count).map { i ->
            val phase = (i.toDouble() / count.toDouble()) * (2.0 * PI)
            val bmp = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawPath(drop, bgDropPaint)
            c.save()
            c.clipPath(drop)

            val back = Path().apply {
                moveTo(0f, dim.toFloat())
                lineTo(0f, waterTop - 1f + sin(-phase).toFloat() * 4.5f)
                var x = 4
                while (x <= dim) {
                    lineTo(x.toFloat(), waterTop - 1f + sin((x.toDouble() / dim) * 2.0 * PI - phase).toFloat() * 4.5f)
                    x += 4
                }
                lineTo(dim.toFloat(), dim.toFloat())
                close()
            }
            c.drawPath(back, backWavePaint)

            val front = Path().apply {
                moveTo(0f, dim.toFloat())
                lineTo(0f, waterTop + 2f + sin(phase + 0.9).toFloat() * 4f)
                var x = 4
                while (x <= dim) {
                    lineTo(x.toFloat(), waterTop + 2f + sin((x.toDouble() / dim) * 2.0 * PI + phase + 0.9).toFloat() * 4f)
                    x += 4
                }
                lineTo(dim.toFloat(), dim.toFloat())
                close()
            }
            c.drawPath(front, frontWavePaint)
            c.restore()

            c.drawPath(drop, outlinePaint)
            c.drawText(label, cx, dim * 0.65f, textPaint)
            bmp
        }
    }

    /**
     * Tiny 2-frame live pulsing indicator dot for Compass & Torch ViewFlipper (< 2 KB total).
     */
    fun pulseDotFrames(palette: PixelPalette, size: Int = 16): List<Bitmap> =
        listOf(110, 255).map { a ->
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawCircle(
                size / 2f,
                size / 2f,
                size * 0.36f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.accent.toArgb()
                    alpha = a
                },
            )
            bmp
        }

    /**
     * Bold radial battery arc gauge for Compact Device Pulse widget.
     */
    fun batteryGaugeRing(
        context: Context,
        palette: PixelPalette,
        pct: Int,
        isCharging: Boolean,
        size: Int = 220,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val stroke = 20f
        val oval = RectF(stroke, stroke, size - stroke, size - stroke)
        val ratio = (pct / 100f).coerceIn(0.03f, 1f)

        c.drawArc(
            oval, 135f, 270f, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                alpha = 38
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            },
        )
        c.drawArc(
            oval, 135f, 270f * ratio, false,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isCharging) palette.sunColor.toArgb() else palette.accent.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            },
        )

        val tf = outfit(context)
        c.drawText(
            "$pct%",
            size / 2f,
            size / 2f + 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                textSize = 54f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        if (isCharging) {
            c.drawCircle(size / 2f, size * 0.78f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.sunColor.toArgb() })
        }
        return bmp
    }

    /**
     * Expressive filled water-drop level gauge for Hydration Quick Log widget.
     */
    fun hydrationDropGauge(
        context: Context,
        palette: PixelPalette,
        fillRatio: Float,
        mlValue: Int,
        size: Int = 220,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = size / 2f
        val drop = Path().apply {
            moveTo(cx, 18f)
            cubicTo(cx + 28f, 64f, size - 30f, 102f, size - 30f, 140f)
            cubicTo(size - 30f, 182f, cx + 38f, size - 16f, cx, size - 16f)
            cubicTo(cx - 38f, size - 16f, 30f, 182f, 30f, 140f)
            cubicTo(30f, 102f, cx - 28f, 64f, cx, 18f)
            close()
        }

        c.drawPath(
            drop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                alpha = 28
            },
        )
        c.save()
        c.clipPath(drop)
        val clamped = fillRatio.coerceIn(0.08f, 0.98f)
        val waterTop = size - (size - 28f) * clamped
        val wave = Path().apply {
            moveTo(0f, size.toFloat())
            lineTo(0f, waterTop)
            for (x in 0..size step 10) {
                lineTo(x.toFloat(), waterTop + sin((x / 36f) * PI).toFloat() * 7f)
            }
            lineTo(size.toFloat(), size.toFloat())
            close()
        }
        c.drawPath(wave, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb(); alpha = 210 })
        c.restore()

        c.drawPath(
            drop,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                alpha = 180
                style = Paint.Style.STROKE
                strokeWidth = 6f
            },
        )
        val tf = outfit(context)
        val label = if (mlValue >= 1000) String.format(java.util.Locale.US, "%.1fL", mlValue / 1000f) else "$mlValue"
        // High-contrast subtle pill behind reading
        c.drawRoundRect(
            RectF(cx - 52f, size * 0.56f - 24f, cx + 52f, size * 0.56f + 22f),
            22f, 22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb(); alpha = 195 },
        )
        c.drawText(
            label,
            cx,
            size * 0.56f + 11f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                textSize = 36f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        return bmp
    }

    /**
     * Segmented horizontal power bar for Battery Pill widget.
     */
    fun segmentedBatteryBar(
        palette: PixelPalette,
        pct: Int,
        isCharging: Boolean,
        width: Int = 260,
        height: Int = 28,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val segments = 8
        val gap = 6f
        val segW = (width - gap * (segments - 1)) / segments
        val lit = ((pct / 100f) * segments).toInt().coerceIn(if (pct > 0) 1 else 0, segments)
        for (i in 0 until segments) {
            val left = i * (segW + gap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (i < lit) {
                    if (isCharging) palette.sunColor.toArgb() else palette.accent.toArgb()
                } else {
                    palette.ink.toArgb()
                }
                alpha = if (i < lit) 255 else 42
            }
            c.drawRoundRect(RectF(left, 3f, left + segW, height - 3f), 8f, 8f, paint)
        }
        return bmp
    }
}
