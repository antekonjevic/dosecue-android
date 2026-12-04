package com.ip.dosecue.feature.onboarding.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.ip.dosecue.feature.onboarding.OnboardingScreen
import com.ip.dosecue.feature.onboarding.OnboardingViewModel
import kotlinx.serialization.Serializable

@Serializable
data object OnboardingRoute

fun NavGraphBuilder.onboardingScreen(onAddMedication: () -> Unit, onFinished: () -> Unit) {
    composable<OnboardingRoute> {
        val viewModel: OnboardingViewModel = hiltViewModel()
        OnboardingScreen(
            onAddMedication = onAddMedication,
            onSkip = {
                viewModel.completeOnboarding()
                onFinished()
            },
        )
    }
}
