package com.judokit.android.examples.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.data.settings.SettingsRepository
import com.judokit.android.examples.ui.common.mainViewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isImportDialogVisible: Boolean = false,
    /** Changes whenever the stored settings are replaced, so the page shows them again. */
    val contentVersion: Int = 0,
)

sealed interface SettingsUiIntent {
    data object ImportClicked : SettingsUiIntent

    data object ImportDismissed : SettingsUiIntent

    data class Import(
        val json: String,
    ) : SettingsUiIntent

    data class ImportFile(
        val uri: Uri,
    ) : SettingsUiIntent

    data object ExportClicked : SettingsUiIntent
}

sealed interface SettingsUiEffect {
    data class CopyToClipboard(
        val json: String,
    ) : SettingsUiEffect

    data class ShowImportSettingsResult(
        val result: ImportSettingsResult,
    ) : SettingsUiEffect
}

/** The UI state that [intent] leads to straight away. */
internal fun reduce(
    state: SettingsUiState,
    intent: SettingsUiIntent,
): SettingsUiState =
    when (intent) {
        SettingsUiIntent.ImportClicked -> state.copy(isImportDialogVisible = true)
        SettingsUiIntent.ImportDismissed, is SettingsUiIntent.Import, is SettingsUiIntent.ImportFile ->
            state.copy(isImportDialogVisible = false)
        SettingsUiIntent.ExportClicked -> state
    }

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    coroutineScope: CoroutineScope = mainViewModelScope(),
) : ViewModel(coroutineScope) {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SettingsUiEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsUiEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: SettingsUiIntent) {
        _uiState.update { reduce(it, intent) }
        when (intent) {
            is SettingsUiIntent.Import -> onImported(settingsRepository.importSettings(intent.json))
            is SettingsUiIntent.ImportFile -> viewModelScope.launch { onImported(settingsRepository.importSettings(intent.uri)) }
            SettingsUiIntent.ExportClicked -> _effects.trySend(SettingsUiEffect.CopyToClipboard(settingsRepository.exportSettings()))
            SettingsUiIntent.ImportClicked, SettingsUiIntent.ImportDismissed -> Unit
        }
    }

    private fun onImported(result: ImportSettingsResult) {
        if (result == ImportSettingsResult.Success) {
            _uiState.update { it.copy(contentVersion = it.contentVersion + 1) }
        }
        _effects.trySend(SettingsUiEffect.ShowImportSettingsResult(result))
    }
}
