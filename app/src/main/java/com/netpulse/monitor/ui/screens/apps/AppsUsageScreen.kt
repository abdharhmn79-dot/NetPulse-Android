package com.netpulse.monitor.ui.screens.apps

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netpulse.monitor.R
import com.netpulse.monitor.domain.model.AppDataUsage
import com.netpulse.monitor.domain.model.AppSortOrder
import com.netpulse.monitor.domain.model.TimeRange
import com.netpulse.monitor.ui.components.AppIconImage
import com.netpulse.monitor.ui.components.GlassCard
import com.netpulse.monitor.ui.components.MetricPill
import com.netpulse.monitor.ui.components.PermissionBanner
import com.netpulse.monitor.ui.theme.AmberMobile
import com.netpulse.monitor.ui.theme.EmeraldUpload
import com.netpulse.monitor.util.FormatUtils
import com.netpulse.monitor.util.PermissionUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsUsageScreen(
    viewModel: AppsUsageViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasUsagePerm by remember { mutableStateOf(PermissionUtils.hasUsageStatsPermission(context)) }
    var selectedApp by remember { mutableStateOf<AppDataUsage?>(null) }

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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.apps_title),
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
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

        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearch(it) },
                placeholder = { Text(stringResource(R.string.search_apps)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Time Range Chips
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

        // Sort + System Toggle
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sorts = listOf(
                    AppSortOrder.TOTAL_DESC to R.string.sort_total,
                    AppSortOrder.MOBILE_DESC to R.string.sort_mobile,
                    AppSortOrder.WIFI_DESC to R.string.sort_wifi,
                    AppSortOrder.NAME_ASC to R.string.sort_name
                )
                items(sorts) { (sort, labelRes) ->
                    FilterChip(
                        selected = state.sortOrder == sort,
                        onClick = { viewModel.selectSort(sort) },
                        label = { Text(stringResource(labelRes)) }
                    )
                }
                item {
                    FilterChip(
                        selected = state.includeSystemApps,
                        onClick = { viewModel.toggleSystemApps(!state.includeSystemApps) },
                        label = { Text(stringResource(R.string.include_system)) }
                    )
                }
            }
        }

        if (state.isLoading) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        } else if (state.filteredApps.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        text = if (!hasUsagePerm) {
                            stringResource(R.string.no_usage_data)
                        } else {
                            stringResource(R.string.no_apps_found)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.filteredApps, key = { "${it.uid}-${it.packageName}" }) { app ->
                val share = (app.totalBytes.toFloat() / state.totalCombinedBytes.toFloat()).coerceIn(0f, 1f)
                GlassCard(
                    modifier = Modifier.clickable { selectedApp = app }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            packageName = app.packageName,
                            contentDescription = app.appName,
                            size = 44.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "W: ${FormatUtils.formatBytes(app.wifiTotalBytes)}  •  M: ${FormatUtils.formatBytes(app.mobileTotalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { share },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = FormatUtils.formatBytes(app.totalBytes),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = FormatUtils.formatPercent(share),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }

    // Per-App Details Bottom Sheet
    val appDetail = selectedApp
    if (appDetail != null) {
        ModalBottomSheet(onDismissRequest = { selectedApp = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconImage(
                        packageName = appDetail.packageName,
                        contentDescription = appDetail.appName,
                        size = 52.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = appDetail.appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = appDetail.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricPill(
                        icon = Icons.Rounded.Wifi,
                        label = stringResource(R.string.wifi),
                        value = FormatUtils.formatBytes(appDetail.wifiTotalBytes),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    MetricPill(
                        icon = Icons.Rounded.SignalCellularAlt,
                        label = stringResource(R.string.mobile_data),
                        value = FormatUtils.formatBytes(appDetail.mobileTotalBytes),
                        accent = AmberMobile,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.foreground),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatBytes(appDetail.foregroundBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmeraldUpload,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.background),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = FormatUtils.formatBytes(appDetail.backgroundBytes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberMobile,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val totalShare = (appDetail.totalBytes.toFloat() / state.totalCombinedBytes.toFloat()).coerceIn(0f, 1f)
                Text(
                    text = stringResource(R.string.share_of_total, FormatUtils.formatPercent(totalShare)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Button(
                    onClick = {
                        PermissionUtils.openAppDetailsSettings(context, appDetail.packageName)
                        selectedApp = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.open_app_info))
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}
