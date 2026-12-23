package com.judokit.android.examples.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme

private const val JSON_MIN_LINES = 10

/** Test tag of the import dialog's JSON field. */
const val IMPORT_SETTINGS_JSON_FIELD_TAG = "import_settings_json"

/**
 * Lets the user paste a settings JSON or pick a file holding one. Every button closes the dialog;
 * [onImport] is called only when the pasted JSON is not blank.
 */
@Composable
fun ImportSettingsDialog(
    onImport: (json: String) -> Unit,
    onPickFile: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var json by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.import_settings_title)) },
        text = {
            OutlinedTextField(
                value = json,
                onValueChange = { json = it },
                modifier = Modifier.fillMaxWidth().testTag(IMPORT_SETTINGS_JSON_FIELD_TAG),
                placeholder = { Text(stringResource(R.string.import_settings_hint)) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                minLines = JSON_MIN_LINES,
                maxLines = JSON_MIN_LINES,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, autoCorrectEnabled = false),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    json.trim().takeIf { it.isNotBlank() }?.let(onImport)
                },
            ) {
                Text(stringResource(R.string.import_action))
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        onDismiss()
                        onPickFile()
                    },
                ) {
                    Text(stringResource(R.string.import_from_file))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        },
    )
}

@Preview
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun ImportSettingsDialogPreview() {
    JudoKitAndroidTheme {
        ImportSettingsDialog(onImport = {}, onPickFile = {}, onDismiss = {})
    }
}
