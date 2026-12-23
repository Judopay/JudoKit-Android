package com.judokit.android.examples

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.testing.FakeSettingsRepository
import com.judokit.android.examples.testing.viewModelTestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class MainViewModelTest {
    @Test
    fun `imports the settings the app was launched with and reports the outcome`() =
        runTest {
            val settingsRepository = FakeSettingsRepository()
            val viewModel = MainViewModel(settingsRepository, viewModelTestScope())

            viewModel.onIntent(MainUiIntent.LaunchedWithSettings("eyJhcGkiOnt9fQ=="))

            assertThat(settingsRepository.importedEncoded).containsExactly("eyJhcGkiOnt9fQ==")
            viewModel.effects.test {
                assertThat(awaitItem()).isEqualTo(MainUiEffect.ShowImportSettingsResult(ImportSettingsResult.Success))
            }
        }
}
