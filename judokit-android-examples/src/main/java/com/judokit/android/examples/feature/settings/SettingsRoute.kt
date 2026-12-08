package com.judokit.android.examples.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.compose.AndroidFragment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.common.CollectEffects

private val SETTINGS_FILE_TYPES = arrayOf("application/json", "text/plain", "*/*")

/**
 * A settings destination: the [SettingsPage.fragmentClass] preference screen under a top bar that
 * imports and exports the settings.
 */
@Composable
@Suppress("LongParameterList")
fun SettingsRoute(
    page: SettingsPage,
    viewModel: SettingsViewModel,
    onOpenPage: (SettingsPage) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val pickFileLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.onIntent(SettingsUiIntent.ImportFile(it)) }
        }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SettingsUiEffect.CopyToClipboard -> {
                context
                    .getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("judo_settings", effect.json))
                Toast.makeText(context, R.string.export_settings_copied, Toast.LENGTH_SHORT).show()
            }
            is SettingsUiEffect.ShowImportSettingsResult -> context.showImportSettingsResult(effect.result)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            SettingsTopBar(
                title = stringResource(page.title),
                onBack = onBack,
                onImportClick = { viewModel.onIntent(SettingsUiIntent.ImportClicked) },
                onExportClick = { viewModel.onIntent(SettingsUiIntent.ExportClicked) },
            )
        },
    ) { innerPadding ->
        // A new fragment after an import, so the preferences show the imported values.
        key(state.contentVersion) {
            AndroidFragment(
                clazz = page.fragmentClass,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding),
            ) { fragment ->
                fragment.onOpenPage = onOpenPage
                fragment.onClose = onClose
            }
        }
    }

    if (state.isImportDialogVisible) {
        ImportSettingsDialog(
            onImport = { viewModel.onIntent(SettingsUiIntent.Import(it)) },
            onPickFile = { pickFileLauncher.launch(SETTINGS_FILE_TYPES) },
            onDismiss = { viewModel.onIntent(SettingsUiIntent.ImportDismissed) },
        )
    }
}
