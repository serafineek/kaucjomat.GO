package com.kaucjomat.go.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Renderuje bitmapę pinezki kaucjomatu ze zdjęciem w środku i kolorową otoczką statusu
 * dla warstwy SymbolLayer w MapLibre.
 */
object MachinePinRenderer {

    fun pinImageId(
        machine: Machine,
        isSelected: Boolean,
        hasPhotoBitmap: Boolean = false,
    ): String =
        "pin_${machine.id}_${machine.status.dbValue}_${machine.fillPct}_${isSelected}_$hasPhotoBitmap"

    fun compactPinImageId(
        fallbackDrawableRes: Int,
        status: MachineStatus,
    ): String =
        "pin_compact_${fallbackDrawableRes}_${status.dbValue}"

    fun renderCompactPinBitmap(
        context: Context,
        status: MachineStatus,
        iconBitmap: Bitmap? = null,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val circleRadius = 15f * density
        val size = (circleRadius * 2f + 6f * density).roundToInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val statusColor = pinColorInt(status)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.8f * density
        }
        val cx = size / 2f
        val cy = size / 2f
        canvas.drawCircle(cx, cy, circleRadius, fillPaint)
        canvas.drawCircle(cx, cy, circleRadius, strokePaint)

        val innerRadius = (circleRadius - 3f * density).coerceAtLeast(5f * density)
        drawCircleIcon(canvas, cx, cy, innerRadius, density, iconBitmap, status)
        return bitmap
    }

    fun renderPinBitmap(
        context: Context,
        machine: Machine,
        isSelected: Boolean,
        photoBitmap: Bitmap? = null,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val label = "${machine.code} (${machine.fillPct}%)"

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val pillPaddingX = 10f * density
        val pillHeight = 20f * density
        val pillWidth = textPaint.measureText(label) + pillPaddingX * 2f
        val circleRadius = (if (isSelected) 22f else 19f) * density
        val gap = 4f * density

        val width = maxOf(pillWidth, circleRadius * 2f + 10f * density).roundToInt()
        val height = (pillHeight + gap + circleRadius * 2f + 8f * density).roundToInt()

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val statusColor = pinColorInt(machine.status)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (if (isSelected) 2.8f else 2f) * density
        }

        val centerX = width / 2f
        val pillLeft = centerX - pillWidth / 2f
        val pillRect = RectF(pillLeft, 2f * density, pillLeft + pillWidth, 2f * density + pillHeight)
        val pillRadius = pillHeight / 2f

        canvas.drawRoundRect(pillRect, pillRadius, pillRadius, fillPaint)
        canvas.drawRoundRect(pillRect, pillRadius, pillRadius, strokePaint)

        val textBaseline = pillRect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, centerX, textBaseline, textPaint)

        val circleCenterY = pillRect.bottom + gap + circleRadius
        // Zewnętrzna biała poświata + kolorowa otoczka statusu wokół zdjęcia
        canvas.drawCircle(centerX, circleCenterY, circleRadius, fillPaint)
        canvas.drawCircle(centerX, circleCenterY, circleRadius, strokePaint)

        val ringThickness = (if (isSelected) 4f else 3.5f) * density
        val innerRadius = (circleRadius - ringThickness).coerceAtLeast(6f * density)
        drawCircleIcon(canvas, centerX, circleCenterY, innerRadius, density, photoBitmap, machine.status)

        return bitmap
    }

    private fun drawCircleIcon(
        canvas: Canvas,
        centerX: Float,
        circleCenterY: Float,
        innerRadius: Float,
        density: Float,
        photoBitmap: Bitmap?,
        status: MachineStatus,
    ) {
        if (photoBitmap != null && !photoBitmap.isRecycled) {
            val innerWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(centerX, circleCenterY, innerRadius, innerWhite)

            val clipPath = Path().apply {
                addCircle(centerX, circleCenterY, innerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)

            val cropSize = min(photoBitmap.width, photoBitmap.height)
            val srcLeft = (photoBitmap.width - cropSize) / 2
            val srcTop = (photoBitmap.height - cropSize) / 2
            val srcRect = Rect(srcLeft, srcTop, srcLeft + cropSize, srcTop + cropSize)
            val dstRect = RectF(
                centerX - innerRadius,
                circleCenterY - innerRadius,
                centerX + innerRadius,
                circleCenterY + innerRadius,
            )
            canvas.drawBitmap(photoBitmap, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()

            val innerOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 1.4f * density
            }
            canvas.drawCircle(centerX, circleCenterY, innerRadius, innerOutline)
        } else {
            val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = (innerRadius * 0.9f).coerceAtLeast(10f * density)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val glyph = when (status) {
                MachineStatus.WORKING -> "♻"
                MachineStatus.ALMOST_FULL -> "!"
                MachineStatus.FULL, MachineStatus.FAULT -> "✕"
            }
            val glyphY = circleCenterY - (glyphPaint.descent() + glyphPaint.ascent()) / 2f
            canvas.drawText(glyph, centerX, glyphY, glyphPaint)
        }
    }

    private fun pinColorInt(status: MachineStatus): Int =
        when (status) {
            MachineStatus.WORKING -> 0xFF1B6D3D.toInt()
            MachineStatus.ALMOST_FULL -> 0xFFD97706.toInt()
            MachineStatus.FULL, MachineStatus.FAULT -> 0xFFBA1A1A.toInt()
        }
}
