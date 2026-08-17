package com.screenpulse.presentation.dashboard

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.screenpulse.core.designsystem.components.PermissionCard
import com.screenpulse.core.designsystem.components.ScreenPulseCard
import com.screenpulse.core.designsystem.components.ScreenPulseTopBar
import com.screenpulse.domain.model.*
import java.util.*

@Composable
fun DashboardScreen(
    onAppClick: (String) -> Unit,
    onSetGoalClick: () -> Unit,
    onStartFocusClick: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val monitoringState by viewModel.monitoringState.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()
    val todaySummary by viewModel.todaySummary.collectAsState()
    val streakStatus by viewModel.streakStatus.collectAsState()
    val dailyGoalMs by viewModel.dailyGoalMs.collectAsState()
    val insights by viewModel.insights.collectAsState()
    val userName by viewModel.userName.collectAsState()

    Scaffold(
        topBar = { ScreenPulseTopBar(title = "ScreenPulse") }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Text(
                    text = getGreeting(userName),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            item {
                UsageOverviewCard(todaySummary?.totalDurationMs ?: 0L, dailyGoalMs)
            }

            streakStatus?.let {
                if (it.currentStreak > 0) {
                    item {
                        StreakCard(it)
                    }
                }
            }

            item {
                MonitoringStatusCard(
                    state = monitoringState,
                    onToggle = { viewModel.toggleMonitoring(it) },
                    onGrantUsage = {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                    onGrantOverlay = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        }
                    }
                )
            }

            if (monitoringState == MonitoringState.Running && activeSession != null) {
                item {
                    SectionHeader(title = "CURRENTLY USING")
                    CurrentAppCard(activeSession!!, onClick = { onAppClick(activeSession!!.packageName) })
                }
            }

            if (insights.isNotEmpty()) {
                item {
                    SectionHeader(title = "INSIGHTS")
                    insights.forEach { insight ->
                        InsightCard(insight)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            item {
                SectionHeader(title = "TOP APPS")
                if (todaySummary == null || todaySummary?.appSummaries?.isEmpty() == true) {
                    EmptyStateCard(message = "Start monitoring to see your top apps.")
                } else {
                    todaySummary?.appSummaries?.take(3)?.forEach { app ->
                        AppUsageRow(app, onClick = { onAppClick(app.packageName) })
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }

            item {
                SectionHeader(title = "QUICK ACTIONS")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ActionCard(
                        title = "Set Goal", 
                        modifier = Modifier.weight(1f),
                        onClick = onSetGoalClick
                    )
                    ActionCard(
                        title = "Start Focus", 
                        modifier = Modifier.weight(1f),
                        onClick = onStartFocusClick
                    )
                }
            }
            
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun UsageOverviewCard(totalMs: Long, goalMs: Long) {
    val progress = if (goalMs > 0) (totalMs.toFloat() / goalMs).coerceIn(0f, 2f) else 0f
    val hours = totalMs / (1000 * 60 * 60)
    val minutes = (totalMs / (1000 * 60)) % 60
    
    val remainingMs = goalMs - totalMs
    val isExceeded = remainingMs < 0

    ScreenPulseCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "TODAY",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${hours}h ${minutes}m",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "screen time",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(24.dp))
            LinearProgressIndicator(
                progress = { progress.coerceAtMost(1f) },
                modifier = Modifier.fillMaxWidth(),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                color = if (isExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isExceeded) {
                    "${formatDuration(Math.abs(remainingMs))} over goal"
                } else {
                    "${formatDuration(remainingMs)} remaining"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isExceeded) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StreakCard(streak: StreakStatus) {
    ScreenPulseCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "🔥",
                fontSize = 24.sp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${streak.currentStreak} DAY STREAK",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (streak.isGoalAchievedToday) "Goal achieved today!" else "Keep it going to maintain your streak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun InsightCard(insight: UsageInsight) {
    ScreenPulseCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = when(insight.priority) {
            InsightPriority.HIGH -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = insight.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (insight.priority == InsightPriority.HIGH) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = insight.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun AppUsageRow(app: AppUsageSummary, onClick: () -> Unit) {
    ScreenPulseCard(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Text(text = app.appName.firstOrNull()?.toString() ?: "?", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatDuration(app.totalDurationMs),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MonitoringStatusCard(
    state: MonitoringState,
    onToggle: (Boolean) -> Unit,
    onGrantUsage: () -> Unit,
    onGrantOverlay: () -> Unit
) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Monitoring",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when (state) {
                            is MonitoringState.Running -> "Active and tracking"
                            is MonitoringState.PermissionRequired -> "Permission needed"
                            is MonitoringState.OverlayPermissionRequired -> "Overlay permission needed"
                            is MonitoringState.Disabled -> "Disabled"
                            is MonitoringState.Starting -> "Starting..."
                            else -> "Initializing..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state !is MonitoringState.Disabled && state !is MonitoringState.Stopped,
                    onCheckedChange = onToggle
                )
            }

            when (state) {
                MonitoringState.PermissionRequired -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    PermissionCard(
                        title = "Usage Access Required",
                        description = "ScreenPulse needs usage access to track your screen time.",
                        buttonText = "Grant Usage Access",
                        onClick = onGrantUsage
                    )
                }
                MonitoringState.OverlayPermissionRequired -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    PermissionCard(
                        title = "Overlay Permission Required",
                        description = "Overlay permission is needed to show the real-time timer.",
                        buttonText = "Grant Overlay Permission",
                        onClick = onGrantOverlay
                    )
                }
                else -> {}
            }
        }
    }
}

@Composable
fun CurrentAppCard(session: ActiveSession, onClick: () -> Unit) {
    ScreenPulseCard(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        containerColor = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = session.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatDurationSeconds(session.durationSeconds),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    val mins = ms / (1000 * 60)
    val hrs = mins / 60
    return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
}

private fun formatDurationSeconds(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}

private fun getGreeting(name: String): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val base = when (hour) {
        in 0..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
    return if (name.isNotBlank()) "$base, $name 👋" else "$base 👋"
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
    )
}

@Composable
fun EmptyStateCard(message: String) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(24.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ActionCard(
    title: String, 
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ScreenPulseCard(
        modifier = modifier.clickable { onClick() },
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
