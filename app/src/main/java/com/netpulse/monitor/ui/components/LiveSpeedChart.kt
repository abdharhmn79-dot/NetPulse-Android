package com.netpulse.monitor.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.netpulse.monitor.domain.model.SpeedSnapshot

@Composable
fun LiveSpeedChart(
    samples: List<SpeedSnapshot>,
    downloadColor: Color = MaterialTheme.colorScheme.primary,
    uploadColor: Color = MaterialTheme.colorScheme.secondary,
    height: Dp = 132.dp,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        val padTop = 8.dp.toPx()
        val padBottom = 6.dp.toPx()
        val chartH = (h - padTop - padBottom).coerceAtLeast(1f)

        // Draw subtle horizontal guide lines
        for (i in 0..3) {
            val y = padTop + (chartH / 3f) * i
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        if (samples.size < 2) return@Canvas

        val maxVal = samples.maxOfOrNull { maxOf(it.downloadBytesPerSec, it.uploadBytesPerSec) }
            ?.coerceAtLeast(10_240L) // minimum 10 KB/s scale
            ?.toFloat() ?: 10_240f

        val stepX = w / (samples.size - 1).coerceAtLeast(1)

        fun buildPaths(values: List<Float>): Pair<Path, Path> {
            val linePath = Path()
            val fillPath = Path()
            values.forEachIndexed { idx, value ->
                val x = idx * stepX
                val y = padTop + chartH * (1f - (value / maxVal).coerceIn(0f, 1f))
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, padTop + chartH)
                    fillPath.lineTo(x, y)
                } else {
                    val prevX = (idx - 1) * stepX
                    val prevY = padTop + chartH * (1f - (values[idx - 1] / maxVal).coerceIn(0f, 1f))
                    val ctrlX = (prevX + x) / 2f
                    linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                    fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                }
            }
            fillPath.lineTo((values.size - 1) * stepX, padTop + chartH)
            fillPath.close()
            return linePath to fillPath
        }

        val (dlLine, dlFill) = buildPaths(samples.map { it.downloadBytesPerSec.toFloat() })
        val (ulLine, ulFill) = buildPaths(samples.map { it.uploadBytesPerSec.toFloat() })

        // Download area + stroke
        drawPath(
            path = dlFill,
            brush = Brush.verticalGradient(
                colors = listOf(downloadColor.copy(alpha = 0.28f), downloadColor.copy(alpha = 0.01f)),
                startY = padTop,
                endY = padTop + chartH
            )
        )
        drawPath(
            path = dlLine,
            color = downloadColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Upload area + stroke
        drawPath(
            path = ulFill,
            brush = Brush.verticalGradient(
                colors = listOf(uploadColor.copy(alpha = 0.22f), uploadColor.copy(alpha = 0.01f)),
                startY = padTop,
                endY = padTop + chartH
            )
        )
        drawPath(
            path = ulLine,
            color = uploadColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
