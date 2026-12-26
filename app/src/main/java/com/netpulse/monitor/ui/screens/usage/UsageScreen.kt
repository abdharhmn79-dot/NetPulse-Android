package com.netpulse.monitor.ui.screens.usage

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.netpulse.monitor.domain.model.NetworkFilter
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.ui.components.GlassCard
import com.netpulse.monitor.ui.components.MetricPill
import com.netpulse.monitor.ui.components.PermissionBanner
import com.netpulse.monitor.ui.components.UsageBarChart
import com.netpulse.monitor.ui.theme.AmberMobile
import com.netpulse.monitor.ui.theme.CoralAlert
import com.netpulse.monitor.util.CsvExporter
import com.netpulse.monitor.util.FormatUtils
import com.netpulse.monitor.util.PermissionUtils
import kotlinx.coroutines.launch

@Composable
fun UsageScreen(
    viewModel: UsageViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasUsagePerm by remember { mutableStateOf(PermissionUtils.hasUsageStatsPermission(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsagePerm = PermissionUtils.hasUsageStatsPermission(context)
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val limitBytes = (state.settings.monthlyMobileLimitGb * 1024f * 1024f * 1024f)
        .toLong()
        .coerceAtLeast(1L)
    val usedFraction = (state.cycleTotals.mobileTotalBytes.toFloat() / limitBytes.toFloat())
        .coerceIn(0f, 1f)
    val remainingBytes = (limitBytes - state.cycleTotals.mobileTotalBytes).coerceAtLeast(0L)
    val overThreshold = (usedFraction * 100f) >= state.settings.alertThresholdPercent

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.usage_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                Row {
                    IconButton(onClick = {
                        scope.launch {
                            val apps = viewModel.getAppsForExport()
                            val intent = CsvExporter.exportUsageReport(
                                context = context,
                                dailyList = state.dailyBreakdown,
                                appList = apps
                            )
                            if (intent != null) {
                                context.startActivity(intent)
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.export_empty),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = stringResource(R.string.export_csv))
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                    }
                }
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

        // Monthly Plan Quota Card
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.monthly_plan),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = stringResource(R.string.days_left, state.daysRemainingInCycle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${FormatUtils.formatBytes(state.cycleTotals.mobileTotalBytes)} / ${FormatUtils.formatBytes(limitBytes)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (overThreshold) CoralAlert else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = FormatUtils.formatPercent(usedFraction),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (overThreshold) CoralAlert else AmberMobile
                    )
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { usedFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (overThreshold) CoralAlert else AmberMobile,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${stringResource(R.string.remaining)}: ${FormatUtils.formatBytes(remainingBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(
                            R.string.projected_usage,
                            FormatUtils.formatBytes(state.projectedMonthlyMobileBytes)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Time Range Selector Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val ranges = listOf(
                    TimeRange.TODAY to R.string.range_today,
                    TimeRange.LAST_7_DAYS to R.string.range_7d,
                    TimeRange.LAST_30_DAYS to R.string.range_30d,
                    TimeRange.BILLING_CYCLE to R.string.range_cycle
                )
                items(ranges) { (range, labelRes) ->
                    FilterChip(
                        selected = state.selectedRange == range,
                        onClick = { viewModel.selectRange(range) },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
            }
        }

        // Summary Totals + Filter
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill(
                        icon = Icons.Rounded.Wifi,
                        label = stringResource(R.string.wifi),
                        value = FormatUtils.formatBytes(state.totals.wifiTotalBytes),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.SignalCellularAlt,
                        label = stringResource(R.string.mobile_data),
                        value = FormatUtils.formatBytes(state.totals.mobileTotalBytes),
                        accent = AmberMobile,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.selectedFilter == NetworkFilter.ALL,
                        onClick = { viewModel.selectFilter(NetworkFilter.ALL) },
                        label = { Text(stringResource(R.string.filter_all)) }
                    )
                    FilterChip(
                        selected = state.selectedFilter == NetworkFilter.WIFI,
                        onClick = { viewModel.selectFilter(NetworkFilter.WIFI) },
                        label = { Text(stringResource(R.string.wifi)) }
                    )
                    FilterChip(
                        selected = state.selectedFilter == NetworkFilter.MOBILE,
                        onClick = { viewModel.selectFilter(NetworkFilter.MOBILE) },
                        label = { Text(stringResource(R.string.mobile_data)) }
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (state.dailyBreakdown.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_usage_data),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    UsageBarChart(
                        items = state.dailyBreakdown,
                        filter = state.selectedFilter
                    )
                }
            }
        }

        // Daily Breakdown List
        if (state.dailyBreakdown.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.daily_breakdown),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            item {
                GlassCard {
                    state.dailyBreakdown.reversed().forEachIndexed { idx, day ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = day.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(64.dp)
                            )
                            Text(
                                text = "W: ${FormatUtils.formatBytes(day.wifiBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "M: ${FormatUtils.formatBytes(day.mobileBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberMobile
                            )
                            Text(
                                text = FormatUtils.formatBytes(day.totalBytes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (idx < state.dailyBreakdown.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}
