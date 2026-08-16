package com.screenpulse.presentation.usage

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
import com.screenpulse.core.designsystem.components.ScreenPulseCard
import com.screenpulse.core.designsystem.components.ScreenPulseTopBar
import com.screenpulse.core.designsystem.components.UsageBarChart
import com.screenpulse.domain.model.AppUsageSummary
import com.screenpulse.domain.model.DailyUsageSummary
import com.screenpulse.domain.model.MonthlyUsageSummary
import com.screenpulse.domain.model.WeeklyUsageSummary
import com.screenpulse.presentation.dashboard.AppUsageRow
import com.screenpulse.presentation.dashboard.EmptyStateCard
import com.screenpulse.presentation.dashboard.SectionHeader

@Composable
fun UsageScreen(
    onAppClick: (String) -> Unit,
    viewModel: UsageViewModel = hiltViewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Today", "Week", "Month")
    val todaySummary by viewModel.todaySummary.collectAsState()
    val weeklySummary by viewModel.weeklySummary.collectAsState()
    val monthlySummary by viewModel.monthlySummary.collectAsState()

    Scaffold(
        topBar = { ScreenPulseTopBar(title = "Usage Analytics") }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(text = title) }
                    )
                }
            }
            
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(vertical = 20.dp)
            ) {
                when (selectedTab) {
                    0 -> todaySummary?.let { summary ->
                        item {
                            TodayAnalytics(summary)
                        }
                        
                        if (summary.categorySummaries.isNotEmpty()) {
                            item {
                                SectionHeader(title = "CATEGORIES")
                                CategoryBreakdown(summary.categorySummaries)
                            }
                        }

                        item {
                            SectionHeader(title = "APPLICATIONS")
                        }
                        items(summary.appSummaries) { app ->
                            AppUsageRow(app = app, onClick = { onAppClick(app.packageName) })
                        }
                    } ?: item { EmptyStateCard(message = "No usage data for today yet.") }

                    1 -> weeklySummary?.let { summary ->
                        item {
                            WeeklyAnalytics(summary)
                        }
                        item {
                            SectionHeader(title = "DAILY BREAKDOWN")
                            WeeklyChart(summary)
                        }
                        
                        if (summary.categorySummaries.isNotEmpty()) {
                            item {
                                SectionHeader(title = "WEEKLY CATEGORIES")
                                CategoryBreakdown(summary.categorySummaries)
                            }
                        }
                    } ?: item { EmptyStateCard(message = "No usage data for this week yet.") }

                    2 -> monthlySummary?.let { summary ->
                        item {
                            MonthlyAnalytics(summary)
                        }
                        if (summary.categorySummaries.isNotEmpty()) {
                            item {
                                SectionHeader(title = "MONTHLY CATEGORIES")
                                CategoryBreakdown(summary.categorySummaries)
                            }
                        }
                        item {
                            SectionHeader(title = "TOP APPS THIS MONTH")
                        }
                        // Reuse the first app if any
                        summary.mostUsedApp?.let {
                            item { AppUsageRow(app = it, onClick = { onAppClick(it.packageName) }) }
                        }
                    } ?: item { EmptyStateCard(message = "No usage data for this month yet.") }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
fun TodayAnalytics(summary: DailyUsageSummary) {
    Column {
        Text(
            text = formatDuration(summary.totalDurationMs),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Total screen time today",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SmallStat(label = "Sessions", value = summary.sessionCount.toString())
            SmallStat(label = "Longest", value = formatDuration(summary.longestSessionDurationMs))
            SmallStat(label = "Avg. Session", value = formatDuration(summary.averageSessionDurationMs))
        }
    }
}

@Composable
fun CategoryBreakdown(categories: Map<String, Long>) {
    ScreenPulseCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val total = categories.values.sum().toFloat()
            categories.toList().sortedByDescending { it.second }.forEach { (name, duration) ->
                val progress = duration / total
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(text = name, style = MaterialTheme.typography.bodySmall)
                        Text(text = formatDuration(duration), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyAnalytics(summary: WeeklyUsageSummary) {
    Column {
        Text(
            text = formatDuration(summary.totalDurationMs),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Total this week",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Daily average: ${formatDuration(summary.dailyAverageMs)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun MonthlyAnalytics(summary: MonthlyUsageSummary) {
    Column {
        Text(
            text = formatDuration(summary.totalDurationMs),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Total this month",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "Daily average: ${formatDuration(summary.dailyAverageMs)}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun WeeklyChart(summary: WeeklyUsageSummary) {
    val days = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    val chartData = days.mapIndexed { index, day ->
        day to (summary.dayWiseUsage[index + 1] ?: 0L)
    }
    
    UsageBarChart(
        data = chartData,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
    )
}

@Composable
fun SmallStat(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

private fun formatDuration(ms: Long): String {
    val mins = ms / (1000 * 60)
    val hrs = mins / 60
    return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
}
