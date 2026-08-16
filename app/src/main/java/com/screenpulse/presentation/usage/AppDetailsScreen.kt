package com.screenpulse.presentation.usage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.screenpulse.core.designsystem.components.ScreenPulseButton
import com.screenpulse.core.designsystem.components.ScreenPulseCard
import com.screenpulse.core.designsystem.components.ScreenPulseOutlinedButton
import com.screenpulse.domain.model.AppLimitStatus
import com.screenpulse.domain.model.AppUsageSummary
import com.screenpulse.presentation.dashboard.SectionHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailsScreen(
    onBack: () -> Unit,
    viewModel: AppDetailsViewModel = hiltViewModel()
) {
    val appSummary by viewModel.appUsageSummary.collectAsState()
    val limitStatus by viewModel.limitStatus.collectAsState()
    val isExcluded by viewModel.isExcluded.collectAsState()
    var showLimitDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(appSummary?.appName ?: "App Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        if (appSummary == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    AppHeroSection(appSummary!!)
                }

                item {
                    SectionHeader(title = "USAGE STATISTICS")
                    UsageStatsGrid(appSummary!!)
                }

                item {
                    SectionHeader(title = "APP LIMIT")
                    LimitSection(
                        limitStatus = limitStatus,
                        onSetLimit = { showLimitDialog = true },
                        onRemoveLimit = { viewModel.removeLimit() }
                    )
                }

                item {
                    SectionHeader(title = "MANAGEMENT")
                    ExclusionSection(
                        isExcluded = isExcluded,
                        onToggle = { viewModel.toggleExclusion() }
                    )
                }
                
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }

    if (showLimitDialog) {
        LimitPickerDialog(
            onDismiss = { showLimitDialog = false },
            onLimitSelected = { durationMs ->
                viewModel.setLimit(durationMs)
                showLimitDialog = false
            }
        )
    }
}

@Composable
fun AppHeroSection(app: AppUsageSummary) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = app.appName.firstOrNull()?.toString() ?: "?",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = formatDuration(app.totalDurationMs),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Total usage today",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun UsageStatsGrid(app: AppUsageSummary) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatItem("Sessions", app.sessionCount.toString(), Modifier.weight(1f))
                StatItem("Longest", formatDuration(app.longestSessionMs), Modifier.weight(1f))
                StatItem("Avg. Session", formatDuration(app.totalDurationMs / app.sessionCount), Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun StatItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LimitSection(
    limitStatus: AppLimitStatus?,
    onSetLimit: () -> Unit,
    onRemoveLimit: () -> Unit
) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (limitStatus != null && limitStatus.appLimit.isEnabled) {
                val progress = (limitStatus.usedDurationMs.toFloat() / limitStatus.appLimit.limitDurationMs).coerceIn(0f, 1f)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(text = "Daily Limit", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = formatDuration(limitStatus.appLimit.limitDurationMs),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (limitStatus.isLimitReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (limitStatus.isLimitReached) "Limit reached" else "${formatDuration(limitStatus.appLimit.limitDurationMs - limitStatus.usedDurationMs)} remaining",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (limitStatus.isLimitReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                ScreenPulseOutlinedButton(onClick = onRemoveLimit, text = "Remove Limit")
            } else {
                Text(
                    text = "No limit set for this application.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                ScreenPulseButton(onClick = onSetLimit, text = "Set Daily Limit")
            }
        }
    }
}

@Composable
fun ExclusionSection(
    isExcluded: Boolean,
    onToggle: () -> Unit
) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Exclude from tracking", style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = "Sessions for this app will not be recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isExcluded, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
fun LimitPickerDialog(
    onDismiss: () -> Unit,
    onLimitSelected: (Long) -> Unit
) {
    val options = listOf(
        "15 minutes" to 15 * 60 * 1000L,
        "30 minutes" to 30 * 60 * 1000L,
        "1 hour" to 60 * 60 * 1000L,
        "2 hours" to 120 * 60 * 1000L
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Daily Limit") },
        text = {
            Column {
                options.forEach { (label, duration) ->
                    TextButton(
                        onClick = { onLimitSelected(duration) },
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

private fun formatDuration(ms: Long): String {
    val mins = ms / (1000 * 60)
    val hrs = mins / 60
    return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
}
