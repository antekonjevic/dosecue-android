package com.ip.dosecue.feature.dose.navigation

import android.net.Uri
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ip.dosecue.core.common.DeepLinks
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The link a reminder notification opens must land on the dose screen with the same arguments.
 *
 * [DeepLinks.dose] writes the link and [DoseRoute]'s property names define how it's read, and the
 * compiler can't check that the two agree. This test does: it resolves a real link through the
 * real destination (registered by [doseScreen]), as tapping a notification would.
 */
@RunWith(AndroidJUnit4::class)
class DoseDeepLinkTest {

    /**
     * Any start destination will do; the graph needs one before it can navigate. Not private:
     * kotlinx.serialization finds an object's serializer by reflection.
     */
    @Serializable
    internal data object Start

    private lateinit var navController: TestNavHostController

    @Before
    fun setUp() {
        navController = TestNavHostController(ApplicationProvider.getApplicationContext())
        navController.navigatorProvider.addNavigator(ComposeNavigator())
        navController.graph = navController.createGraph(startDestination = Start) {
            composable<Start> {}
            doseScreen(onNavigateBack = {})
        }
    }

    @Test
    fun `the notification's link opens the dose screen with the dose's arguments`() {
        val scheduledEpochMillis = 1_773_133_200_000L // 2026-03-10T09:00Z

        navController.navigate(Uri.parse(DeepLinks.dose(medicationId = 42, scheduledEpochMillis = scheduledEpochMillis)))

        val entry = checkNotNull(navController.currentBackStackEntry)
        assertEquals(DoseRoute(medicationId = 42, scheduledTimeEpoch = scheduledEpochMillis), entry.toRoute<DoseRoute>())
    }
}
