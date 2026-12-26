package com.netpulse.monitor.ui.screens.speedtest

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netpulse.monitor.R
import com.netpulse.monitor.domain.model.SpeedTestPhase
import com.netpulse.monitor.ui.components.GlassCard
import com.netpulse.monitor.ui.components.MetricPill
import com.netpulse.monitor.ui.components.SpeedGauge
import com.netpulse.monitor.ui.theme.AmberMobile
import com.netpulse.monitor.ui.theme.CoralAlert
import com.netpulse.monitor.ui.theme.EmeraldUpload
import com.netpulse.monitor.util.FormatUtils

@Composable
fun SpeedTestScreen(
    onBack: () -> Unit,
    viewModel: SpeedTestViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    val isRunning = state.phase == SpeedTestPhase.PING ||
        state.phase == SpeedTestPhase.DOWNLOAD ||
        state.phase == SpeedTestPhase.UPLOAD

    val statusText = when (state.phase) {
        SpeedTestPhase.IDLE -> stringResource(R.string.speed_test_idle)
        SpeedTestPhase.PING -> stringResource(R.string.speed_test_ping)
        SpeedTestPhase.DOWNLOAD -> stringResource(R.string.speed_test_download)
        SpeedTestPhase.UPLOAD -> stringResource(R.string.speed_test_upload)
        SpeedTestPhase.DONE -> stringResource(R.string.speed_test_done)
        SpeedTestPhase.ERROR -> stringResource(R.string.speed_test_error)
    }

    val displayedMbps = when (state.phase) {
        SpeedTestPhase.DOWNLOAD, SpeedTestPhase.UPLOAD -> state.currentSpeedMbps
        SpeedTestPhase.DONE -> state.downloadMbps
        else -> 0f
    }
    val gaugeProgress = (displayedMbps / 150f).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.speed_test_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        item {
            GlassCard {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SpeedGauge(
                        progress = gaugeProgress,
                        valueText = FormatUtils.formatMbps(displayedMbps),
                        unitText = "Mbps",
                        subtitle = if (state.phase == SpeedTestPhase.UPLOAD) {
                            stringResource(R.string.upload)
                        } else {
                            stringResource(R.string.download)
                        },
                        accentStart = if (state.phase == SpeedTestPhase.UPLOAD) {
                            EmeraldUpload
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        accentEnd = if (state.phase == SpeedTestPhase.UPLOAD) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            EmeraldUpload
                        },
                        size = 224.dp
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.phase == SpeedTestPhase.ERROR) {
                        CoralAlert
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                if (isRunning) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { state.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill(
                        icon = Icons.Rounded.Timer,
                        label = stringResource(R.string.ping),
                        value = if (state.pingMs > 0f) "${FormatUtils.formatMbps(state.pingMs)} ms" else "—",
                        accent = AmberMobile,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.NetworkCheck,
                        label = stringResource(R.string.jitter),
                        value = if (state.jitterMs > 0f) "${FormatUtils.formatMbps(state.jitterMs)} ms" else "—",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill(
                        icon = Icons.Rounded.ArrowDownward,
                        label = stringResource(R.string.download),
                        value = if (state.downloadMbps > 0f) "${FormatUtils.formatMbps(state.downloadMbps)} Mbps" else "—",
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.ArrowUpward,
                        label = stringResource(R.string.upload),
                        value = if (state.uploadMbps > 0f) "${FormatUtils.formatMbps(state.uploadMbps)} Mbps" else "—",
                        accent = EmeraldUpload,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))

                if (isRunning) {
                    OutlinedButton(
                        onClick = { viewModel.cancelTest() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(stringResource(R.string.cancel_test))
                    }
                } else {
                    Button(
                        onClick = { viewModel.startTest() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.start_test),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recent_results),
                    style = MaterialTheme.typography.titleMedium
                )
                if (history.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearHistory() }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                        Text(stringResource(R.string.clear_history))
                    }
                }
            }
        }

        if (history.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = stringResource(R.string.no_test_history),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(history, key = { it.id }) { item ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = item.networkType,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = FormatUtils.formatDateTime(item.timestampMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${FormatUtils.formatMbps(item.pingMs)} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmberMobile
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "↓ ${FormatUtils.formatMbps(item.downloadMbps)} Mbps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "↑ ${FormatUtils.formatMbps(item.uploadMbps)} Mbps",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldUpload,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}
