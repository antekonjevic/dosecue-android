package com.ip.dosecue.feature.medications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ip.dosecue.core.designsystem.rememberDateFormatter
import com.ip.dosecue.core.designsystem.rememberTimeFormatter
import com.ip.dosecue.core.designsystem.theme.DoseCueTheme
import com.ip.dosecue.core.model.Frequency
import com.ip.dosecue.core.ui.label
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.time.temporal.WeekFields

@Composable
fun AddEditMedicationScreen(onNavigateBack: () -> Unit, viewModel: AddEditMedicationViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnNavigateBack by rememberUpdatedState(onNavigateBack)
    LaunchedEffect(uiState.savedSuccessfully) {
        if (uiState.savedSuccessfully) currentOnNavigateBack()
    }
    AddEditMedicationContent(uiState = uiState, onEvent = viewModel::onEvent, onNavigateBack = onNavigateBack)
}

/** The whole form is a function of [uiState]; every edit goes out through [onEvent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddEditMedicationContent(
    uiState: AddEditMedicationUiState,
    onEvent: (AddEditMedicationEvent) -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (uiState.isEditing) R.string.medication_form_title_edit else R.string.medication_form_title_add,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.navigate_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                // Edge-to-edge: leave room for the keyboard, so fields and Save stay reachable.
                .imePadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            NameField(uiState.name, uiState.nameError, onEvent)
            DosageField(uiState.dosage, uiState.dosageError, onEvent)
            FrequencySelector(uiState.frequency, onEvent)
            TimeSelectors(uiState.times, canAddTimes = uiState.frequency == Frequency.CUSTOM, onEvent)
            if (uiState.frequency == Frequency.WEEKLY || uiState.frequency == Frequency.CUSTOM) {
                DayOfWeekSelector(uiState.daysOfWeek, onEvent)
            }
            EndDateSection(uiState.hasEndDate, uiState.endDate, onEvent)
            NotesField(uiState.notes, onEvent)
            SaveButton(isEditing = uiState.isEditing, isSaving = uiState.isSaving, onClick = { onEvent(AddEditMedicationEvent.Save) })
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
@ReadOnlyComposable // only reads resources/theme: no restartable group needed
private fun FieldError.message(): String = when (this) {
    FieldError.REQUIRED -> stringResource(R.string.medication_form_error_required)
}

@Composable
private fun SectionTitle(textRes: Int) {
    Text(stringResource(textRes), style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun NameField(name: String, error: FieldError?, onEvent: (AddEditMedicationEvent) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onEvent(AddEditMedicationEvent.NameChanged(it)) },
        label = { Text(stringResource(R.string.medication_form_name)) },
        placeholder = { Text(stringResource(R.string.medication_form_name_hint)) },
        isError = error != null,
        supportingText = error?.let { { Text(it.message()) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DosageField(dosage: String, error: FieldError?, onEvent: (AddEditMedicationEvent) -> Unit) {
    Column {
        SectionTitle(R.string.medication_form_dosage)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            stringArrayResource(R.array.medication_form_dosage_presets).forEach { preset ->
                FilterChip(
                    selected = dosage == preset,
                    onClick = { onEvent(AddEditMedicationEvent.DosageChanged(preset)) },
                    label = { Text(preset) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = dosage,
            onValueChange = { onEvent(AddEditMedicationEvent.DosageChanged(it)) },
            label = { Text(stringResource(R.string.medication_form_custom_dosage)) },
            placeholder = { Text(stringResource(R.string.medication_form_custom_dosage_hint)) },
            isError = error != null,
            supportingText = error?.let { { Text(it.message()) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FrequencySelector(frequency: Frequency, onEvent: (AddEditMedicationEvent) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        SectionTitle(R.string.medication_form_frequency)
        Spacer(Modifier.height(8.dp))
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = frequency.label(),
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                Frequency.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label()) },
                        onClick = {
                            onEvent(AddEditMedicationEvent.FrequencyChanged(option))
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSelectors(times: List<LocalTime>, canAddTimes: Boolean, onEvent: (AddEditMedicationEvent) -> Unit) {
    val formatter = rememberTimeFormatter()
    Column {
        SectionTitle(R.string.medication_form_times)
        Spacer(Modifier.height(8.dp))
        times.forEachIndexed { index, time ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TimePickerButton(
                    time = time,
                    onTimeSelect = { onEvent(AddEditMedicationEvent.TimeChanged(index, it)) },
                    modifier = Modifier.weight(1f),
                )
                if (times.size > 1) {
                    IconButton(onClick = { onEvent(AddEditMedicationEvent.TimeRemoved(index)) }) {
                        // Names the time, so screen-reader users can tell the buttons apart.
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.medication_form_remove_time, time.format(formatter)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (canAddTimes) {
            TextButton(onClick = { onEvent(AddEditMedicationEvent.TimeAdded(LocalTime.NOON)) }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.medication_form_add_time))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerButton(time: LocalTime, onTimeSelect: (LocalTime) -> Unit, modifier: Modifier = Modifier) {
    var showDialog by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { showDialog = true }, modifier = modifier.height(48.dp)) {
        Text(time.format(rememberTimeFormatter()))
    }
    if (showDialog) {
        // Created when the dialog opens, so it always starts from the current value.
        val state = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute)
        AlertDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onTimeSelect(LocalTime.of(state.hour, state.minute))
                        showDialog = false
                    },
                ) { Text(stringResource(R.string.medication_form_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.medication_form_cancel)) }
            },
            text = { TimePicker(state = state) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayOfWeekSelector(selected: Set<DayOfWeek>, onEvent: (AddEditMedicationEvent) -> Unit) {
    // Week order and day names follow the user's locale (Sunday-first in the US, Monday-first in Europe).
    val locale = LocalConfiguration.current.locales[0]
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    val days = (0L until 7L).map { firstDay.plus(it) }
    Column {
        SectionTitle(R.string.medication_form_days)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            days.forEach { day ->
                FilterChip(
                    selected = day in selected,
                    onClick = { onEvent(AddEditMedicationEvent.DayOfWeekToggled(day)) },
                    label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndDateSection(hasEndDate: Boolean, endDate: LocalDate?, onEvent: (AddEditMedicationEvent) -> Unit) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            SectionTitle(R.string.medication_form_end_date)
            Switch(checked = hasEndDate, onCheckedChange = { onEvent(AddEditMedicationEvent.HasEndDateChanged(it)) })
        }
        if (hasEndDate) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text(endDate?.format(rememberDateFormatter("yMMMd")) ?: stringResource(R.string.medication_form_select_date))
            }
        }
    }
    if (showDatePicker) {
        // Material's DatePicker works in UTC milliseconds. Converting with the device time zone
        // shifts the date by a day in zones behind UTC (e.g. the Americas), so use UTC both ways.
        val state = rememberDatePickerState(
            initialSelectedDateMillis = endDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            onEvent(
                                AddEditMedicationEvent.EndDateChanged(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()),
                            )
                        }
                        showDatePicker = false
                    },
                ) { Text(stringResource(R.string.medication_form_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.medication_form_cancel)) }
            },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun NotesField(notes: String, onEvent: (AddEditMedicationEvent) -> Unit) {
    OutlinedTextField(
        value = notes,
        onValueChange = { onEvent(AddEditMedicationEvent.NotesChanged(it)) },
        label = { Text(stringResource(R.string.medication_form_notes)) },
        placeholder = { Text(stringResource(R.string.medication_form_notes_hint)) },
        modifier = Modifier.fillMaxWidth(),
        minLines = 2,
        maxLines = 4,
    )
}

@Composable
private fun SaveButton(isEditing: Boolean, isSaving: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !isSaving,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        if (isSaving) {
            CircularProgressIndicator(Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
        } else {
            Text(
                text = stringResource(if (isEditing) R.string.medication_form_update else R.string.medication_form_save),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun AddEditMedicationPreview() {
    DoseCueTheme {
        AddEditMedicationContent(
            uiState = AddEditMedicationUiState(
                name = "Ibuprofen",
                dosage = "",
                dosageError = FieldError.REQUIRED,
                frequency = Frequency.WEEKLY,
                daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY),
                hasEndDate = true,
                endDate = LocalDate.of(2026, 6, 30),
            ),
            onEvent = {},
            onNavigateBack = {},
        )
    }
}
