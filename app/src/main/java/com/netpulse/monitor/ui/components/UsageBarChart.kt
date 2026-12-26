package com.netpulse.monitor.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.netpulse.monitor.domain.model.DailyUsage
import com.netpulse.monitor.domain.model.NetworkFilter
import com.netpulse.monitor.ui.theme.AmberMobile

@Composable
fun UsageBarChart(
    items: List<DailyUsage>,
    filter: NetworkFilter,
    wifiColor: Color = MaterialTheme.colorScheme.primary,
    mobileColor: Color = AmberMobile,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val maxBytes = items.maxOfOrNull { item ->
        when (filter) {
            NetworkFilter.ALL -> item.totalBytes
            NetworkFilter.WIFI -> item.wifiBytes
            NetworkFilter.MOBILE -> item.mobileBytes
        }
    }?.coerceAtLeast(1L)?.toFloat() ?: 1f

    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(155.dp)
        ) {
            val count = items.size
            val slotW = size.width / count.toFloat()
            val barW = (slotW * 0.56f).coerceIn(4.dp.toPx(), 24.dp.toPx())
            val maxH = size.height - 8.dp.toPx()

            items.forEachIndexed { idx, item ->
                val x = slotW * idx + (slotW - barW) / 2f

                // Track background
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 4.dp.toPx()),
                    size = Size(barW, maxH),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )

                val wifiVal = if (filter == NetworkFilter.MOBILE) 0f else item.wifiBytes.toFloat()
                val mobileVal = if (filter == NetworkFilter.WIFI) 0f else item.mobileBytes.toFloat()

                val wifiH = (wifiVal / maxBytes) * maxH
                val mobileH = (mobileVal / maxBytes) * maxH

                var currentBottom = 4.dp.toPx() + maxH

                if (mobileH > 1f) {
                    drawRoundRect(
                        color = mobileColor,
                        topLeft = Offset(x, currentBottom - mobileH),
                        size = Size(barW, mobileH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                    currentBottom -= (mobileH + 2.dp.toPx())
                }
                if (wifiH > 1f) {
                    val drawH = wifiH.coerceAtMost(currentBottom - 4.dp.toPx()).coerceAtLeast(1f)
                    drawRoundRect(
                        color = wifiColor,
                        topLeft = Offset(x, currentBottom - drawH),
                        size = Size(barW, drawH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                    )
                }
            }
        }

        // Show sparse labels so bars stay clean and readable
        val step = when {
            items.size <= 7 -> 1
            items.size <= 15 -> 2
            else -> 5
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items.forEachIndexed { index, item ->
                val show = index % step == 0 || index == items.lastIndex
                Text(
                    text = if (show) item.label else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}
