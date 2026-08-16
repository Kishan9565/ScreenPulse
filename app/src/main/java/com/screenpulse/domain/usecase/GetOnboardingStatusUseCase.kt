package com.screenpulse.domain.usecase

import com.screenpulse.data.preferences.UserPreferencesManager
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetOnboardingStatusUseCase @Inject constructor(
    private val preferencesManager: UserPreferencesManager
) {
    operator fun invoke(): Flow<Boolean> = preferencesManager.onboardingCompleted
}