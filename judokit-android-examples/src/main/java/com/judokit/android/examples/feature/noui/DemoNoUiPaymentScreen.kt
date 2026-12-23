package com.judokit.android.examples.feature.noui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.judokit.android.examples.R
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme
import com.judopay.judokit.android.R as JudoR

// Matches the SDK's JudoTheme.BlackRoundedButton style used by the XML screen.
private val BUTTON_HEIGHT = 54.dp
private val BUTTON_CORNER_RADIUS = 4.dp
private val BUTTON_PROGRESS_SIZE = 24.dp
private val BUTTON_TEXT_SIZE = 16.sp
private val BUTTON_FONT_FAMILY = FontFamily(Font(JudoR.font.sf_pro_display_semibold))

private enum class ButtonState { ENABLED, DISABLED, LOADING }

/**
 * Card entry form for the no-UI transaction client. The card details start as [initialCardInput]
 * and are passed to the chosen action; [state] says which transaction, if any, is in progress.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Suppress("LongMethod", "LongParameterList")
fun DemoNoUiPaymentScreen(
    state: DemoNoUiPaymentUiState,
    initialCardInput: CardInputState,
    onPayment: (CardInputState) -> Unit,
    onPreAuth: (CardInputState) -> Unit,
    onCheck: (CardInputState) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var cardNumber by rememberSaveable { mutableStateOf(initialCardInput.cardNumber) }
    var expirationDate by rememberSaveable { mutableStateOf(initialCardInput.expirationDate) }
    var cardholderName by rememberSaveable { mutableStateOf(initialCardInput.cardholderName) }
    var securityNumber by rememberSaveable { mutableStateOf(initialCardInput.securityNumber) }
    val cardInput = { CardInputState(cardNumber, expirationDate, cardholderName, securityNumber) }

    fun buttonState(loadingIn: DemoNoUiPaymentUiState) =
        when (state) {
            DemoNoUiPaymentUiState.Idle -> ButtonState.ENABLED
            loadingIn -> ButtonState.LOADING
            else -> ButtonState.DISABLED
        }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_title_payment_no_ui)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.no_ui_guide_heading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            )
            Text(
                text = stringResource(R.string.no_ui_guide_body),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(bottom = 48.dp),
            )
            Text(
                text = stringResource(R.string.label_card_details),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
            )
            CardField(
                value = cardNumber,
                onValueChange = { cardNumber = it },
                label = R.string.label_card_number,
                keyboardType = KeyboardType.Number,
            )
            CardField(
                value = expirationDate,
                onValueChange = { expirationDate = it },
                label = R.string.label_expiration_date,
            )
            CardField(
                value = cardholderName,
                onValueChange = { cardholderName = it },
                label = R.string.label_cardholder_name,
                capitalization = KeyboardCapitalization.Words,
            )
            CardField(
                value = securityNumber,
                onValueChange = { securityNumber = it },
                label = R.string.label_security_number,
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
                modifier = Modifier.padding(bottom = 40.dp),
            )
            ProgressButton(
                text = R.string.feature_title_payment,
                state = buttonState(DemoNoUiPaymentUiState.PayWithCard),
                onClick = { onPayment(cardInput()) },
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ProgressButton(
                text = R.string.feature_title_preauth,
                state = buttonState(DemoNoUiPaymentUiState.PreAuthWithCard),
                onClick = { onPreAuth(cardInput()) },
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ProgressButton(
                text = R.string.feature_title_check_card,
                state = buttonState(DemoNoUiPaymentUiState.CheckCard),
                onClick = { onCheck(cardInput()) },
            )
        }
    }
}

@Composable
@Suppress("LongParameterList")
private fun CardField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    imeAction: ImeAction = ImeAction.Next,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth().padding(bottom = 8.dp),
        label = { Text(stringResource(label)) },
        keyboardOptions =
            KeyboardOptions(
                keyboardType = keyboardType,
                capitalization = capitalization,
                imeAction = imeAction,
            ),
        singleLine = true,
    )
}

@Composable
private fun ProgressButton(
    @StringRes text: Int,
    state: ButtonState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabledColor = colorResource(JudoR.color.jpBlackColor)
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(BUTTON_HEIGHT),
        enabled = state == ButtonState.ENABLED,
        shape = RoundedCornerShape(BUTTON_CORNER_RADIUS),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = enabledColor,
                contentColor = Color.White,
                // Loading keeps the enabled look while ignoring clicks.
                disabledContainerColor =
                    if (state == ButtonState.LOADING) enabledColor else colorResource(JudoR.color.jpDarkGrayColor),
                disabledContentColor = Color.White,
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (state == ButtonState.LOADING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(BUTTON_PROGRESS_SIZE),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
            } else {
                Text(
                    text = stringResource(text).uppercase(),
                    fontFamily = BUTTON_FONT_FAMILY,
                    fontSize = BUTTON_TEXT_SIZE,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
@Suppress("UnusedPrivateMember") // Rendered by the IDE.
private fun DemoNoUiPaymentScreenPreview() {
    JudoKitAndroidTheme {
        DemoNoUiPaymentScreen(
            state = DemoNoUiPaymentUiState.PayWithCard,
            initialCardInput = CardInputState(),
            onPayment = {},
            onPreAuth = {},
            onCheck = {},
            onBack = {},
        )
    }
}
