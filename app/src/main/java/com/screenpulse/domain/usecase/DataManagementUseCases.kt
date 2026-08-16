package com.screenpulse.domain.usecase

import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.data.local.dao.UsageDao
import com.screenpulse.data.local.dao.AppLimitDao
import com.screenpulse.data.local.dao.FocusSessionDao
import com.screenpulse.core.util.WidgetUpdater
import javax.inject.Inject

class DeleteAllUsageDataUseCase @Inject constructor(
    private val usageDao: UsageDao,
    private val widgetUpdater: WidgetUpdater
) {
    suspend operator fun invoke() {
        usageDao.deleteAll()
        widgetUpdater.update()
    }
}

class ResetEverythingUseCase @Inject constructor(
    private val preferencesManager: UserPreferencesManager,
    private val usageDao: UsageDao,
    private val limitDao: AppLimitDao,
    private val focusDao: FocusSessionDao,
    private val widgetUpdater: WidgetUpdater
) {
    suspend operator fun invoke() {
        usageDao.deleteAll()
        limitDao.deleteAll()
        focusDao.deleteAll()
        
        // Reset preferences to defaults
        preferencesManager.clearAll()
        
        // Restore essential defaults that clearAll might have wiped too aggressively if not careful
        // but UserPreferencesManager.clearAll wipes the whole datastore.
        // We want to ensure onboarding shows again.
        preferencesManager.setOnboardingCompleted(false)
        
        widgetUpdater.update()
    }
}
