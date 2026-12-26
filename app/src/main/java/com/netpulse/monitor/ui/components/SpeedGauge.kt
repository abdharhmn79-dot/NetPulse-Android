package com.netpulse.monitor.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpeedGauge(
    progress: Float,
    valueText: String,
    unitText: String,
    subtitle: String,
    accentStart: Color = MaterialTheme.colorScheme.primary,
    accentEnd: Color = MaterialTheme.colorScheme.secondary,
    size: Dp = 210.dp,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 220f),
        label = "gauge_progress"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 15.dp.toPx()
            val inset = strokePx + 10.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val startAngle = 140f
            val sweepTotal = 260f

            // Subtle scale ticks
            val radius = (this.size.minDimension / 2f) - 4.dp.toPx()
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            for (i in 0..24) {
                val angleDeg = startAngle + (sweepTotal * (i / 24f))
                val rad = Math.toRadians(angleDeg.toDouble())
                val innerR = if (i % 6 == 0) radius - 10.dp.toPx() else radius - 5.dp.toPx()
                val start = Offset(
                    center.x + (cos(rad) * innerR).toFloat(),
                    center.y + (sin(rad) * innerR).toFloat()
                )
                val end = Offset(
                    center.x + (cos(rad) * radius).toFloat(),
                    center.y + (sin(rad) * radius).toFloat()
                )
                drawLine(
                    color = if (i / 24f <= animatedProgress) accentStart.copy(alpha = 0.85f) else tickColor,
                    start = start,
                    end = end,
                    strokeWidth = if (i % 6 == 0) 2.5.dp.toPx() else 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Track Arc
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active Arc with Gradient
            if (animatedProgress > 0.005f) {
                val activeSweep = sweepTotal * animatedProgress
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to accentStart,
                        0.5f to accentEnd,
                        1.0f to accentStart
                    ),
                    startAngle = startAngle,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Soft glow halo on arc tip
                val tipRad = Math.toRadians((startAngle + activeSweep).toDouble())
                val arcRadius = arcSize.width / 2f
                val tipCenter = Offset(
                    center.x + (cos(tipRad) * arcRadius).toFloat(),
                    center.y + (sin(tipRad) * arcRadius).toFloat()
                )
                drawCircle(
                    color = accentEnd.copy(alpha = 0.30f),
                    radius = strokePx * 0.9f,
                    center = tipCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = strokePx * 0.28f,
                    center = tipCenter
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 36.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unitText,
                style = MaterialTheme.typography.labelMedium,
                color = accentStart
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
