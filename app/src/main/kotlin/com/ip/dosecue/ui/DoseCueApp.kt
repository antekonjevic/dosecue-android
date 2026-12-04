package com.ip.dosecue.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ip.dosecue.feature.dashboard.navigation.DashboardRoute
import com.ip.dosecue.feature.onboarding.navigation.OnboardingRoute
import com.ip.dosecue.navigation.DoseCueBottomBar
import com.ip.dosecue.navigation.DoseCueNavHost
import com.ip.dosecue.navigation.TopLevelDestination
import com.ip.dosecue.navigation.navigateToTopLevelDestination

/** Root composable: app chrome (bottom bar) around the navigation host. */
@Composable
fun DoseCueApp(modifier: Modifier = Modifier, viewModel: MainViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        MainUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        is MainUiState.Ready -> {
            // Only the first Ready state decides the start destination; later preference
            // changes (e.g. finishing onboarding) navigate instead of rebuilding the graph.
            val startDestination: Any = remember { if (state.showOnboarding) OnboardingRoute else DashboardRoute }
            DoseCueScaffold(startDestination, modifier)
        }
    }
}

@Composable
private fun DoseCueScaffold(startDestination: Any, modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val currentDestination = navController.currentBackStackEntryAsState().value?.destination
    val currentTopLevel = TopLevelDestination.entries.firstOrNull { destination ->
        currentDestination?.hierarchy?.any { it.hasRoute(destination.route::class) } == true
    }

    NotificationPermissionEffect()

    Scaffold(
        modifier = modifier,
        // Screens draw their own top bars, which apply the status-bar inset themselves. Applying
        // insets here as well would pad the status bar twice (an empty band above every title).
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentTopLevel != null) {
                DoseCueBottomBar(
                    current = currentTopLevel,
                    onNavigate = navController::navigateToTopLevelDestination,
                )
            }
        },
    ) { padding ->
        DoseCueNavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .padding(padding)
                // Whatever this padding covers (the bottom bar) is consumed, so inner Scaffolds
                // don't add the navigation-bar inset a second time.
                .consumeWindowInsets(padding),
        )
    }
}
