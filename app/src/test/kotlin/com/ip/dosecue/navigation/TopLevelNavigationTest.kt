package com.ip.dosecue.navigation

import android.app.Application
import androidx.navigation.NavGraph
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.testing.TestNavHostController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.feature.dashboard.navigation.DashboardRoute
import com.ip.dosecue.feature.history.navigation.HistoryRoute
import com.ip.dosecue.feature.onboarding.navigation.OnboardingRoute
import com.ip.dosecue.feature.settings.navigation.SettingsRoute
import com.ip.dosecue.navigation.TopLevelDestination.DASHBOARD
import com.ip.dosecue.navigation.TopLevelDestination.HISTORY
import com.ip.dosecue.navigation.TopLevelDestination.SETTINGS
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Switching tabs must never pile screens up: whatever the user taps, Back from a tab returns to the
 * dashboard, and Back again leaves the app.
 *
 * Both ways the app can start are covered. A first run starts the graph at onboarding, which is
 * removed when it's finished; that's the case that broke, because the tabs popped up to the graph's
 * start destination, which by then wasn't on the back stack.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class) // Navigation needs only a Context, not Hilt or the app's startup work.
class TopLevelNavigationTest {

    private fun navController(startDestination: Any) = TestNavHostController(ApplicationProvider.getApplicationContext()).apply {
        navigatorProvider.addNavigator(ComposeNavigator())
        graph = createGraph(startDestination = startDestination) {
            composable<OnboardingRoute> {}
            composable<DashboardRoute> {}
            composable<HistoryRoute> {}
            composable<SettingsRoute> {}
        }
    }

    /** The screens on the back stack, bottom first, by route name. */
    private val TestNavHostController.screens: List<String>
        get() = backStack.map { it.destination }.filterNot { it is NavGraph }.map { checkNotNull(it.route).substringAfterLast('.') }

    private fun TestNavHostController.tapTabs(vararg tabs: TopLevelDestination) = tabs.forEach(::navigateToTopLevelDestination)

    @Test
    fun `after the first medication is saved from onboarding, tabs don't pile up`() {
        val navController = navController(startDestination = OnboardingRoute)
        // What saving the first medication does (DoseCueNavHost): clear everything, show the dashboard.
        navController.navigate(DashboardRoute) { popUpTo(0) { inclusive = true } }

        navController.tapTabs(HISTORY, SETTINGS, DASHBOARD, HISTORY)

        assertEquals(listOf("DashboardRoute", "HistoryRoute"), navController.screens)
        navController.popBackStack()
        assertEquals(listOf("DashboardRoute"), navController.screens)
    }

    @Test
    fun `after onboarding is finished without a medication, tabs don't pile up`() {
        val navController = navController(startDestination = OnboardingRoute)
        // What finishing onboarding does (DoseCueNavHost): the dashboard replaces onboarding.
        navController.navigate(DashboardRoute) { popUpTo<OnboardingRoute> { inclusive = true } }

        navController.tapTabs(SETTINGS, HISTORY)

        assertEquals(listOf("DashboardRoute", "HistoryRoute"), navController.screens)
    }

    @Test
    fun `on a normal start, tabs don't pile up`() {
        val navController = navController(startDestination = DashboardRoute)

        navController.tapTabs(HISTORY, DASHBOARD, SETTINGS)

        assertEquals(listOf("DashboardRoute", "SettingsRoute"), navController.screens)
    }
}
