package com.ip.dosecue.feature.dose.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.ip.dosecue.core.common.DeepLinks
import com.ip.dosecue.feature.dose.DoseScreen
import kotlinx.serialization.Serializable

/**
 * The dose a reminder is about. The ViewModel reads it with `savedStateHandle.toRoute()`.
 *
 * The property names are also the deep link's path parameters, in the order [DeepLinks.dose]
 * writes them. That pairing isn't checked by the compiler; `DoseDeepLinkTest` checks it.
 */
@Serializable
data class DoseRoute(val medicationId: Long, val scheduledTimeEpoch: Long)

fun NavGraphBuilder.doseScreen(onNavigateBack: () -> Unit) {
    composable<DoseRoute>(
        // Matches DeepLinks.dose(): dosecue://dose/{medicationId}/{scheduledTimeEpoch}
        deepLinks = listOf(navDeepLink<DoseRoute>(basePath = DeepLinks.DOSE_BASE)),
    ) {
        DoseScreen(onNavigateBack = onNavigateBack)
    }
}
