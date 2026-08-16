package com.screenpulse.presentation.widget

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.screenpulse.MainActivity
import com.screenpulse.domain.model.AppUsageSummary
import com.screenpulse.domain.repository.UsageRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.util.Calendar

class ScreenPulseWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(100.dp, 100.dp),
            DpSize(200.dp, 100.dp),
            DpSize(200.dp, 200.dp)
        )
    )

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun usageRepository(): UsageRepository
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appContext = context.applicationContext ?: context
        val entryPoint = EntryPointAccessors.fromApplication(appContext, WidgetEntryPoint::class.java)
        val repository = entryPoint.usageRepository()
        
        val today = getStartOfDay()
        val sessions = repository.getDailyUsage(today).first()
        val totalMs = sessions.sumOf { it.duration }
        
        val appSummaries = sessions.groupBy { it.packageName }
            .map { (packageName, appSessions) ->
                AppUsageSummary(
                    packageName = packageName,
                    appName = appSessions.first().appName,
                    totalDurationMs = appSessions.sumOf { it.duration },
                    sessionCount = appSessions.size,
                    lastUsed = appSessions.maxOf { it.endTime }
                )
            }.sortedByDescending { it.totalDurationMs }

        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                if (size.width < 150.dp) {
                    SmallWidgetContent(totalMs)
                } else if (size.height < 150.dp) {
                    MediumHorizontalWidgetContent(totalMs, appSummaries.firstOrNull())
                } else {
                    LargeWidgetContent(totalMs, appSummaries.take(3))
                }
            }
        }
    }

    @Composable
    private fun SmallWidgetContent(totalMs: Long) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .padding(8.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            Text(
                text = "SCREEN TIME",
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = formatTime(totalMs),
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            )
        }
    }

    @Composable
    private fun MediumHorizontalWidgetContent(totalMs: Long, topApp: AppUsageSummary?) {
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .padding(12.dp)
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "TOTAL TODAY",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Text(
                    text = formatTime(totalMs),
                    style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                )
            }
            if (topApp != null) {
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column {
                    Text(
                        text = "TOP APP",
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = topApp.appName,
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    )
                    Text(
                        text = formatTime(topApp.totalDurationMs),
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp)
                    )
                }
            }
        }
    }

    @Composable
    private fun LargeWidgetContent(totalMs: Long, topApps: List<AppUsageSummary>) {
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .padding(16.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Text(
                text = "TODAY'S USAGE",
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            )
            Text(
                text = formatTime(totalMs),
                style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = GlanceModifier.height(12.dp))
            topApps.forEach { app ->
                Row(
                    modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Text(
                        text = app.appName,
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp)
                    )
                    Text(
                        text = formatTime(app.totalDurationMs),
                        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }

    private fun formatTime(ms: Long): String {
        val mins = ms / (1000 * 60)
        val hrs = mins / 60
        return if (hrs > 0) "${hrs}h ${mins % 60}m" else "${mins}m"
    }

    private fun getStartOfDay(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
