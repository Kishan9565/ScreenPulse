package com.screenpulse.domain.usecase

import android.content.Context
import android.net.Uri
import com.screenpulse.core.util.AppCategoryManager
import com.screenpulse.domain.repository.UsageRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class ExportUsageDataUseCase @Inject constructor(
    private val repository: UsageRepository,
    private val categoryManager: AppCategoryManager,
    @ApplicationContext private val context: Context
) {
    suspend operator fun invoke(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sessions = repository.getAllUsage().first()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    // Header
                    writer.write("Date,App Name,Package Name,Start Time,End Time,Duration (ms),Category\n")

                    // Data Rows
                    sessions.forEach { session ->
                        val date = dateFormat.format(Date(session.date))
                        val startTime = timeFormat.format(Date(session.startTime))
                        val endTime = timeFormat.format(Date(session.endTime))
                        val category = categoryManager.getCategory(session.packageName).displayName
                        
                        val row = StringBuilder()
                        row.append(escapeCsv(date)).append(",")
                        row.append(escapeCsv(session.appName)).append(",")
                        row.append(escapeCsv(session.packageName)).append(",")
                        row.append(escapeCsv(startTime)).append(",")
                        row.append(escapeCsv(endTime)).append(",")
                        row.append(session.duration).append(",")
                        row.append(escapeCsv(category))
                        row.append("\n")
                        
                        writer.write(row.toString())
                    }
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(value: String): String {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\""
        }
        return value
    }
}
