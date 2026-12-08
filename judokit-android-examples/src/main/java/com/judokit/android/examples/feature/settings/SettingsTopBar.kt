package com.judokit.android.examples.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme

/** Top bar of the settings screens, with an overflow menu to import or export settings. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    onImportClick: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuExpanded by remember { mutableStateOf(false) }
    TopAppBar(
        modifier = modifier,
        title = { Text(title) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            }
        },
        actions = {
            Box {
                IconButton(onClick = { isMenuExpanded = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.settings_more_options))
                }
                DropdownMenu(expanded = isMenuExpanded, onDismissRequest = { isMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.import_settings)) },
                        onClick = {
                            isMenuExpanded = false
                            onImportClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.export_settings)) },
                        onClick = {
                            isMenuExpanded = false
                            onExportClick()
                        },
                    )
                }
            }
        },
    )
}

@Preview
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun SettingsTopBarPreview() {
    JudoKitAndroidTheme {
        SettingsTopBar(title = "Settings", onBack = {}, onImportClick = {}, onExportClick = {})
    }
}
