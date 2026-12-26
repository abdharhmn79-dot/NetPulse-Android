package com.netpulse.monitor.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.graphics.drawable.IconCompat
import com.netpulse.monitor.domain.model.SpeedUnit

/**
 * Generates crisp monochrome status bar icons showing real-time speed value + unit.
 */
object StatusBarIconGenerator {

    private var lastKey: String = ""
    private var lastIcon: IconCompat? = null

    fun createSpeedIcon(
        context: Context,
        totalBytesPerSec: Long,
        unit: SpeedUnit
    ): IconCompat {
        val (valueText, unitText) = FormatUtils.formatCompactSpeedParts(totalBytesPerSec, unit)
        val cacheKey = "$valueText|$unitText"
        val cached = lastIcon
        if (cacheKey == lastKey && cached != null) {
            return cached
        }

        val density = context.resources.displayMetrics.density.coerceAtLeast(1.5f)
        val sizePx = (24f * density).toInt().coerceIn(48, 128)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = if (valueText.length >= 4) sizePx * 0.44f else sizePx * 0.56f
        }

        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = sizePx * 0.30f
        }

        val centerX = sizePx / 2f
        val valueY = sizePx * 0.54f
        val unitY = sizePx * 0.90f

        canvas.drawText(valueText, centerX, valueY, valuePaint)
        canvas.drawText(unitText, centerX, unitY, unitPaint)

        return IconCompat.createWithBitmap(bitmap).also {
            lastKey = cacheKey
            lastIcon = it
        }
    }
}
