package com.screenpulse.core.util

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.screenpulse.presentation.widget.ScreenPulseWidget
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetUpdater @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun update() {
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(ScreenPulseWidget::class.java)
        ids.forEach { id ->
            ScreenPulseWidget().update(context, id)
        }
    }
}
