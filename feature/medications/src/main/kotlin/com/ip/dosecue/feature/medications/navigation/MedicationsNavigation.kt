package com.ip.dosecue.feature.medications.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.ip.dosecue.feature.medications.AddEditMedicationScreen
import com.ip.dosecue.feature.medications.MedicationListScreen
import kotlinx.serialization.Serializable

@Serializable
data object MedicationListRoute

/**
 * The add/edit form: [medicationId] is the medication being edited, or null for a new one.
 * One route for one screen, so `AddEditMedicationViewModel` reads it with `toRoute()`.
 */
@Serializable
data class MedicationFormRoute(val medicationId: Long? = null)

fun NavController.navigateToMedicationList() = navigate(MedicationListRoute)

fun NavController.navigateToAddMedication() = navigate(MedicationFormRoute())

fun NavController.navigateToEditMedication(medicationId: Long) = navigate(MedicationFormRoute(medicationId))

fun NavGraphBuilder.medicationsScreens(
    onNavigateBack: () -> Unit,
    onAddMedication: () -> Unit,
    onEditMedication: (Long) -> Unit,
    onMedicationSaved: () -> Unit,
) {
    composable<MedicationListRoute> {
        MedicationListScreen(
            onNavigateBack = onNavigateBack,
            onAddMedication = onAddMedication,
            onEditMedication = onEditMedication,
        )
    }
    composable<MedicationFormRoute> { entry ->
        // A new medication can be the first one, added from onboarding; :app decides where that leads.
        val isNew = entry.toRoute<MedicationFormRoute>().medicationId == null
        AddEditMedicationScreen(onNavigateBack = if (isNew) onMedicationSaved else onNavigateBack)
    }
}
