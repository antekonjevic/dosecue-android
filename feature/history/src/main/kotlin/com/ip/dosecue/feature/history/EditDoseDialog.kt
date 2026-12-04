package com.ip.dosecue.feature.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ip.dosecue.core.designsystem.rememberDateFormatter
import com.ip.dosecue.core.designsystem.rememberTimeFormatter
import com.ip.dosecue.core.model.DoseLog
import com.ip.dosecue.core.model.DoseStatus
import com.ip.dosecue.core.ui.label

/** Statuses a user may set after the fact. Pending/snoozed only make sense while a dose is due. */
private val EDITABLE_STATUSES = listOf(DoseStatus.TAKEN, DoseStatus.SKIPPED, DoseStatus.MISSED)

@Composable
internal fun EditDoseDialog(doseLog: DoseLog, onDismiss: () -> Unit, onConfirm: (DoseStatus) -> Unit) {
    // rememberSaveable: the selection survives rotation while the dialog is open.
    var selectedStatus by rememberSaveable { mutableStateOf(doseLog.status) }
    val date = doseLog.scheduledDate.format(rememberDateFormatter("EEEEMMMd"))
    val time = doseLog.scheduledTime.format(rememberTimeFormatter())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.history_edit_title)) },
        text = {
            Column {
                Text(stringResource(R.string.history_edit_scheduled, date, time), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.history_edit_status), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                // selectableGroup + selectable(role = RadioButton): the whole row is the touch
                // target, and TalkBack announces "Taken, radio button, 1 of 3, selected".
                Column(Modifier.selectableGroup()) {
                    EDITABLE_STATUSES.forEach { status ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selectedStatus == status,
                                    onClick = { selectedStatus = status },
                                    role = Role.RadioButton,
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selectedStatus == status, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(status.label(), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedStatus) }) { Text(stringResource(R.string.history_edit_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.history_edit_cancel)) }
        },
    )
}
