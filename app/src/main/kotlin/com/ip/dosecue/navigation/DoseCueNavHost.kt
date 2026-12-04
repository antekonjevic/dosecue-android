package com.ip.dosecue.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.navOptions
import com.ip.dosecue.feature.dashboard.navigation.dashboardScreen
import com.ip.dosecue.feature.dashboard.navigation.navigateToDashboard
import com.ip.dosecue.feature.dose.navigation.doseScreen
import com.ip.dosecue.feature.history.navigation.historyScreen
import com.ip.dosecue.feature.medications.navigation.medicationsScreens
import com.ip.dosecue.feature.medications.navigation.navigateToAddMedication
import com.ip.dosecue.feature.medications.navigation.navigateToEditMedication
import com.ip.dosecue.feature.medications.navigation.navigateToMedicationList
import com.ip.dosecue.feature.onboarding.navigation.OnboardingRoute
import com.ip.dosecue.feature.onboarding.navigation.onboardingScreen
import com.ip.dosecue.feature.settings.navigation.settingsScreen

/**
 * The whole navigation graph. Feature modules don't know about each other; this is the one place
 * that decides where "add medication" or "settings" actually lead.
 */
@Composable
fun DoseCueNavHost(navController: NavHostController, startDestination: Any, modifier: Modifier = Modifier) {
    /** Leaves the current screen; if it was opened directly (deep link), falls back to the dashboard. */
    val navigateUpOrHome: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigateToDashboard(navOptions { popUpTo(0) { inclusive = true } })
        }
    }

    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        onboardingScreen(
            onAddMedication = navController::navigateToAddMedication,
            onFinished = {
                navController.navigateToDashboard(navOptions { popUpTo<OnboardingRoute> { inclusive = true } })
            },
        )
        dashboardScreen(onAddMedication = navController::navigateToAddMedication)
        historyScreen()
        settingsScreen(onNavigateToMedicationList = navController::navigateToMedicationList)
        medicationsScreens(
            onNavigateBack = navigateUpOrHome,
            onAddMedication = navController::navigateToAddMedication,
            onEditMedication = navController::navigateToEditMedication,
            // After the very first medication (from onboarding) go to the dashboard, not back.
            onMedicationSaved = {
                if (navController.previousBackStackEntry?.destination?.hasRoute<OnboardingRoute>() == true) {
                    navController.navigateToDashboard(navOptions { popUpTo(0) { inclusive = true } })
                } else {
                    navigateUpOrHome()
                }
            },
        )
        doseScreen(onNavigateBack = navigateUpOrHome)
    }
}
