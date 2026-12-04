package com.ip.dosecue.feature.dashboard.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.ip.dosecue.feature.dashboard.DashboardScreen
import kotlinx.serialization.Serializable

/** Type-safe route: arguments, if any, are the properties of this class. */
@Serializable
data object DashboardRoute

fun NavController.navigateToDashboard(navOptions: NavOptions? = null) = navigate(DashboardRoute, navOptions)

fun NavGraphBuilder.dashboardScreen(onAddMedication: () -> Unit) {
    composable<DashboardRoute> {
        DashboardScreen(onAddMedication = onAddMedication)
    }
}
