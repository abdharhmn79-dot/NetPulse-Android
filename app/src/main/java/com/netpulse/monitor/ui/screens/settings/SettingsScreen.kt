package com.netpulse.monitor.ui.screens.settings

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.netpulse.monitor.BuildConfig
import com.netpulse.monitor.R
import com.netpulse.monitor.domain.model.AppLanguage
import com.netpulse.monitor.domain.model.SpeedUnit
import com.netpulse.monitor.domain.model.ThemeMode
import com.netpulse.monitor.service.FloatingSpeedOverlayService
import com.netpulse.monitor.ui.components.GlassCard
import com.netpulse.monitor.ui.theme.CoralAlert
import com.netpulse.monitor.util.CsvExporter
import com.netpulse.monitor.util.PermissionUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showMonthlyDialog by remember { mutableStateOf(false) }
    var showDailyDialog by remember { mutableStateOf(false) }
    var showCycleDayDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Monitoring Section
        item {
            SectionTitle(stringResource(R.string.section_monitoring))
            Spacer(Modifier.height(6.dp))
            GlassCard {
                SwitchSettingRow(
                    title = stringResource(R.string.setting_start_boot),
                    subtitle = stringResource(R.string.setting_start_boot_desc),
                    checked = settings.startOnBoot,
                    onCheckedChange = { viewModel.setStartOnBoot(it) }
                )
                SettingDivider()
                Text(
                    text = stringResource(R.string.setting_unit),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.speedUnit == SpeedUnit.BYTES,
                        onClick = { viewModel.setSpeedUnit(SpeedUnit.BYTES) },
                        label = { Text(stringResource(R.string.unit_bytes)) }
                    )
                    FilterChip(
                        selected = settings.speedUnit == SpeedUnit.BITS,
                        onClick = { viewModel.setSpeedUnit(SpeedUnit.BITS) },
                        label = { Text(stringResource(R.string.unit_bits)) }
                    )
                }
                SettingDivider()
                Text(
                    text = "${stringResource(R.string.setting_interval)}: ${settings.refreshIntervalMs / 1000}s",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1000L, 2000L, 3000L).forEach { ms ->
                        FilterChip(
                            selected = settings.refreshIntervalMs == ms,
                            onClick = { viewModel.setRefreshInterval(ms) },
                            label = { Text("${ms / 1000}s") }
                        )
                    }
                }
            }
        }

        // Notification & Overlay Section
        item {
            SectionTitle(stringResource(R.string.section_notification))
            Spacer(Modifier.height(6.dp))
            GlassCard {
                SwitchSettingRow(
                    title = stringResource(R.string.setting_show_icon),
                    subtitle = stringResource(R.string.setting_show_icon_desc),
                    checked = settings.showStatusBarIcon,
                    onCheckedChange = { viewModel.setShowStatusBarIcon(it) }
                )
                SettingDivider()
                SwitchSettingRow(
                    title = stringResource(R.string.setting_show_daily),
                    subtitle = stringResource(R.string.setting_show_daily_desc),
                    checked = settings.showDailyUsageInNotification,
                    onCheckedChange = { viewModel.setShowDailyInNotification(it) }
                )
                SettingDivider()
                SwitchSettingRow(
                    title = stringResource(R.string.setting_overlay),
                    subtitle = stringResource(R.string.setting_overlay_desc),
                    checked = settings.overlayEnabled,
                    onCheckedChange = { checked ->
                        if (checked && !PermissionUtils.hasOverlayPermission(context)) {
                            PermissionUtils.openOverlaySettings(context)
                        } else {
                            viewModel.setOverlayEnabled(checked)
                            if (checked) {
                                FloatingSpeedOverlayService.start(context)
                            } else {
                                FloatingSpeedOverlayService.stop(context)
                            }
                        }
                    }
                )
                SettingDivider()
                Text(
                    text = "${stringResource(R.string.setting_overlay_opacity)}: ${(settings.overlayOpacity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = settings.overlayOpacity,
                    onValueChange = { viewModel.setOverlayOpacity(it) },
                    valueRange = 0.4f..1.0f
                )
            }
        }

        // Data Plan & Alerts Section
        item {
            SectionTitle(stringResource(R.string.section_plan))
            Spacer(Modifier.height(6.dp))
            GlassCard {
                ClickableValueRow(
                    title = stringResource(R.string.setting_monthly_quota),
                    value = "${settings.monthlyMobileLimitGb} GB",
                    onClick = { showMonthlyDialog = true }
                )
                SettingDivider()
                ClickableValueRow(
                    title = stringResource(R.string.setting_daily_alert),
                    value = "${settings.dailyMobileAlertMb} MB",
                    onClick = { showDailyDialog = true }
                )
                SettingDivider()
                ClickableValueRow(
                    title = stringResource(R.string.setting_cycle_day),
                    value = "${settings.billingCycleStartDay}",
                    onClick = { showCycleDayDialog = true }
                )
                SettingDivider()
                Text(
                    text = "${stringResource(R.string.setting_alert_threshold)}: ${settings.alertThresholdPercent}%",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = settings.alertThresholdPercent.toFloat(),
                    onValueChange = { viewModel.setAlertThreshold(it.roundToInt()) },
                    valueRange = 50f..100f,
                    steps = 9
                )
            }
        }

        // Appearance & Language Section
        item {
            SectionTitle(stringResource(R.string.section_appearance))
            Spacer(Modifier.height(6.dp))
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.setting_theme), style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.DARK,
                        onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                        label = { Text(stringResource(R.string.theme_dark)) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.LIGHT,
                        onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                        label = { Text(stringResource(R.string.theme_light)) }
                    )
                    FilterChip(
                        selected = settings.themeMode == ThemeMode.SYSTEM,
                        onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                        label = { Text(stringResource(R.string.theme_system)) }
                    )
                }
                SettingDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.setting_language), style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.language == AppLanguage.SYSTEM,
                        onClick = { viewModel.setLanguage(AppLanguage.SYSTEM) },
                        label = { Text(stringResource(R.string.lang_system)) }
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ARABIC,
                        onClick = { viewModel.setLanguage(AppLanguage.ARABIC) },
                        label = { Text(stringResource(R.string.lang_ar)) }
                    )
                    FilterChip(
                        selected = settings.language == AppLanguage.ENGLISH,
                        onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                        label = { Text(stringResource(R.string.lang_en)) }
                    )
                }
            }
        }

        // Data & Permissions Section
        item {
            SectionTitle(stringResource(R.string.section_data))
            Spacer(Modifier.height(6.dp))
            GlassCard {
                ActionIconRow(
                    icon = Icons.Rounded.Notifications,
                    title = stringResource(R.string.perm_notif_title),
                    subtitle = stringResource(R.string.perm_notif_desc),
                    onClick = { PermissionUtils.openNotificationSettings(context) }
                )
                SettingDivider()
                ActionIconRow(
                    icon = Icons.Rounded.BatterySaver,
                    title = stringResource(R.string.setting_battery),
                    subtitle = stringResource(R.string.setting_battery_desc),
                    onClick = { PermissionUtils.openBatteryOptimizationSettings(context) }
                )
                SettingDivider()
                ActionIconRow(
                    icon = Icons.Rounded.FileDownload,
                    title = stringResource(R.string.setting_export),
                    subtitle = "CSV • 30 days",
                    onClick = {
                        scope.launch {
                            val (daily, apps) = viewModel.getExportPayload()
                            val intent = CsvExporter.exportUsageReport(context, daily, apps)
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
                    }
                )
                SettingDivider()
                ActionIconRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = stringResource(R.string.setting_clear_db),
                    subtitle = stringResource(R.string.setting_clear_db_desc),
                    tint = CoralAlert,
                    onClick = {
                        viewModel.clearHistory()
                        Toast.makeText(
                            context,
                            context.getString(R.string.cleared_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            )
        }
    }

    if (showMonthlyDialog) {
        NumberInputDialog(
            title = stringResource(R.string.setting_monthly_quota),
            initialValue = settings.monthlyMobileLimitGb.toString(),
            onDismiss = { showMonthlyDialog = false },
            onSave = { raw ->
                raw.toFloatOrNull()?.let { viewModel.setMonthlyLimitGb(it) }
                showMonthlyDialog = false
            }
        )
    }

    if (showDailyDialog) {
        NumberInputDialog(
            title = stringResource(R.string.setting_daily_alert),
            initialValue = settings.dailyMobileAlertMb.toString(),
            onDismiss = { showDailyDialog = false },
            onSave = { raw ->
                raw.toIntOrNull()?.let { viewModel.setDailyAlertMb(it) }
                showDailyDialog = false
            }
        )
    }

    if (showCycleDayDialog) {
        NumberInputDialog(
            title = stringResource(R.string.setting_cycle_day),
            initialValue = settings.billingCycleStartDay.toString(),
            onDismiss = { showCycleDayDialog = false },
            onSave = { raw ->
                raw.toIntOrNull()?.let { viewModel.setBillingCycleDay(it) }
                showCycleDayDialog = false
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    )
}

@Composable
private fun SwitchSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ClickableValueRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ActionIconRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = if (tint == CoralAlert) CoralAlert else MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NumberInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var input by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp)
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(input.trim()) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
