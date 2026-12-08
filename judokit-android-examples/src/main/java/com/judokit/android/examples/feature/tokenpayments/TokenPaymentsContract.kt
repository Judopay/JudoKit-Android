package com.judokit.android.examples.feature.tokenpayments

import com.judokit.android.examples.feature.result.Result
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.model.CardNetwork
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.securityCodeLength

private const val SCHEME_MAX_LENGTH = 2
private const val LAST_FOUR_LENGTH = 4

data class TokenPaymentsUiState(
    val scheme: String = "",
    val token: String = "",
    val lastFour: String = "",
    val securityCode: String = "",
    val cardholderName: String = "",
    val isBusy: Boolean = false,
) {
    val isFormValid: Boolean
        get() = scheme.isNotBlank() && token.isNotBlank() && lastFour.isNotBlank()

    val securityCodeLength: Int
        get() = CardNetwork.withIdentifier(scheme.toIntOrNull() ?: 0).securityCodeLength
}

sealed interface TokenPaymentsUiIntent {
    data class SchemeChanged(
        val value: String,
    ) : TokenPaymentsUiIntent

    data class TokenChanged(
        val value: String,
    ) : TokenPaymentsUiIntent

    data class LastFourChanged(
        val value: String,
    ) : TokenPaymentsUiIntent

    data class SecurityCodeChanged(
        val value: String,
    ) : TokenPaymentsUiIntent

    data class CardholderNameChanged(
        val value: String,
    ) : TokenPaymentsUiIntent

    data object TokenizeCardClicked : TokenPaymentsUiIntent

    data class TokenizeCardResultReceived(
        val result: JudoPaymentResult,
    ) : TokenPaymentsUiIntent

    data object TokenPaymentClicked : TokenPaymentsUiIntent

    data object TokenPreAuthClicked : TokenPaymentsUiIntent

    data class TokenPaymentResultReceived(
        val result: JudoPaymentResult,
    ) : TokenPaymentsUiIntent
}

sealed interface TokenPaymentsUiEffect {
    /** Start the SDK screen that saves a new card and returns its token. */
    data class LaunchTokenizeCard(
        val judo: Judo,
    ) : TokenPaymentsUiEffect

    /** Start the SDK screen that pays, or pre-authorises, with the card token. */
    data class LaunchTokenPayment(
        val judo: Judo,
    ) : TokenPaymentsUiEffect

    data class OpenResult(
        val result: Result,
    ) : TokenPaymentsUiEffect

    data class ShowMessage(
        val message: String,
    ) : TokenPaymentsUiEffect

    /** The token payment finished: leave the screen, passing [result] back to where it was opened from. */
    data class Finish(
        val result: JudoPaymentResult,
    ) : TokenPaymentsUiEffect
}

/** The UI state that [intent] leads to. */
internal fun reduce(
    state: TokenPaymentsUiState,
    intent: TokenPaymentsUiIntent,
): TokenPaymentsUiState =
    when (intent) {
        is TokenPaymentsUiIntent.SchemeChanged -> state.copy(scheme = intent.value.take(SCHEME_MAX_LENGTH))
        is TokenPaymentsUiIntent.TokenChanged -> state.copy(token = intent.value)
        is TokenPaymentsUiIntent.LastFourChanged -> state.copy(lastFour = intent.value.take(LAST_FOUR_LENGTH))
        is TokenPaymentsUiIntent.SecurityCodeChanged -> state.copy(securityCode = intent.value.take(state.securityCodeLength))
        is TokenPaymentsUiIntent.CardholderNameChanged -> state.copy(cardholderName = intent.value)
        TokenPaymentsUiIntent.TokenizeCardClicked,
        TokenPaymentsUiIntent.TokenPaymentClicked,
        TokenPaymentsUiIntent.TokenPreAuthClicked,
        -> state.copy(isBusy = true)
        is TokenPaymentsUiIntent.TokenizeCardResultReceived -> state.withTokenizedCard(intent.result).copy(isBusy = false)
        is TokenPaymentsUiIntent.TokenPaymentResultReceived -> state.copy(isBusy = false)
    }

/** Fills in the card that [result] saved, if it returned a token. */
private fun TokenPaymentsUiState.withTokenizedCard(result: JudoPaymentResult): TokenPaymentsUiState {
    val card = (result as? JudoPaymentResult.Success)?.result?.cardDetails
    val token = card?.token
    if (token.isNullOrBlank()) return this
    return copy(
        scheme = card.type.toString(),
        token = token,
        lastFour = card.lastFour ?: "",
        cardholderName = card.cardHolderName ?: "",
    )
}
