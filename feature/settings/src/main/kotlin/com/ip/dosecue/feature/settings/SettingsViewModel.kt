package com.ip.dosecue.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ip.dosecue.core.common.AppInfo
import com.ip.dosecue.core.common.time.TimeProvider
import com.ip.dosecue.core.data.export.DataExporter
import com.ip.dosecue.core.data.repository.DoseLogRepository
import com.ip.dosecue.core.data.repository.MedicationRepository
import com.ip.dosecue.core.data.repository.UserPreferencesRepository
import com.ip.dosecue.feature.settings.export.ExportFileWriter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val doseLogRepository: DoseLogRepository,
    private val medicationRepository: MedicationRepository,
    private val dataExporter: DataExporter,
    private val exportFileWriter: ExportFileWriter,
    time: TimeProvider,
    appInfo: AppInfo,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(timezoneId = time.zone().id, appVersion = appInfo.versionName),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    /** The exported file, to hand to the system share sheet. A channel: each export is shared once. */
    private val _exportReady = Channel<Uri>(Channel.BUFFERED)
    val exportReady: Flow<Uri> = _exportReady.receiveAsFlow()

    init {
        viewModelScope.launch {
            userPreferencesRepository.userPreferences.collect { prefs ->
                _uiState.update { it.copy(isLoading = false, preferences = prefs) }
            }
        }
    }

    fun onSnoozeDurationChanged(minutes: Int) {
        viewModelScope.launch { userPreferencesRepository.setSnoozeDuration(minutes) }
    }

    /** Saves both ends at once, so cancelling halfway through can't leave a half-changed window. */
    fun onQuietHoursChanged(start: LocalTime, end: LocalTime) {
        viewModelScope.launch {
            userPreferencesRepository.setDndWindow(start.hour, start.minute, end.hour, end.minute)
        }
    }

    fun onShowClearHistoryDialog() = _uiState.update { it.copy(showClearHistoryDialog = true) }

    fun onDismissClearHistoryDialog() = _uiState.update { it.copy(showClearHistoryDialog = false) }

    fun onConfirmClearHistory() {
        viewModelScope.launch {
            doseLogRepository.deleteAll()
            _uiState.update { it.copy(showClearHistoryDialog = false, message = SettingsMessage.HISTORY_CLEARED) }
        }
    }

    fun onExportData() {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            try {
                val json = dataExporter.exportToJson(
                    medications = medicationRepository.observeAll().first(),
                    doseLogs = doseLogRepository.getAll(),
                )
                _exportReady.send(exportFileWriter.write(json))
                _uiState.update { it.copy(isExporting = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Previously swallowed silently; now the user is told.
                _uiState.update { it.copy(isExporting = false, message = SettingsMessage.EXPORT_FAILED) }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(message = null) }
}
