package com.judokit.android.examples.feature.featurelist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme

/** Test tag of the feature list, for scrolling to a feature in UI tests. */
const val FEATURE_LIST_TAG = "feature_list"

/** Test tag of the toolbar's settings action. */
const val SETTINGS_ACTION_TAG = "action_settings"

/** Test tag of the toolbar's import settings action. */
const val IMPORT_SETTINGS_ACTION_TAG = "action_import_settings"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("UnstableCollections", "LongParameterList")
fun DemoFeatureListScreen(
    features: List<DemoFeature>,
    snackbarHostState: SnackbarHostState,
    onFeatureClick: (DemoFeature) -> Unit,
    onSettingsClick: () -> Unit,
    onImportSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.title_activity_demo_feature_list)) },
                actions = {
                    IconButton(
                        onClick = onImportSettingsClick,
                        modifier = Modifier.testTag(IMPORT_SETTINGS_ACTION_TAG),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_import_24),
                            contentDescription = stringResource(R.string.import_settings),
                        )
                    }
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag(SETTINGS_ACTION_TAG),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings_24),
                            contentDescription = stringResource(R.string.title_settings),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(FEATURE_LIST_TAG),
            contentPadding = innerPadding,
        ) {
            itemsIndexed(features, key = { _, feature -> feature.name }) { index, feature ->
                DemoFeatureItem(feature = feature, onClick = { onFeatureClick(feature) })
                if (index < features.lastIndex) HorizontalDivider()
            }
        }
    }
}

@Composable
private fun DemoFeatureItem(
    feature: DemoFeature,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
    ) {
        Text(
            text = stringResource(feature.title),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(feature.surTitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Asks for a receipt ID. Confirming doesn't close the dialog: it shows a progress indicator until the
 * host dismisses it with the transaction details or an error.
 */
@Composable
fun GetTransactionDialog(
    isLoading: Boolean,
    onConfirm: (receiptId: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var receiptId by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.feature_title_get_transaction_details)) },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (isLoading) {
                    CircularProgressIndicator()
                } else {
                    TextField(
                        value = receiptId,
                        onValueChange = { receiptId = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.get_transaction_receipt_id_hint)) },
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(receiptId) }, enabled = !isLoading) {
                Text(stringResource(R.string.dialog_button_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
fun ErrorDialog(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_error_title)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_button_ok))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun DemoFeatureListScreenPreview() {
    JudoKitAndroidTheme {
        DemoFeatureListScreen(
            features = DemoFeature.entries,
            snackbarHostState = remember { SnackbarHostState() },
            onFeatureClick = {},
            onSettingsClick = {},
            onImportSettingsClick = {},
        )
    }
}

@Preview
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun GetTransactionDialogPreview() {
    JudoKitAndroidTheme {
        GetTransactionDialog(isLoading = false, onConfirm = {}, onDismiss = {})
    }
}
