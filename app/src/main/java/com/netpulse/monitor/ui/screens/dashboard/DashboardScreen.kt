package com.netpulse.monitor.ui.screens.dashboard

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netpulse.monitor.R
import com.netpulse.monitor.domain.model.ConnectionType
import com.netpulse.monitor.service.FloatingSpeedOverlayService
import com.netpulse.monitor.service.SpeedMonitorService
import com.netpulse.monitor.ui.components.GlassCard
import com.netpulse.monitor.ui.components.LiveSpeedChart
import com.netpulse.monitor.ui.components.MetricPill
import com.netpulse.monitor.ui.components.PermissionBanner
import com.netpulse.monitor.ui.components.SpeedGauge
import com.netpulse.monitor.ui.components.StatusDotBadge
import com.netpulse.monitor.ui.theme.AmberMobile
import com.netpulse.monitor.ui.theme.EmeraldUpload
import com.netpulse.monitor.util.FormatUtils
import com.netpulse.monitor.util.PermissionUtils
import kotlin.math.log10

@Composable
fun DashboardScreen(
    onOpenSpeedTest: () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasUsagePerm by remember { mutableStateOf(PermissionUtils.hasUsageStatsPermission(context)) }
    var hasNotifPerm by remember { mutableStateOf(PermissionUtils.hasNotificationPermission(context)) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted && state.settings.monitorEnabled) {
            SpeedMonitorService.start(context)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePerm = PermissionUtils.hasUsageStatsPermission(context)
                hasNotifPerm = PermissionUtils.hasNotificationPermission(context)
                viewModel.refreshSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val totalSpeed = state.liveSpeed.downloadBytesPerSec + state.liveSpeed.uploadBytesPerSec
    val (gaugeValue, gaugeUnit) = FormatUtils.formatCompactSpeedParts(
        totalSpeed,
        state.settings.speedUnit
    )
    // Logarithmic gauge scale so 50 KB/s, 1 MB/s, and 100 MB/s all look visually expressive
    val gaugeProgress = if (totalSpeed <= 0L) 0f else {
        (log10((totalSpeed / 1024.0) + 1.0) / 5.0).toFloat().coerceIn(0.03f, 1f)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.dashboard_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusDotBadge(
                    text = if (state.isServiceRunning) {
                        stringResource(R.string.status_monitoring)
                    } else {
                        stringResource(R.string.status_paused)
                    },
                    active = state.isServiceRunning
                )
            }
        }

        // Permission Banners
        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionBanner(
                    title = stringResource(R.string.perm_notif_title),
                    description = stringResource(R.string.perm_notif_desc),
                    actionLabel = stringResource(R.string.grant),
                    onGrantClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )
            }
        }

        if (!hasUsagePerm) {
            item {
                PermissionBanner(
                    title = stringResource(R.string.perm_usage_title),
                    description = stringResource(R.string.perm_usage_desc),
                    actionLabel = stringResource(R.string.grant),
                    onGrantClick = { PermissionUtils.openUsageAccessSettings(context) }
                )
            }
        }

        // Hero Speed Gauge Card
        item {
            GlassCard {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    SpeedGauge(
                        progress = gaugeProgress,
                        valueText = gaugeValue,
                        unitText = gaugeUnit,
                        subtitle = if (state.networkDetails.isConnected) {
                            state.networkDetails.networkLabel
                        } else {
                            stringResource(R.string.disconnected)
                        },
                        size = 216.dp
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
                        value = FormatUtils.formatSpeed(
                            state.liveSpeed.downloadBytesPerSec,
                            state.settings.speedUnit
                        ),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.ArrowUpward,
                        label = stringResource(R.string.upload),
                        value = FormatUtils.formatSpeed(
                            state.liveSpeed.uploadBytesPerSec,
                            state.settings.speedUnit
                        ),
                        accent = EmeraldUpload,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill(
                        icon = Icons.Rounded.TrendingUp,
                        label = stringResource(R.string.peak_speed),
                        value = FormatUtils.formatSpeed(
                            state.peakDownloadBytesPerSec,
                            state.settings.speedUnit
                        ),
                        accent = AmberMobile,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.Speed,
                        label = stringResource(R.string.avg_speed),
                        value = FormatUtils.formatSpeed(
                            state.averageDownloadBytesPerSec,
                            state.settings.speedUnit
                        ),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (state.isServiceRunning) {
                            viewModel.setMonitorEnabled(false)
                            SpeedMonitorService.stop(context)
                        } else {
                            viewModel.setMonitorEnabled(true)
                            SpeedMonitorService.start(context)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = if (state.isServiceRunning) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    }
                ) {
                    Icon(
                        imageVector = if (state.isServiceRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (state.isServiceRunning) {
                            stringResource(R.string.stop_monitor)
                        } else {
                            stringResource(R.string.start_monitor)
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                OutlinedButton(
                    onClick = onOpenSpeedTest,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NetworkCheck,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.run_speed_test),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        // Floating Bubble Quick Toggle
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!PermissionUtils.hasOverlayPermission(context)) {
                            PermissionUtils.openOverlaySettings(context)
                        } else {
                            val next = !state.settings.overlayEnabled
                            viewModel.setOverlayEnabled(next)
                            if (next) {
                                FloatingSpeedOverlayService.start(context)
                            } else {
                                FloatingSpeedOverlayService.stop(context)
                            }
                        }
                    },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.floating_widget),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (state.settings.overlayEnabled) {
                                    stringResource(R.string.enabled)
                                } else {
                                    stringResource(R.string.disabled)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusDotBadge(
                        text = if (state.settings.overlayEnabled) {
                            stringResource(R.string.enabled)
                        } else {
                            stringResource(R.string.disabled)
                        },
                        active = state.settings.overlayEnabled
                    )
                }
            }
        }

        // Real-Time Dual Stream Chart
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.live_traffic),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        LegendDot(
                            label = stringResource(R.string.download),
                            color = MaterialTheme.colorScheme.primary
                        )
                        LegendDot(
                            label = stringResource(R.string.upload),
                            color = EmeraldUpload
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                LiveSpeedChart(samples = state.recentSamples)
            }
        }

        // Today's Usage Summary
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.today_usage),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = FormatUtils.formatBytes(state.todayUsage.combinedTotalBytes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill(
                        icon = Icons.Rounded.Wifi,
                        label = stringResource(R.string.wifi),
                        value = FormatUtils.formatBytes(state.todayUsage.wifiTotalBytes),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.SignalCellularAlt,
                        label = stringResource(R.string.mobile_data),
                        value = FormatUtils.formatBytes(state.todayUsage.mobileTotalBytes),
                        accent = AmberMobile,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Connection Details Card
        item {
            val details = state.networkDetails
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (details.connectionType == ConnectionType.WIFI) {
                                Icons.Rounded.Wifi
                            } else {
                                Icons.Rounded.Router
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.connection_details),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (details.isVpnActive) {
                        StatusDotBadge(
                            text = stringResource(R.string.vpn_active),
                            active = true,
                            activeColor = AmberMobile
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                DetailRow(
                    label = stringResource(R.string.network_type),
                    value = details.networkLabel.ifBlank { stringResource(R.string.disconnected) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
                DetailRow(
                    label = stringResource(R.string.signal_strength),
                    value = details.signalStrengthDbm?.let { "$it dBm (${details.signalLevel}/4)" } ?: "—"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
                DetailRow(
                    label = stringResource(R.string.link_speed),
                    value = details.linkSpeedMbps?.let { "$it Mbps" } ?: "—"
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                )
                DetailRow(
                    label = stringResource(R.string.local_ip),
                    value = details.localIp ?: "—"
                )
                if (details.isVpnActive) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = AmberMobile,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.vpn_active),
                            style = MaterialTheme.typography.bodySmall,
                            color = AmberMobile
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
