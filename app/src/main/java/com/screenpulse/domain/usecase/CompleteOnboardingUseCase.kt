package com.screenpulse.domain.usecase

import com.screenpulse.data.preferences.UserPreferencesManager
import javax.inject.Inject

class CompleteOnboardingUseCase @Inject constructor(
    private val preferencesManager: UserPreferencesManager
) {
    suspend operator fun invoke() {
        preferencesManager.setOnboardingCompleted(true)
    }
}