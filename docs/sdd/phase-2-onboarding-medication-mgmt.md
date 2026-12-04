# Phase 2: Onboarding and Medication Management

> **Historical document.** This is part of DoseCue's original design, written before the app was split into modules. Paths, names and code here may no longer match the code. See [the index](README.md) for what changed.

## 1. Phase Overview

**Goal:** Implement the onboarding flow for first-launch users, the add/edit medication form, and the medication list management screen, enabling users to create, view, update, and delete medications.

**Prerequisites:** Phase 0 (navigation, theme, Hilt) and Phase 1 (Room entities, repositories, DataStore).

**Deliverables:**
- Onboarding screen with welcome step and navigation to add-medication
- `AddEditMedicationScreen` reusable for both creating and editing medications
- `AddEditMedicationViewModel` with validation and save logic
- `MedicationListScreen` with delete support
- `MedicationListViewModel`
- Conditional start destination (onboarding vs dashboard) based on `isOnboardingComplete`
- Updated `DoseCueNavGraph` replacing placeholder screens

---

## 2. Dependencies and Build Changes

No new dependencies. All required libraries (Compose, Navigation, Hilt, Room, DataStore) are already configured from Phase 0 and Phase 1.

---

## 3. File Manifest

All source files under `app/app/src/main/java/com/ip/dosecue/`.

| File Path | Action | Purpose |
|---|---|---|
| `ui/onboarding/OnboardingScreen.kt` | CREATE | Welcome screen with "Add First Medication" button |
| `ui/medication/AddEditMedicationScreen.kt` | CREATE | Medication form composable (add and edit modes) |
| `ui/medication/AddEditMedicationViewModel.kt` | CREATE | ViewModel for medication form state, validation, persistence |
| `ui/medication/AddEditMedicationUiState.kt` | CREATE | UI state and event definitions for the medication form |
| `ui/medication/MedicationListScreen.kt` | CREATE | List of all medications with swipe-to-delete |
| `ui/medication/MedicationListViewModel.kt` | CREATE | ViewModel for medication list |
| `ui/navigation/DoseCueNavGraph.kt` | MODIFY | Replace placeholders, add conditional start destination |

---

## 4. Data Contracts

### 4.1 AddEditMedicationUiState

**File:** `ui/medication/AddEditMedicationUiState.kt`

```kotlin
package com.ip.dosecue.ui.medication

import com.ip.dosecue.data.model.Frequency
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class AddEditMedicationUiState(
    val name: String = "",
    val dosage: String = "",
    val frequency: Frequency = Frequency.DAILY,
    val times: List<LocalTime> = listOf(LocalTime.of(8, 0)),
    val daysOfWeek: Set<DayOfWeek> = emptySet(),
    val hasEndDate: Boolean = false,
    val endDate: LocalDate? = null,
    val notes: String = "",
    val isEditing: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val dosageError: String? = null,
    val savedSuccessfully: Boolean = false,
)

sealed interface AddEditMedicationEvent {
    data class NameChanged(val name: String) : AddEditMedicationEvent
    data class DosageChanged(val dosage: String) : AddEditMedicationEvent
    data class FrequencyChanged(val frequency: Frequency) : AddEditMedicationEvent
    data class TimeChanged(val index: Int, val time: LocalTime) : AddEditMedicationEvent
    data class TimeAdded(val time: LocalTime) : AddEditMedicationEvent
    data class TimeRemoved(val index: Int) : AddEditMedicationEvent
    data class DayOfWeekToggled(val day: DayOfWeek) : AddEditMedicationEvent
    data class HasEndDateChanged(val hasEndDate: Boolean) : AddEditMedicationEvent
    data class EndDateChanged(val date: LocalDate) : AddEditMedicationEvent
    data class NotesChanged(val notes: String) : AddEditMedicationEvent
    data object Save : AddEditMedicationEvent
}
```

### 4.2 MedicationListUiState

Defined inline in `MedicationListViewModel.kt`:

```kotlin
data class MedicationListUiState(
    val medications: List<Medication> = emptyList(),
    val isLoading: Boolean = true,
)
```

---

## 5. Architecture and Flow Diagrams

### 5.1 Onboarding Flow

```mermaid
flowchart TD
    AppLaunch[App Launch] --> CheckOnboarding{isOnboardingComplete?}
    CheckOnboarding -->|No| OnboardingScreen
    CheckOnboarding -->|Yes| Dashboard

    OnboardingScreen -->|"Tap: Add First Medication"| AddMedicationScreen
    AddMedicationScreen -->|Save Success| SetOnboardingComplete["setOnboardingComplete()"]
    SetOnboardingComplete --> Dashboard

    AddMedicationScreen -->|"Tap: Skip for Now"| SetOnboardingComplete
```

### 5.2 Medication CRUD Flow

```mermaid
flowchart TD
    MedList[MedicationListScreen] -->|"Tap: + Add"| AddScreen["AddEditMedicationScreen\n(add mode)"]
    MedList -->|"Tap: Medication Item"| EditScreen["AddEditMedicationScreen\n(edit mode)"]
    MedList -->|"Swipe: Delete"| DeleteConfirm[Delete Confirmation Dialog]
    DeleteConfirm -->|Confirm| DeleteMed["medicationRepository.delete()"]
    DeleteConfirm -->|Cancel| MedList

    AddScreen -->|Save| InsertMed["medicationRepository.insert()"]
    InsertMed --> NavBack[Navigate Back]

    EditScreen -->|Save| UpdateMed["medicationRepository.update()"]
    UpdateMed --> NavBack
```

---

## 6. Detailed Component Specifications

### 6.1 OnboardingScreen

**File:** `ui/onboarding/OnboardingScreen.kt`

```kotlin
package com.ip.dosecue.ui.onboarding

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun OnboardingScreen(
    onAddMedication: () -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Welcome to DoseCue",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Never miss a dose. Let's set up your medications.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(48.dp))

        Button(
            onClick = onAddMedication,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text(
                text = "Add Your First Medication",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onSkip) {
            Text(text = "Skip for Now")
        }
    }
}
```

**Behavior:**
- `onAddMedication`: Navigates to `Routes.ADD_MEDICATION`. When the medication is saved, the save callback in the ViewModel marks onboarding as complete.
- `onSkip`: Calls `UserPreferencesRepository.setOnboardingComplete()` and navigates to `Routes.DASHBOARD`.
- The screen is stateless. Onboarding completion logic is handled in the nav graph callbacks.

**No ViewModel needed.** The screen is a pure UI component. The nav graph coordinates the skip logic by calling `setOnboardingComplete()` through a shared scope or by passing the `onSkip` callback that handles both the DataStore update and navigation.

For the skip callback in the NavGraph, use a coroutine launched from the composable:

```kotlin
composable(Routes.ONBOARDING) {
    val scope = rememberCoroutineScope()
    val userPreferencesRepository: UserPreferencesRepository = hiltViewModel<OnboardingHelperViewModel>().userPreferencesRepository

    OnboardingScreen(
        onAddMedication = {
            navController.navigate(Routes.ADD_MEDICATION)
        },
        onSkip = {
            scope.launch {
                userPreferencesRepository.setOnboardingComplete()
                navController.navigate(Routes.DASHBOARD) {
                    popUpTo(Routes.ONBOARDING) { inclusive = true }
                }
            }
        },
    )
}
```

To avoid injecting the repository directly in the nav graph composable, create a minimal helper ViewModel:

```kotlin
@HiltViewModel
class OnboardingHelperViewModel @Inject constructor(
    val userPreferencesRepository: UserPreferencesRepository,
) : ViewModel()
```

Place this in `ui/onboarding/OnboardingHelperViewModel.kt`.

**Updated file manifest** -- add this file:

| File Path | Action | Purpose |
|---|---|---|
| `ui/onboarding/OnboardingHelperViewModel.kt` | CREATE | Exposes UserPreferencesRepository for onboarding skip logic |

### 6.2 AddEditMedicationViewModel

**File:** `ui/medication/AddEditMedicationViewModel.kt`

```kotlin
package com.ip.dosecue.ui.medication

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.model.Frequency
import com.ip.dosecue.data.preferences.UserPreferencesRepository
import com.ip.dosecue.data.repository.MedicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class AddEditMedicationViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val medicationId: Long = savedStateHandle.get<Long>("medicationId") ?: 0L

    private val _uiState = MutableStateFlow(AddEditMedicationUiState())
    val uiState: StateFlow<AddEditMedicationUiState> = _uiState.asStateFlow()

    init {
        if (medicationId > 0L) {
            loadMedication(medicationId)
        }
    }

    fun onEvent(event: AddEditMedicationEvent) {
        when (event) {
            is AddEditMedicationEvent.NameChanged -> {
                _uiState.update { it.copy(name = event.name, nameError = null) }
            }
            is AddEditMedicationEvent.DosageChanged -> {
                _uiState.update { it.copy(dosage = event.dosage, dosageError = null) }
            }
            is AddEditMedicationEvent.FrequencyChanged -> {
                _uiState.update {
                    val newTimes = adjustTimesForFrequency(it.times, event.frequency)
                    it.copy(frequency = event.frequency, times = newTimes)
                }
            }
            is AddEditMedicationEvent.TimeChanged -> {
                _uiState.update {
                    val newTimes = it.times.toMutableList()
                    newTimes[event.index] = event.time
                    it.copy(times = newTimes)
                }
            }
            is AddEditMedicationEvent.TimeAdded -> {
                _uiState.update { it.copy(times = it.times + event.time) }
            }
            is AddEditMedicationEvent.TimeRemoved -> {
                _uiState.update {
                    if (it.times.size > 1) {
                        it.copy(times = it.times.toMutableList().apply { removeAt(event.index) })
                    } else {
                        it // must have at least one time
                    }
                }
            }
            is AddEditMedicationEvent.DayOfWeekToggled -> {
                _uiState.update {
                    val newDays = it.daysOfWeek.toMutableSet()
                    if (newDays.contains(event.day)) newDays.remove(event.day)
                    else newDays.add(event.day)
                    it.copy(daysOfWeek = newDays)
                }
            }
            is AddEditMedicationEvent.HasEndDateChanged -> {
                _uiState.update {
                    it.copy(
                        hasEndDate = event.hasEndDate,
                        endDate = if (event.hasEndDate) LocalDate.now().plusMonths(1) else null,
                    )
                }
            }
            is AddEditMedicationEvent.EndDateChanged -> {
                _uiState.update { it.copy(endDate = event.date) }
            }
            is AddEditMedicationEvent.NotesChanged -> {
                _uiState.update { it.copy(notes = event.notes) }
            }
            is AddEditMedicationEvent.Save -> save()
        }
    }

    private fun loadMedication(id: Long) {
        viewModelScope.launch {
            val medication = medicationRepository.getById(id) ?: return@launch
            _uiState.update {
                it.copy(
                    name = medication.name,
                    dosage = medication.dosage,
                    frequency = medication.frequency,
                    times = medication.times,
                    daysOfWeek = medication.daysOfWeek,
                    hasEndDate = medication.endDate != null,
                    endDate = medication.endDate,
                    notes = medication.notes,
                    isEditing = true,
                )
            }
        }
    }

    private fun save() {
        if (!validate()) return

        val state = _uiState.value
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val medication = Medication(
                id = if (state.isEditing) medicationId else 0,
                name = state.name.trim(),
                dosage = state.dosage.trim(),
                frequency = state.frequency,
                times = state.times,
                daysOfWeek = state.daysOfWeek,
                startDate = LocalDate.now(),
                endDate = if (state.hasEndDate) state.endDate else null,
                notes = state.notes.trim(),
            )

            if (state.isEditing) {
                medicationRepository.update(medication)
            } else {
                medicationRepository.insert(medication)
                // Mark onboarding complete on first medication add
                userPreferencesRepository.setOnboardingComplete()
            }

            _uiState.update { it.copy(isSaving = false, savedSuccessfully = true) }
        }
    }

    private fun validate(): Boolean {
        var hasError = false
        _uiState.update {
            var state = it
            if (it.name.isBlank()) {
                state = state.copy(nameError = "Medication name is required")
                hasError = true
            }
            if (it.dosage.isBlank()) {
                state = state.copy(dosageError = "Dosage is required")
                hasError = true
            }
            state
        }
        return !hasError
    }

    private fun adjustTimesForFrequency(
        currentTimes: List<LocalTime>,
        newFrequency: Frequency,
    ): List<LocalTime> {
        return when (newFrequency) {
            Frequency.DAILY, Frequency.EVERY_OTHER_DAY, Frequency.WEEKLY -> {
                listOf(currentTimes.firstOrNull() ?: LocalTime.of(8, 0))
            }
            Frequency.TWICE_DAILY -> {
                val morning = currentTimes.firstOrNull() ?: LocalTime.of(8, 0)
                val evening = currentTimes.getOrNull(1) ?: LocalTime.of(18, 0)
                listOf(morning, evening)
            }
            Frequency.CUSTOM -> currentTimes
        }
    }
}
```

**Key behaviors:**

| Behavior | Detail |
|---|---|
| Edit mode detection | `medicationId` from `SavedStateHandle` > 0 triggers `loadMedication()` |
| Frequency changes | Automatically adjusts `times` list: DAILY/EVERY_OTHER_DAY/WEEKLY force 1 time; TWICE_DAILY forces 2 times (morning 8 AM, evening 6 PM defaults); CUSTOM keeps existing list |
| Time management | Can add/remove times. Minimum 1 time enforced (removeAt is no-op if list has 1 entry) |
| Onboarding completion | When inserting a new medication (not editing), `setOnboardingComplete()` is called automatically |
| Save deduplication | `isSaving` flag prevents double-taps |
| `savedSuccessfully` flag | UI observes this to trigger navigation back. Reset is not needed since the ViewModel is scoped to the screen. |

### 6.3 AddEditMedicationScreen

**File:** `ui/medication/AddEditMedicationScreen.kt`

```kotlin
package com.ip.dosecue.ui.medication

// imports omitted for brevity -- see implementation notes below

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMedicationScreen(
    onNavigateBack: () -> Unit,
    viewModel: AddEditMedicationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) {
            onNavigateBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (uiState.isEditing) "Edit Medication" else "Add Medication")
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // --- Medication Name ---
            MedicationNameField(uiState, viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            // --- Dosage ---
            DosageField(uiState, viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            // --- Frequency ---
            FrequencySelector(uiState, viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            // --- Times ---
            TimeSelectors(uiState, viewModel)

            // --- Days of Week (WEEKLY/CUSTOM only) ---
            if (uiState.frequency == Frequency.WEEKLY || uiState.frequency == Frequency.CUSTOM) {
                Spacer(modifier = Modifier.height(16.dp))
                DayOfWeekSelector(uiState, viewModel)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // --- End Date ---
            EndDateSection(uiState, viewModel)

            Spacer(modifier = Modifier.height(16.dp))

            // --- Notes ---
            NotesField(uiState, viewModel)

            Spacer(modifier = Modifier.height(24.dp))

            // --- Save Button ---
            Button(
                onClick = { viewModel.onEvent(AddEditMedicationEvent.Save) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                enabled = !uiState.isSaving,
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(
                        text = if (uiState.isEditing) "Update Medication" else "Save Medication",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
```

**Sub-composable specifications:**

#### MedicationNameField

```kotlin
@Composable
private fun MedicationNameField(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    OutlinedTextField(
        value = uiState.name,
        onValueChange = { viewModel.onEvent(AddEditMedicationEvent.NameChanged(it)) },
        label = { Text("Medication Name") },
        placeholder = { Text("e.g., Aspirin") },
        isError = uiState.nameError != null,
        supportingText = uiState.nameError?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
```

#### DosageField

```kotlin
@Composable
private fun DosageField(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    val presets = listOf("1 tablet", "2 tablets", "Half tablet")

    Column {
        Text(
            text = "Dosage",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = uiState.dosage == preset,
                    onClick = { viewModel.onEvent(AddEditMedicationEvent.DosageChanged(preset)) },
                    label = { Text(preset) },
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = uiState.dosage,
            onValueChange = { viewModel.onEvent(AddEditMedicationEvent.DosageChanged(it)) },
            label = { Text("Custom Dosage") },
            placeholder = { Text("e.g., 100mg") },
            isError = uiState.dosageError != null,
            supportingText = uiState.dosageError?.let { { Text(it) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
```

**Note:** `FlowRow` is from `androidx.compose.foundation.layout.FlowRow` (available in Compose Foundation 1.4+, included in our BOM).

#### FrequencySelector

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FrequencySelector(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    var expanded by remember { mutableStateOf(false) }

    val frequencyLabels = mapOf(
        Frequency.DAILY to "Daily",
        Frequency.TWICE_DAILY to "Twice Daily",
        Frequency.EVERY_OTHER_DAY to "Every Other Day",
        Frequency.WEEKLY to "Weekly",
        Frequency.CUSTOM to "Custom",
    )

    Column {
        Text(
            text = "Frequency",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
        ) {
            OutlinedTextField(
                value = frequencyLabels[uiState.frequency] ?: "",
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                Frequency.entries.forEach { freq ->
                    DropdownMenuItem(
                        text = { Text(frequencyLabels[freq] ?: freq.name) },
                        onClick = {
                            viewModel.onEvent(AddEditMedicationEvent.FrequencyChanged(freq))
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
```

#### TimeSelectors

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeSelectors(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    Column {
        Text(
            text = "Reminder Times",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))

        uiState.times.forEachIndexed { index, time ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimePickerButton(
                    time = time,
                    onTimeSelected = { newTime ->
                        viewModel.onEvent(AddEditMedicationEvent.TimeChanged(index, newTime))
                    },
                    modifier = Modifier.weight(1f),
                )
                if (uiState.times.size > 1) {
                    IconButton(
                        onClick = { viewModel.onEvent(AddEditMedicationEvent.TimeRemoved(index)) },
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove time")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (uiState.frequency == Frequency.CUSTOM) {
            TextButton(
                onClick = {
                    viewModel.onEvent(
                        AddEditMedicationEvent.TimeAdded(LocalTime.of(12, 0))
                    )
                },
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Time")
            }
        }
    }
}
```

**TimePickerButton** is a composable that shows the current time as a button. Tapping it opens a Material3 `TimePickerDialog`. Implementation:

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerButton(
    time: LocalTime,
    onTimeSelected: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDialog by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour = time.hour,
        initialMinute = time.minute,
    )
    val formatter = remember { java.time.format.DateTimeFormatter.ofPattern("h:mm a") }

    OutlinedButton(
        onClick = { showDialog = true },
        modifier = modifier.height(48.dp),
    ) {
        Text(time.format(formatter))
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeSelected(LocalTime.of(timePickerState.hour, timePickerState.minute))
                        showDialog = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            },
            text = { TimePicker(state = timePickerState) },
        )
    }
}
```

#### DayOfWeekSelector

```kotlin
@Composable
private fun DayOfWeekSelector(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    val dayLabels = listOf(
        DayOfWeek.MONDAY to "Mon",
        DayOfWeek.TUESDAY to "Tue",
        DayOfWeek.WEDNESDAY to "Wed",
        DayOfWeek.THURSDAY to "Thu",
        DayOfWeek.FRIDAY to "Fri",
        DayOfWeek.SATURDAY to "Sat",
        DayOfWeek.SUNDAY to "Sun",
    )

    Column {
        Text(
            text = "Days of Week",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            dayLabels.forEach { (day, label) ->
                FilterChip(
                    selected = uiState.daysOfWeek.contains(day),
                    onClick = { viewModel.onEvent(AddEditMedicationEvent.DayOfWeekToggled(day)) },
                    label = { Text(label) },
                )
            }
        }
    }
}
```

#### EndDateSection

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndDateSection(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "End Date",
                style = MaterialTheme.typography.titleMedium,
            )
            Switch(
                checked = uiState.hasEndDate,
                onCheckedChange = {
                    viewModel.onEvent(AddEditMedicationEvent.HasEndDateChanged(it))
                },
            )
        }

        if (uiState.hasEndDate) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = uiState.endDate?.toString() ?: "Select Date",
                )
            }
        }

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = uiState.endDate?.let {
                    it.atStartOfDay(java.time.ZoneId.systemDefault())
                        .toInstant().toEpochMilli()
                },
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            datePickerState.selectedDateMillis?.let { millis ->
                                val date = java.time.Instant.ofEpochMilli(millis)
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toLocalDate()
                                viewModel.onEvent(AddEditMedicationEvent.EndDateChanged(date))
                            }
                            showDatePicker = false
                        },
                    ) {
                        Text("OK")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Cancel")
                    }
                },
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }
}
```

#### NotesField

```kotlin
@Composable
private fun NotesField(
    uiState: AddEditMedicationUiState,
    viewModel: AddEditMedicationViewModel,
) {
    OutlinedTextField(
        value = uiState.notes,
        onValueChange = { viewModel.onEvent(AddEditMedicationEvent.NotesChanged(it)) },
        label = { Text("Notes (optional)") },
        placeholder = { Text("e.g., Take with food") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
        maxLines = 4,
    )
}
```

### 6.4 MedicationListViewModel

**File:** `ui/medication/MedicationListViewModel.kt`

```kotlin
package com.ip.dosecue.ui.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.data.db.Medication
import com.ip.dosecue.data.repository.MedicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MedicationListUiState(
    val medications: List<Medication> = emptyList(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class MedicationListViewModel @Inject constructor(
    private val medicationRepository: MedicationRepository,
) : ViewModel() {

    val uiState: StateFlow<MedicationListUiState> = medicationRepository.getAll()
        .map { medications ->
            MedicationListUiState(
                medications = medications,
                isLoading = false,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MedicationListUiState(),
        )

    fun deleteMedication(medication: Medication) {
        viewModelScope.launch {
            medicationRepository.delete(medication)
        }
    }
}
```

### 6.5 MedicationListScreen

**File:** `ui/medication/MedicationListScreen.kt`

```kotlin
package com.ip.dosecue.ui.medication

// imports omitted for brevity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicationListScreen(
    onNavigateBack: () -> Unit,
    onAddMedication: () -> Unit,
    onEditMedication: (Long) -> Unit,
    viewModel: MedicationListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var medicationToDelete by remember { mutableStateOf<Medication?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Medications") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddMedication) {
                Icon(Icons.Default.Add, contentDescription = "Add medication")
            }
        },
    ) { paddingValues ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.medications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No medications added yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = onAddMedication) {
                        Text("Add Medication")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = uiState.medications,
                    key = { it.id },
                ) { medication ->
                    SwipeToDismissBox(
                        state = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    medicationToDelete = medication
                                    false // don't actually dismiss; show dialog instead
                                } else {
                                    false
                                }
                            },
                        ),
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.error)
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = MaterialTheme.colorScheme.onError,
                                )
                            }
                        },
                        enableDismissFromStartToEnd = false,
                    ) {
                        MedicationListItem(
                            medication = medication,
                            onClick = { onEditMedication(medication.id) },
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    medicationToDelete?.let { medication ->
        AlertDialog(
            onDismissRequest = { medicationToDelete = null },
            title = { Text("Delete Medication") },
            text = {
                Text("Delete ${medication.name}? This will also remove all dose history for this medication.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteMedication(medication)
                        medicationToDelete = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { medicationToDelete = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun MedicationListItem(
    medication: Medication,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            Text(
                text = medication.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${medication.dosage} - ${frequencyLabel(medication.frequency)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = medication.times.joinToString(", ") {
                    it.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun frequencyLabel(frequency: Frequency): String {
    return when (frequency) {
        Frequency.DAILY -> "Daily"
        Frequency.TWICE_DAILY -> "Twice Daily"
        Frequency.EVERY_OTHER_DAY -> "Every Other Day"
        Frequency.WEEKLY -> "Weekly"
        Frequency.CUSTOM -> "Custom"
    }
}
```

---

## 7. Navigation Changes

### 7.1 Updated DoseCueNavGraph

**File:** `ui/navigation/DoseCueNavGraph.kt`

The nav graph must be modified to:
1. Determine start destination based on `isOnboardingComplete` from DataStore
2. Replace placeholder composables for Onboarding, AddMedication, EditMedication, and MedicationList routes

```kotlin
@Composable
fun DoseCueNavGraph() {
    val navController = rememberNavController()

    // Determine start destination
    val onboardingHelper: OnboardingHelperViewModel = hiltViewModel()
    val userPreferences by onboardingHelper.userPreferencesRepository
        .userPreferences.collectAsStateWithLifecycle(
            initialValue = UserPreferences()
        )

    val startDestination = if (userPreferences.onboardingComplete) {
        Routes.DASHBOARD
    } else {
        Routes.ONBOARDING
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
    ) {
        composable(Routes.ONBOARDING) {
            val scope = rememberCoroutineScope()
            OnboardingScreen(
                onAddMedication = {
                    navController.navigate(Routes.ADD_MEDICATION)
                },
                onSkip = {
                    scope.launch {
                        onboardingHelper.userPreferencesRepository.setOnboardingComplete()
                    }
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.DASHBOARD) {
            PlaceholderScreen("Dashboard") // Replaced in Phase 4
        }

        composable(Routes.ADD_MEDICATION) {
            AddEditMedicationScreen(
                onNavigateBack = {
                    // After saving from onboarding, go to dashboard
                    if (!navController.popBackStack()) {
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
            )
        }

        composable(
            route = Routes.EDIT_MEDICATION,
            arguments = listOf(
                navArgument("medicationId") { type = NavType.LongType },
            ),
        ) {
            AddEditMedicationScreen(
                onNavigateBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.MEDICATION_ACTION,
            arguments = listOf(
                navArgument("medicationId") { type = NavType.LongType },
                navArgument("scheduledTimeEpoch") { type = NavType.LongType },
            ),
            deepLinks = listOf(
                navDeepLink {
                    uriPattern = "dosecue://dose/{medicationId}/{scheduledTimeEpoch}"
                },
            ),
        ) {
            PlaceholderScreen("Medication Action") // Replaced in Phase 4
        }

        composable(Routes.HISTORY) {
            PlaceholderScreen("History") // Replaced in Phase 5
        }

        composable(Routes.SETTINGS) {
            PlaceholderScreen("Settings") // Replaced in Phase 6
        }

        composable(Routes.MEDICATION_LIST) {
            MedicationListScreen(
                onNavigateBack = { navController.popBackStack() },
                onAddMedication = { navController.navigate(Routes.ADD_MEDICATION) },
                onEditMedication = { id ->
                    navController.navigate(Routes.editMedication(id))
                },
            )
        }
    }
}
```

**Import additions needed:**
- `com.ip.dosecue.ui.onboarding.OnboardingScreen`
- `com.ip.dosecue.ui.onboarding.OnboardingHelperViewModel`
- `com.ip.dosecue.ui.medication.AddEditMedicationScreen`
- `com.ip.dosecue.ui.medication.MedicationListScreen`
- `com.ip.dosecue.data.preferences.UserPreferences`
- `androidx.lifecycle.compose.collectAsStateWithLifecycle`
- `androidx.compose.runtime.rememberCoroutineScope`
- `kotlinx.coroutines.launch`

### 7.2 Navigation Back-Stack Behavior

| From | Action | Back Stack Effect |
|---|---|---|
| Onboarding -> AddMedication | Save | Pop to Onboarding, then navigate to Dashboard (clearing Onboarding from stack) |
| Onboarding | Skip | Navigate to Dashboard, pop Onboarding inclusive |
| MedicationList -> AddMedication | Save | Pop back to MedicationList |
| MedicationList -> EditMedication | Save | Pop back to MedicationList |
| MedicationList | Back | Pop back to Settings |

---

## 8. Error Handling and Edge Cases

| Scenario | Handling |
|---|---|
| Blank medication name on save | Validation sets `nameError`, save is blocked |
| Blank dosage on save | Validation sets `dosageError`, save is blocked |
| No days selected for WEEKLY/CUSTOM frequency | Save proceeds (user may set them later); could add warning in Phase 7 |
| Edit medication that was deleted concurrently | `loadMedication` returns null, state stays default (empty form). User sees blank form. Acceptable behavior. |
| Save while already saving | `isSaving` flag disables save button, preventing double submission |
| Onboarding: user kills app after adding medication but before completion | Next launch: `isOnboardingComplete` is true (set during save), so user goes to Dashboard. Medication exists. |
| Onboarding: user kills app before adding any medication | Next launch: `isOnboardingComplete` is false, user sees Onboarding again. |
| Configuration change during form fill | `SavedStateHandle` preserves `medicationId`. `StateFlow` in ViewModel survives config change. Form state is retained. |

---

## 9. Verification Criteria

1. **Build:** `./gradlew assembleDebug` succeeds
2. **First launch:** App shows Onboarding screen
3. **Add medication from onboarding:** Tapping "Add Your First Medication" opens the form. Filling out and saving navigates to Dashboard.
4. **Subsequent launches:** App goes directly to Dashboard (onboarding complete)
5. **Skip onboarding:** Tapping "Skip for Now" navigates to Dashboard. Onboarding does not reappear.
6. **Medication list:** Navigating to medication list (from Settings placeholder for now; can be tested via direct nav) shows added medications
7. **Edit medication:** Tapping a medication in the list opens the form pre-filled with existing data
8. **Delete medication:** Swiping shows delete confirmation. Confirming removes the medication.
9. **Validation:** Saving with blank name or dosage shows error messages. Save button is disabled during save.

---

## 10. Dependency on Other Phases

**Contracts this phase establishes that later phases consume:**

| Contract | Consumed By |
|---|---|
| `AddEditMedicationScreen` composable | Phase 3 (alarm scheduling triggered after save; see Phase 3 SDD for integration) |
| `MedicationListScreen` composable | Phase 6 (Settings navigates to medication list) |
| `OnboardingHelperViewModel.userPreferencesRepository` | Phase 4 (could also check onboarding state) |
| Frequency-to-times adjustment logic in `adjustTimesForFrequency` | Reference for Phase 3 alarm calculation |

**Do not change after this phase without updating dependents:**
- `AddEditMedicationEvent` sealed interface (Phase 3 may add alarm scheduling on Save)
- Navigation callback signatures (`onNavigateBack`, `onAddMedication`, `onEditMedication`)
- `MedicationListUiState` shape
