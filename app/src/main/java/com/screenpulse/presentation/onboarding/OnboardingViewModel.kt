package com.screenpulse.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.screenpulse.data.preferences.UserPreferencesManager
import com.screenpulse.domain.usecase.CompleteOnboardingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
    private val preferencesManager: UserPreferencesManager
) : ViewModel() {

    private val _name = MutableStateFlow("")
    val name = _name.asStateFlow()

    fun onNameChange(newName: String) {
        _name.value = newName
    }

    fun onOnboardingComplete() {
        viewModelScope.launch {
            preferencesManager.setUserName(_name.value)
            completeOnboardingUseCase()
        }
    }
}
