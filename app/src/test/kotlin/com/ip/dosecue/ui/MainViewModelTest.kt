package com.ip.dosecue.ui

import app.cash.turbine.test
import com.ip.dosecue.core.model.UserPreferences
import com.ip.dosecue.core.testing.MainDispatcherRule
import com.ip.dosecue.core.testing.repository.FakeUserPreferencesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `first run starts with onboarding`() = runTest {
        MainViewModel(FakeUserPreferencesRepository()).uiState.test {
            assertEquals(MainUiState.Loading, awaitItem())
            assertEquals(MainUiState.Ready(showOnboarding = true), awaitItem())
        }
    }

    @Test
    fun `after onboarding the app starts on the dashboard`() = runTest {
        MainViewModel(FakeUserPreferencesRepository(UserPreferences(onboardingComplete = true))).uiState.test {
            assertEquals(MainUiState.Loading, awaitItem())
            assertEquals(MainUiState.Ready(showOnboarding = false), awaitItem())
        }
    }
}
