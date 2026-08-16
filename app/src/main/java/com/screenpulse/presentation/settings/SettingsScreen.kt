package com.screenpulse.presentation.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.screenpulse.core.designsystem.components.ScreenPulseCard
import com.screenpulse.core.designsystem.components.ScreenPulseTopBar
import com.screenpulse.core.util.BatteryUtils
import com.screenpulse.domain.model.MonitoringState
import kotlinx.coroutines.flow.collectLatest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    onNavigateToExcludedApps: () -> Unit,
    onNavigateToPermissions: () -> Unit,
    onNavigateToPrivacy: () -> Unit,
    onNavigateToAbout: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val overlayEnabled by viewModel.overlayEnabled.collectAsState()
    val dailyGoalMs by viewModel.dailyGoalMs.collectAsState()
    val monitoringState by viewModel.monitoringState.collectAsState()
    val hasUsageAccess = viewModel.hasUsageAccess()
    val hasOverlayPermission = viewModel.hasOverlayPermission()
    val isBatteryOptimized = !BatteryUtils.isBatteryOptimizationIgnored(context)
    
    var showGoalDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { viewModel.exportData(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.exportResult.collectLatest { result ->
            result.onSuccess {
                Toast.makeText(context, "Usage data exported successfully", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Scaffold(
        topBar = { ScreenPulseTopBar(title = "Settings") }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { SettingCategoryHeader(title = "Monitoring") }
            item { 
                SettingItem(
                    title = "Monitoring Service", 
                    value = when(monitoringState) {
                        MonitoringState.Running -> "Active"
                        MonitoringState.Disabled -> "Disabled"
                        MonitoringState.PermissionRequired -> "Setup Required"
                        else -> "Starting..."
                    },
                    trailing = {
                        Switch(
                            checked = monitoringState !is MonitoringState.Disabled && monitoringState !is MonitoringState.Stopped,
                            onCheckedChange = { viewModel.toggleMonitoring(it) },
                            modifier = Modifier.graphicsLayer(scaleX = 0.8f, scaleY = 0.8f)
                        )
                    }
                ) 
            }
            item { 
                SettingItem(
                    title = "Floating Timer", 
                    value = if (overlayEnabled) "Enabled" else "Disabled",
                    onClick = { viewModel.setOverlayEnabled(!overlayEnabled) },
                    trailing = {
                        Switch(
                            checked = overlayEnabled,
                            onCheckedChange = { viewModel.setOverlayEnabled(it) },
                            modifier = Modifier.graphicsLayer(scaleX = 0.8f, scaleY = 0.8f)
                        )
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SettingCategoryHeader(title = "System & Permissions") }
            item { 
                SettingItem(
                    title = "App Permissions", 
                    showArrow = true,
                    onClick = onNavigateToPermissions
                ) 
            }
            item {
                SettingItem(
                    title = "Battery Optimization",
                    value = if (isBatteryOptimized) "Optimized" else "Unrestricted",
                    isAction = isBatteryOptimized,
                    onClick = {
                        try {
                            context.startActivity(BatteryUtils.getBatteryOptimizationIntent(context))
                        } catch (e: Exception) {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SettingCategoryHeader(title = "Usage Configuration") }
            item { 
                SettingItem(
                    title = "Daily Goal", 
                    value = formatDuration(dailyGoalMs),
                    onClick = { showGoalDialog = true }
                ) 
            }
            item { 
                SettingItem(
                    title = "Excluded Apps", 
                    showArrow = true,
                    onClick = onNavigateToExcludedApps
                ) 
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SettingCategoryHeader(title = "Appearance") }
            item { SettingItem(title = "Theme", value = "System") }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SettingCategoryHeader(title = "Privacy & Data") }
            item { 
                SettingItem(
                    title = "Export Data (CSV)", 
                    showArrow = true,
                    onClick = {
                        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                        exportLauncher.launch("ScreenPulse_Export_$timestamp.csv")
                    }
                ) 
            }
            item { 
                SettingItem(
                    title = "Delete Usage Data", 
                    textColor = MaterialTheme.colorScheme.error,
                    onClick = { showDeleteConfirm = true }
                ) 
            }
            item { 
                SettingItem(
                    title = "Reset Everything", 
                    textColor = MaterialTheme.colorScheme.error,
                    onClick = { showResetConfirm = true }
                ) 
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
            item { SettingCategoryHeader(title = "About") }
            item { 
                SettingItem(
                    title = "Privacy Policy", 
                    showArrow = true,
                    onClick = onNavigateToPrivacy
                ) 
            }
            item { 
                SettingItem(
                    title = "About ScreenPulse", 
                    showArrow = true,
                    onClick = onNavigateToAbout
                ) 
            }
            item { SettingItem(title = "Version", value = "1.0.0") }
            
            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showGoalDialog) {
        GoalPickerDialog(
            onDismiss = { showGoalDialog = false },
            onGoalSelected = {
                viewModel.setDailyGoal(it)
                showGoalDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Delete Usage Data?") },
            text = { Text("All your recorded screen time history and session data will be permanently removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteAllUsageData()
                        showDeleteConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Reset Everything?") },
            text = { Text("This will clear all data, including history, app limits, goals, and settings. This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.resetEverything()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun GoalPickerDialog(
    onDismiss: () -> Unit,
    onGoalSelected: (Long) -> Unit
) {
    val options = listOf(
        "1 hour" to 60 * 60 * 1000L,
        "2 hours" to 2 * 60 * 60 * 1000L,
        "3 hours" to 3 * 60 * 60 * 1000L,
        "4 hours" to 4 * 60 * 60 * 1000L,
        "6 hours" to 6 * 60 * 60 * 1000L
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Daily Screen Time Goal") },
        text = {
            Column {
                options.forEach { (label, duration) ->
                    TextButton(
                        onClick = { onGoalSelected(duration) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SettingCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 8.dp)
    )
}

@Composable
fun SettingItem(
    title: String,
    value: String? = null,
    showArrow: Boolean = false,
    isAction: Boolean = false,
    textColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit = {},
    trailing: @Composable (() -> Unit)? = null
) {
    ScreenPulseCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = textColor
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (value != null) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isAction) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                }
                if (trailing != null) {
                    trailing()
                } else if (showArrow) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val mins = ms / (1000 * 60)
    val hrs = mins / 60
    return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
}
