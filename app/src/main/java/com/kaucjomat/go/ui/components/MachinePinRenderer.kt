package com.kaucjomat.go.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import com.kaucjomat.go.domain.model.Machine
import com.kaucjomat.go.domain.model.MachineStatus
import kotlin.math.roundToInt

/**
 * Renderuje bitmapę pinezki kaucjomatu dla warstwy SymbolLayer w MapLibre.
 */
object MachinePinRenderer {

    fun pinImageId(machine: Machine, isSelected: Boolean): String =
        "pin_${machine.id}_${machine.status.dbValue}_${machine.fillPct}_$isSelected"

    fun renderPinBitmap(
        context: Context,
        machine: Machine,
        isSelected: Boolean,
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
        val circleRadius = (if (isSelected) 16f else 14f) * density
        val gap = 4f * density

        val width = maxOf(pillWidth, circleRadius * 2f + 8f * density).roundToInt()
        val height = (pillHeight + gap + circleRadius * 2f + 6f * density).roundToInt()

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = pinColorInt(machine.status)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = (if (isSelected) 3f else 2f) * density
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
        canvas.drawCircle(centerX, circleCenterY, circleRadius, fillPaint)
        canvas.drawCircle(centerX, circleCenterY, circleRadius, strokePaint)

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 13f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val glyph = when (machine.status) {
            MachineStatus.WORKING -> "♻"
            MachineStatus.ALMOST_FULL -> "!"
            MachineStatus.FULL, MachineStatus.FAULT -> "✕"
        }
        val glyphY = circleCenterY - (glyphPaint.descent() + glyphPaint.ascent()) / 2f
        canvas.drawText(glyph, centerX, glyphY, glyphPaint)

        return bitmap
    }

    private fun pinColorInt(status: MachineStatus): Int =
        when (status) {
            MachineStatus.WORKING -> 0xFF1B6D3D.toInt()
            MachineStatus.ALMOST_FULL -> 0xFFD97706.toInt()
            MachineStatus.FULL, MachineStatus.FAULT -> 0xFFBA1A1A.toInt()
        }
}
