package com.judokit.android.examples

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.data.settings.SettingsRepository
import com.judokit.android.examples.ui.common.mainViewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

sealed interface MainUiIntent {
    /** The app was launched with settings to import, base64 encoded, in [IMPORT_SETTINGS_EXTRA]. */
    data class LaunchedWithSettings(
        val encodedSettings: String,
    ) : MainUiIntent
}

sealed interface MainUiEffect {
    data class ShowImportSettingsResult(
        val result: ImportSettingsResult,
    ) : MainUiEffect
}

/** Handles what [MainActivity] is launched with, before any screen is involved. */
class MainViewModel(
    private val settingsRepository: SettingsRepository,
    coroutineScope: CoroutineScope = mainViewModelScope(),
) : ViewModel(coroutineScope) {
    private val _effects = Channel<MainUiEffect>(Channel.BUFFERED)
    val effects: Flow<MainUiEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: MainUiIntent) {
        when (intent) {
            is MainUiIntent.LaunchedWithSettings ->
                _effects.trySend(MainUiEffect.ShowImportSettingsResult(settingsRepository.importEncodedSettings(intent.encodedSettings)))
        }
    }

    companion object {
        fun factory(settingsRepository: SettingsRepository) = viewModelFactory { initializer { MainViewModel(settingsRepository) } }
    }
}
