package com.ip.dosecue.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Decides where the app starts: onboarding on first run, the dashboard afterwards. */
@HiltViewModel
class MainViewModel @Inject constructor(userPreferencesRepository: UserPreferencesRepository) : ViewModel() {

    val uiState: StateFlow<MainUiState> = userPreferencesRepository.userPreferences
        .map { prefs -> MainUiState.Ready(showOnboarding = !prefs.onboardingComplete) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState.Loading)
}

sealed interface MainUiState {
    data object Loading : MainUiState
    data class Ready(val showOnboarding: Boolean) : MainUiState
}
