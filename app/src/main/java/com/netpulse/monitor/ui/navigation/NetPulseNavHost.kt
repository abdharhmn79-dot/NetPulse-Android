package com.netpulse.monitor.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.netpulse.monitor.R
import com.netpulse.monitor.ui.screens.apps.AppsUsageScreen
import com.netpulse.monitor.ui.screens.dashboard.DashboardScreen
import com.netpulse.monitor.ui.screens.settings.SettingsScreen
import com.netpulse.monitor.ui.screens.speedtest.SpeedTestScreen
import com.netpulse.monitor.ui.screens.usage.UsageScreen

sealed class NetPulseRoute(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector? = null
) {
    data object Dashboard : NetPulseRoute("dashboard", R.string.nav_dashboard, Icons.Rounded.Speed)
    data object Usage : NetPulseRoute("usage", R.string.nav_usage, Icons.Rounded.DataUsage)
    data object Apps : NetPulseRoute("apps", R.string.nav_apps, Icons.Rounded.Apps)
    data object Settings : NetPulseRoute("settings", R.string.nav_settings, Icons.Rounded.Settings)
    data object SpeedTest : NetPulseRoute("speed_test", R.string.nav_speed_test, null)
}

private val bottomNavItems = listOf(
    NetPulseRoute.Dashboard,
    NetPulseRoute.Usage,
    NetPulseRoute.Apps,
    NetPulseRoute.Settings
)

@Composable
fun NetPulseNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = bottomNavItems.any { it.route == currentDestination?.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        val icon = item.icon ?: return@forEach
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, contentDescription = stringResource(item.labelRes)) },
                            label = { Text(stringResource(item.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NetPulseRoute.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NetPulseRoute.Dashboard.route) {
                DashboardScreen(
                    onOpenSpeedTest = { navController.navigate(NetPulseRoute.SpeedTest.route) }
                )
            }
            composable(NetPulseRoute.Usage.route) {
                UsageScreen()
            }
            composable(NetPulseRoute.Apps.route) {
                AppsUsageScreen()
            }
            composable(NetPulseRoute.Settings.route) {
                SettingsScreen()
            }
            composable(NetPulseRoute.SpeedTest.route) {
                SpeedTestScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
