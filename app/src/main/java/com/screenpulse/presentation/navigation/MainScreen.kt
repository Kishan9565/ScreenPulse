package com.screenpulse.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.screenpulse.core.navigation.Screen
import com.screenpulse.presentation.dashboard.DashboardScreen
import com.screenpulse.presentation.focus.FocusScreen
import com.screenpulse.presentation.settings.*
import com.screenpulse.presentation.usage.AppDetailsScreen
import com.screenpulse.presentation.usage.UsageScreen

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val items = listOf(
        NavigationItem("Home", Screen.Dashboard.route, Icons.Default.Home),
        NavigationItem("Usage", Screen.Usage.route, Icons.Default.Info),
        NavigationItem("Focus", Screen.Focus.route, Icons.Default.Lock),
        NavigationItem("Settings", Screen.Settings.route, Icons.Default.Settings),
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    
    // Hide bottom bar for detail/sub-screens
    val showBottomBar = items.any { it.route == currentDestination?.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    items.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { Text(item.title) },
                            selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Dashboard.route,
            modifier = Modifier.padding(if (showBottomBar) innerPadding else PaddingValues(0.dp))
        ) {
            composable(Screen.Dashboard.route) { 
                DashboardScreen(
                    onAppClick = { pkg -> 
                        navController.navigate(Screen.AppDetails.createRoute(pkg))
                    },
                    onSetGoalClick = {
                        navController.navigate(Screen.Settings.route)
                    },
                    onStartFocusClick = {
                        navController.navigate(Screen.Focus.route)
                    }
                )
            }
            composable(Screen.Usage.route) { 
                UsageScreen(onAppClick = { pkg ->
                    navController.navigate(Screen.AppDetails.createRoute(pkg))
                }) 
            }
            composable(Screen.Focus.route) { FocusScreen() }
            composable(Screen.Settings.route) { 
                val settingsViewModel: SettingsViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                SettingsScreen(
                    onNavigateToExcludedApps = { navController.navigate(Screen.ExcludedApps.route) },
                    onNavigateToPermissions = { navController.navigate(Screen.Permissions.route) },
                    onNavigateToPrivacy = { navController.navigate(Screen.Privacy.route) },
                    onNavigateToAbout = { navController.navigate(Screen.About.route) },
                    viewModel = settingsViewModel
                ) 
            }
            
            composable(
                route = Screen.AppDetails.route,
                arguments = listOf(navArgument("packageName") { type = NavType.StringType })
            ) {
                AppDetailsScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.ExcludedApps.route) {
                ExcludedAppsScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.Permissions.route) {
                val settingsViewModel: SettingsViewModel = androidx.hilt.navigation.compose.hiltViewModel()
                PermissionsScreen(
                    onBack = { navController.popBackStack() },
                    viewModel = settingsViewModel
                )
            }

            composable(Screen.Privacy.route) {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }

            composable(Screen.About.route) {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

data class NavigationItem(val title: String, val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
