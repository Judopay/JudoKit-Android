package com.judokit.android.examples.feature.settings

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.testing.FakeSettingsRepository
import com.judokit.android.examples.testing.viewModelTestScope
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class SettingsViewModelTest {
    private val settingsRepository = FakeSettingsRepository()

    private fun TestScope.createViewModel() = SettingsViewModel(settingsRepository, viewModelTestScope())

    @Test
    fun `shows the imported settings after a successful import`() =
        runTest {
            val viewModel = createViewModel()
            viewModel.onIntent(SettingsUiIntent.ImportClicked)
            assertThat(viewModel.uiState.value.isImportDialogVisible).isTrue()

            viewModel.onIntent(SettingsUiIntent.Import("""{"api":{"judo_id":"123"}}"""))

            assertThat(viewModel.uiState.value).isEqualTo(SettingsUiState(isImportDialogVisible = false, contentVersion = 1))
            viewModel.effects.test {
                assertThat(awaitItem()).isEqualTo(SettingsUiEffect.ShowImportSettingsResult(ImportSettingsResult.Success))
            }
        }

    @Test
    fun `keeps showing the current settings when an import fails`() =
        runTest {
            settingsRepository.importResult = ImportSettingsResult.Failed("Expected a JSON object at the root")
            val viewModel = createViewModel()

            viewModel.onIntent(SettingsUiIntent.Import("[]"))

            assertThat(viewModel.uiState.value.contentVersion).isEqualTo(0)
            viewModel.effects.test {
                assertThat(awaitItem())
                    .isEqualTo(SettingsUiEffect.ShowImportSettingsResult(ImportSettingsResult.Failed("Expected a JSON object at the root")))
            }
        }

    @Test
    fun `copies the exported settings`() =
        runTest {
            val viewModel = createViewModel()

            viewModel.onIntent(SettingsUiIntent.ExportClicked)

            viewModel.effects.test {
                assertThat(awaitItem()).isEqualTo(SettingsUiEffect.CopyToClipboard(settingsRepository.exportedJson))
            }
        }
}
