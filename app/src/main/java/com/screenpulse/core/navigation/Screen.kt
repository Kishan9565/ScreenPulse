package com.screenpulse.core.navigation

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Main : Screen("main")
    
    // Bottom Nav Items
    object Dashboard : Screen("dashboard")
    object Usage : Screen("usage")
    object Focus : Screen("focus")
    object Settings : Screen("settings")

    // Details & Settings
    object AppDetails : Screen("app_details/{packageName}") {
        fun createRoute(packageName: String) = "app_details/$packageName"
    }
    object ExcludedApps : Screen("excluded_apps")
    object Permissions : Screen("permissions")
    object Privacy : Screen("privacy")
    object About : Screen("about")
}