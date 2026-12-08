package com.judokit.android.examples.feature.tokenpayments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme

/** Identifies the token payments screen in UI tests. */
const val TOKEN_PAYMENTS_TAG = "token_payments"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongMethod")
fun TokenPaymentsScreen(
    state: TokenPaymentsUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (TokenPaymentsUiIntent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.testTag(TOKEN_PAYMENTS_TAG),
        contentWindowInsets = WindowInsets.safeContent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_title_token_payments)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(paddingValues)
                    .padding(16.dp)
                    .fillMaxWidth(),
        ) {
            // How to guide
            Text(
                text = stringResource(R.string.token_guide_heading),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.token_guide_body),
                style = MaterialTheme.typography.bodyMedium,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Card details section
            Text(
                text = stringResource(R.string.token_section_card_details),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = state.scheme,
                onValueChange = { onIntent(TokenPaymentsUiIntent.SchemeChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_scheme)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                enabled = !state.isBusy,
                singleLine = true,
            )
            OutlinedTextField(
                value = state.token,
                onValueChange = { onIntent(TokenPaymentsUiIntent.TokenChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_token)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                enabled = !state.isBusy,
                singleLine = true,
            )
            OutlinedTextField(
                value = state.lastFour,
                onValueChange = { onIntent(TokenPaymentsUiIntent.LastFourChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_last_four)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                enabled = !state.isBusy,
                singleLine = true,
            )
            OutlinedTextField(
                value = state.securityCode,
                onValueChange = { onIntent(TokenPaymentsUiIntent.SecurityCodeChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_security_code)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                enabled = !state.isBusy,
                singleLine = true,
            )
            OutlinedTextField(
                value = state.cardholderName,
                onValueChange = { onIntent(TokenPaymentsUiIntent.CardholderNameChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.label_cardholder_name)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                enabled = !state.isBusy,
                singleLine = true,
            )
            OutlinedButton(
                onClick = { onIntent(TokenPaymentsUiIntent.TokenizeCardClicked) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.create_card_token).uppercase())
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // Actions section
            Text(
                text = stringResource(R.string.token_section_actions),
                style = MaterialTheme.typography.titleMedium,
            )
            Button(
                onClick = { onIntent(TokenPaymentsUiIntent.TokenPaymentClicked) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = state.isFormValid && !state.isBusy,
            ) {
                Text(stringResource(R.string.token_payment).uppercase())
            }
            Button(
                onClick = { onIntent(TokenPaymentsUiIntent.TokenPreAuthClicked) },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                enabled = state.isFormValid && !state.isBusy,
            ) {
                Text(stringResource(R.string.preauth_token_payment).uppercase())
            }
        }
    }
}

@Preview
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun TokenPaymentsScreenPreview() {
    JudoKitAndroidTheme {
        TokenPaymentsScreen(
            state = TokenPaymentsUiState(scheme = "1", token = "tok_123", lastFour = "4242"),
            snackbarHostState = SnackbarHostState(),
            onIntent = {},
            onClose = {},
        )
    }
}
