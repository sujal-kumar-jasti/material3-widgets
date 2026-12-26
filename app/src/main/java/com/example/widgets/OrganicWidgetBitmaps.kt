package com.example.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.ui.shapes.OrganicShapePaths
import com.example.ui.shapes.PixelPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object OrganicWidgetBitmaps {
    private const val SIZE = 360

    private fun outfitTypeface(context: Context): Typeface =
        runCatching { ResourcesCompat.getFont(context, R.font.outfit) }.getOrNull() ?: Typeface.DEFAULT_BOLD

    fun scallopedAnalogClock(context: Context, palette: PixelPalette, shapeId: String = "scallop"): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        c.drawPath(OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, SIZE.toFloat(), SIZE.toFloat()), bgPaint)

        val cal = Calendar.getInstance()
        val hour = cal.get(Calendar.HOUR)
        val min = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)

        val hourAngle = ((hour + min / 60f) / 12f) * 2.0 * PI - PI / 2.0
        val minAngle = (min / 60f) * 2.0 * PI - PI / 2.0
        val secAngle = (sec / 60f) * 2.0 * PI - PI / 2.0

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb()
            textSize = 24f
            typeface = outfitTypeface(context)
            textAlign = Paint.Align.CENTER
        }
        val dayText = SimpleDateFormat("EEE d", Locale.getDefault()).format(Date())
        c.drawText(dayText, cx, SIZE * 0.25f, datePaint)

        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            strokeWidth = 26f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(
            cx, cy,
            cx + (SIZE * 0.19f) * cos(hourAngle).toFloat(),
            cy + (SIZE * 0.19f) * sin(hourAngle).toFloat(),
            hourPaint,
        )

        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            strokeWidth = 20f
            strokeCap = Paint.Cap.ROUND
        }
        c.drawLine(
            cx, cy,
            cx + (SIZE * 0.28f) * cos(minAngle).toFloat(),
            cy + (SIZE * 0.28f) * sin(minAngle).toFloat(),
            minPaint,
        )

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.ink.toArgb() }
        c.drawCircle(
            cx + (SIZE * 0.32f) * cos(secAngle).toFloat(),
            cy + (SIZE * 0.32f) * sin(secAngle).toFloat(),
            11f,
            dotPaint,
        )

        c.drawCircle(cx, cy, 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() })
        return bmp
    }

    fun stackedPillClock(context: Context, palette: PixelPalette, shapeId: String = "pill"): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        c.drawPath(OrganicShapePaths.buildAndroidPath(shapeId, SIZE / 2f, SIZE / 2f, SIZE.toFloat(), SIZE.toFloat()), bgPaint)

        val now = Date()
        val hh = SimpleDateFormat("HH", Locale.getDefault()).format(now)
        val mm = SimpleDateFormat("mm", Locale.getDefault()).format(now)
        val day = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)

        val tf = outfitTypeface(context)
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.inkMuted.toArgb()
            textSize = 22f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            textSize = 104f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            textSize = 104f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }

        c.drawText(day, SIZE / 2f, SIZE * 0.23f, dayPaint)
        c.drawText(hh, SIZE / 2f, SIZE * 0.52f, numPaint)
        c.drawText(mm, SIZE / 2f, SIZE * 0.80f, minPaint)
        return bmp
    }

    fun pebbleWeather(
        context: Context,
        palette: PixelPalette,
        tempText: String,
        cityText: String,
        conditionLabel: String = "",
        weatherCode: Int = 0,
        isDay: Boolean = true,
        shapeId: String = "pebble",
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        c.drawPath(OrganicShapePaths.buildAndroidPath(shapeId, SIZE * 0.50f, SIZE * 0.49f, SIZE.toFloat(), SIZE.toFloat()), bgPaint)

        val tf = outfitTypeface(context)
        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            textSize = 96f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        c.drawText(tempText, SIZE * 0.50f, SIZE * 0.45f, tempPaint)

        val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accent.toArgb()
            textSize = 26f
            typeface = tf
            textAlign = Paint.Align.CENTER
        }
        val safeCity = cityText.take(16).ifBlank { "Weather" }
        c.drawText(safeCity, SIZE * 0.50f, SIZE * 0.56f, cityPaint)

        if (conditionLabel.isNotBlank()) {
            val condPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.inkMuted.toArgb()
                textSize = 18f
                typeface = tf
                textAlign = Paint.Align.CENTER
            }
            c.drawText(conditionLabel.take(18), SIZE * 0.50f, SIZE * 0.64f, condPaint)
        }

        // Dynamic day/night weather icon matching WMO code & Open-Meteo is_day
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.sunColor.toArgb() }
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFE7A3.toInt() }
        val bgCutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDay) palette.cloudColor.toArgb() else 0xFFD9E1F2.toInt()
        }
        val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF4FC3F7.toInt()
            strokeWidth = 7f
            strokeCap = Paint.Cap.ROUND
        }

        when (weatherCode) {
            0 -> {
                if (isDay) {
                    c.drawCircle(SIZE * 0.30f, SIZE * 0.75f, 38f, sunPaint)
                } else {
                    drawMoon(c, SIZE * 0.30f, SIZE * 0.75f, 34f, moonPaint, bgCutPaint)
                    drawStars(c, SIZE * 0.30f, SIZE * 0.75f, moonPaint)
                }
            }
            1, 2 -> {
                if (isDay) {
                    c.drawCircle(SIZE * 0.28f, SIZE * 0.70f, 34f, sunPaint)
                } else {
                    drawMoon(c, SIZE * 0.27f, SIZE * 0.69f, 29f, moonPaint, bgCutPaint)
                }
                drawCloud(c, SIZE * 0.36f, SIZE * 0.77f, 0.85f, cloudPaint)
            }
            3, 45, 48 -> {
                drawCloud(c, SIZE * 0.34f, SIZE * 0.76f, 0.95f, cloudPaint)
            }
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> {
                drawCloud(c, SIZE * 0.34f, SIZE * 0.73f, 0.88f, cloudPaint)
                c.drawLine(SIZE * 0.28f, SIZE * 0.82f, SIZE * 0.25f, SIZE * 0.89f, rainPaint)
                c.drawLine(SIZE * 0.37f, SIZE * 0.82f, SIZE * 0.34f, SIZE * 0.89f, rainPaint)
            }
            71, 73, 75 -> {
                drawCloud(c, SIZE * 0.34f, SIZE * 0.73f, 0.88f, cloudPaint)
                val snowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cloudColor.toArgb() }
                c.drawCircle(SIZE * 0.28f, SIZE * 0.86f, 7f, snowPaint)
                c.drawCircle(SIZE * 0.38f, SIZE * 0.87f, 7f, snowPaint)
            }
            95, 96, 99 -> {
                drawCloud(c, SIZE * 0.34f, SIZE * 0.72f, 0.88f, cloudPaint)
                val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = palette.sunColor.toArgb()
                    strokeWidth = 9f
                    strokeCap = Paint.Cap.ROUND
                }
                c.drawLine(SIZE * 0.35f, SIZE * 0.80f, SIZE * 0.31f, SIZE * 0.87f, boltPaint)
                c.drawLine(SIZE * 0.31f, SIZE * 0.87f, SIZE * 0.37f, SIZE * 0.91f, boltPaint)
            }
            else -> {
                if (isDay) {
                    c.drawCircle(SIZE * 0.28f, SIZE * 0.71f, 34f, sunPaint)
                } else {
                    drawMoon(c, SIZE * 0.27f, SIZE * 0.70f, 29f, moonPaint, bgCutPaint)
                }
                drawCloud(c, SIZE * 0.36f, SIZE * 0.78f, 0.85f, cloudPaint)
            }
        }
        return bmp
    }

    private fun drawMoon(c: Canvas, cx: Float, cy: Float, r: Float, moonPaint: Paint, cutPaint: Paint) {
        c.drawCircle(cx, cy, r, moonPaint)
        c.drawCircle(cx + r * 0.42f, cy - r * 0.22f, r * 0.84f, cutPaint)
    }

    private fun drawStars(c: Canvas, cx: Float, cy: Float, paint: Paint) {
        c.drawCircle(cx + 38f, cy - 26f, 4.5f, paint)
        c.drawCircle(cx + 50f, cy - 4f, 3.2f, paint)
        c.drawCircle(cx - 44f, cy - 18f, 3.5f, paint)
    }

    private fun drawCloud(c: Canvas, cx: Float, cy: Float, scale: Float, paint: Paint) {
        c.drawRoundRect(
            RectF(cx - 56f * scale, cy - 12f * scale, cx + 56f * scale, cy + 28f * scale),
            24f * scale, 24f * scale, paint,
        )
        c.drawCircle(cx - 18f * scale, cy - 10f * scale, 26f * scale, paint)
        c.drawCircle(cx + 16f * scale, cy - 6f * scale, 22f * scale, paint)
    }

    fun cloverBackground(palette: PixelPalette, shapeId: String = "clover"): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() }
        c.drawPath(OrganicShapePaths.buildAndroidPath(shapeId, SIZE / 2f, SIZE / 2f, SIZE.toFloat(), SIZE.toFloat()), paint)
        return bmp
    }

    fun dotMatrixCard(
        context: Context,
        palette: PixelPalette,
        title: String,
        bigValue: String,
        batteryPct: Int,
        filledDots: Int,
        shapeId: String = "cookie",
        drawCardBg: Boolean = true,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        if (drawCardBg) {
            c.drawPath(
                OrganicShapePaths.buildAndroidPath(shapeId, SIZE / 2f, SIZE / 2f, SIZE.toFloat(), SIZE.toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
            )
        }

        val tf = outfitTypeface(context)
        c.drawText(
            title.uppercase(),
            SIZE / 2f, 82f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                textSize = 19f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        c.drawText(
            bigValue,
            SIZE / 2f, 148f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                textSize = 62f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )

        val gap = 30f
        val startX = SIZE / 2f - gap * 3f
        val startY = 186f
        val activeCount = filledDots.coerceIn(0, 21)
        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            alpha = 40
        }
        for (row in 0 until 3) {
            for (col in 0 until 7) {
                val idx = row * 7 + col
                c.drawCircle(
                    startX + col * gap,
                    startY + row * gap,
                    9.5f,
                    if (idx < activeCount) onPaint else offPaint,
                )
            }
        }

        val pillRect = RectF(72f, 276f, SIZE - 72f, 304f)
        c.drawRoundRect(pillRect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.ink.toArgb()
            alpha = 32
        })
        val fillW = pillRect.left + pillRect.width() * (batteryPct.coerceIn(5, 100) / 100f)
        c.drawRoundRect(
            RectF(pillRect.left, pillRect.top, fillW, pillRect.bottom),
            14f, 14f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent.toArgb() },
        )
        return bmp
    }

    fun focusDial(
        context: Context,
        palette: PixelPalette,
        formattedElapsed: String,
        isRunning: Boolean,
        shapeId: String = "circle",
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cx = SIZE / 2f
        val cy = SIZE / 2f

        c.drawPath(
            OrganicShapePaths.buildAndroidPath(shapeId, cx, cy, SIZE.toFloat(), SIZE.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.surface.toArgb() },
        )

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isRunning) palette.accent.toArgb() else palette.inkMuted.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = 9f
            alpha = if (isRunning) 230 else 80
        }
        c.drawCircle(cx, cy, SIZE * 0.34f, ringPaint)

        val tf = outfitTypeface(context)
        c.drawText(
            if (isRunning) "RUNNING" else "FOCUS",
            cx, cy - 36f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.accent.toArgb()
                textSize = 22f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        c.drawText(
            formattedElapsed,
            cx, cy + 32f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.ink.toArgb()
                textSize = 68f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        return bmp
    }

    fun worldClockTile(
        context: Context,
        palette: PixelPalette,
        city: String,
        time: String,
        day: String,
        alternate: Boolean = false,
        shapeId: String = "squircle",
    ): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = if (alternate) palette.surfaceAlt else palette.surface
        c.drawPath(
            OrganicShapePaths.buildAndroidPath(shapeId, SIZE / 2f, SIZE / 2f, SIZE.toFloat(), SIZE.toFloat()),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg.toArgb() },
        )
        val tf = outfitTypeface(context)
        c.drawText(
            city.take(14),
            SIZE / 2f, SIZE * 0.31f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.inkMuted.toArgb()
                textSize = 26f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        c.drawText(
            time,
            SIZE / 2f, SIZE * 0.58f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (alternate) palette.accent.toArgb() else palette.ink.toArgb()
                textSize = 86f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        c.drawText(
            day,
            SIZE / 2f, SIZE * 0.74f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = palette.inkMuted.toArgb()
                textSize = 24f
                typeface = tf
                textAlign = Paint.Align.CENTER
            },
        )
        return bmp
    }
}
