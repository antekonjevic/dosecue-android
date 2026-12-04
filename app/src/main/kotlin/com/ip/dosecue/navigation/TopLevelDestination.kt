package com.ip.dosecue.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import com.ip.dosecue.R
import com.ip.dosecue.feature.dashboard.navigation.DashboardRoute
import com.ip.dosecue.feature.history.navigation.HistoryRoute
import com.ip.dosecue.feature.settings.navigation.SettingsRoute

/** The destinations reachable from the bottom bar. */
enum class TopLevelDestination(val route: Any, @StringRes val labelRes: Int, val icon: ImageVector) {
    DASHBOARD(DashboardRoute, R.string.nav_home, Icons.Default.Home),
    HISTORY(HistoryRoute, R.string.nav_history, Icons.Default.DateRange),
    SETTINGS(SettingsRoute, R.string.nav_settings, Icons.Default.Settings),
}

/**
 * Switches to a bottom-bar tab. Each tab keeps its state, and the back stack never holds more than
 * the dashboard and the current tab: Back from any tab returns to the dashboard, and Back again
 * leaves the app.
 *
 * This pops up to the dashboard, not to the graph's start destination. On a first run the graph
 * starts at onboarding, which is removed once it's finished. Popping up to a destination that isn't
 * on the back stack does nothing, so every tab tap would pile another screen on top.
 */
fun NavController.navigateToTopLevelDestination(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo<DashboardRoute> { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
