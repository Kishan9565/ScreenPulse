package com.screenpulse.presentation.focus

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.screenpulse.core.designsystem.components.ScreenPulseButton
import com.screenpulse.core.designsystem.components.ScreenPulseCard
import com.screenpulse.core.designsystem.components.ScreenPulseOutlinedButton
import com.screenpulse.core.designsystem.components.ScreenPulseTopBar
import com.screenpulse.data.local.entity.FocusSessionEntity
import com.screenpulse.presentation.dashboard.SectionHeader

@Composable
fun FocusScreen(
    viewModel: FocusViewModel = hiltViewModel()
) {
    val isFocusActive by viewModel.isFocusActive.collectAsState()
    val remainingSeconds by viewModel.remainingSeconds.collectAsState()
    val focusHistory by viewModel.focusHistory.collectAsState()
    val totalFocusTime by viewModel.totalFocusTime.collectAsState()

    Scaffold(
        topBar = { ScreenPulseTopBar(title = "Focus Mode") }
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
                    text = if (isFocusActive) "Stay focused. You can do this!" else "Stay focused on what matters.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                FocusTimerCard(
                    isFocusActive = isFocusActive,
                    remainingSeconds = remainingSeconds,
                    onStart = { viewModel.startFocus(it) },
                    onStop = { viewModel.stopFocus() }
                )
            }

            if (!isFocusActive) {
                item {
                    SectionHeader(title = "STATISTICS")
                    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Total Focus Time", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = formatDuration(totalFocusTime),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                item {
                    SectionHeader(title = "RECENT SESSIONS")
                    if (focusHistory.isEmpty()) {
                        ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No recent focus sessions.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            focusHistory.take(5).forEach { session ->
                                FocusSessionItem(session)
                            }
                        }
                    }
                }
            }
            
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun FocusTimerCard(
    isFocusActive: Boolean,
    remainingSeconds: Long,
    onStart: (Int) -> Unit,
    onStop: () -> Unit
) {
    var selectedDuration by remember { mutableIntStateOf(25) }

    ScreenPulseCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isFocusActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f) 
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isFocusActive) formatTimer(remainingSeconds) else "%02d:00".format(selectedDuration),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Bold,
                color = if (isFocusActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            
            if (!isFocusActive) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(15, 25, 45, 60).forEach { mins ->
                        FilterChip(
                            selected = selectedDuration == mins,
                            onClick = { selectedDuration = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
                ScreenPulseButton(onClick = { onStart(selectedDuration) }, text = "Start Focus")
            } else {
                Spacer(modifier = Modifier.height(24.dp))
                ScreenPulseOutlinedButton(onClick = onStop, text = "Stop Focus")
            }
        }
    }
}

@Composable
fun FocusSessionItem(session: FocusSessionEntity) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = if (session.isCompleted) "Completed Session" else "Interrupted",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatDate(session.startTime),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formatDuration(session.durationMs),
                style = MaterialTheme.typography.bodyMedium,
                color = if (session.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

private fun formatTimer(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%02d:%02d".format(mins, secs)
}

private fun formatDuration(ms: Long): String {
    val mins = ms / (1000 * 60)
    val hrs = mins / 60
    return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
}

private fun formatDate(timestamp: Long): String {
    val date = java.util.Date(timestamp)
    val format = java.text.SimpleDateFormat("MMM dd, HH:mm", java.util.Locale.getDefault())
    return format.format(date)
}
