package com.judokit.android.examples.feature.tokenpayments

import androidx.lifecycle.ViewModel
import com.judokit.android.examples.data.judo.JudoConfigurationRepository
import com.judokit.android.examples.feature.result.PaymentOutcome
import com.judokit.android.examples.feature.result.USER_CANCELLED_MESSAGE
import com.judokit.android.examples.feature.result.toPaymentOutcome
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiEffect.Finish
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiEffect.LaunchTokenPayment
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiEffect.LaunchTokenizeCard
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiEffect.OpenResult
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiEffect.ShowMessage
import com.judokit.android.examples.ui.common.mainViewModelScope
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.api.model.response.CardToken
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.PaymentWidgetType
import com.judopay.judokit.android.model.isTokenPayment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

class TokenPaymentsViewModel(
    private val judoConfigurationRepository: JudoConfigurationRepository,
    coroutineScope: CoroutineScope = mainViewModelScope(),
) : ViewModel(coroutineScope) {
    private val _uiState = MutableStateFlow(TokenPaymentsUiState())
    val uiState: StateFlow<TokenPaymentsUiState> = _uiState.asStateFlow()

    // A Channel so a payment result that arrives before the screen is STARTED isn't dropped.
    private val _effects = Channel<TokenPaymentsUiEffect>(Channel.BUFFERED)
    val effects: Flow<TokenPaymentsUiEffect> = _effects.receiveAsFlow()

    // The settings, built on first use so every transaction on this screen shares them (and their
    // payment reference). If building fails it is tried again on the next transaction.
    private val baseJudo by lazy { judoConfigurationRepository.createJudo(PaymentWidgetType.TOKEN_PAYMENT) }

    fun onIntent(intent: TokenPaymentsUiIntent) {
        _uiState.update { reduce(it, intent) }
        when (intent) {
            TokenPaymentsUiIntent.TokenizeCardClicked -> launch(PaymentWidgetType.CREATE_CARD_TOKEN, ::LaunchTokenizeCard)
            TokenPaymentsUiIntent.TokenPaymentClicked -> launch(PaymentWidgetType.TOKEN_PAYMENT, ::LaunchTokenPayment)
            TokenPaymentsUiIntent.TokenPreAuthClicked -> launch(PaymentWidgetType.TOKEN_PRE_AUTH, ::LaunchTokenPayment)
            is TokenPaymentsUiIntent.TokenizeCardResultReceived -> onTokenizeCardResult(intent.result)
            is TokenPaymentsUiIntent.TokenPaymentResultReceived -> _effects.trySend(Finish(intent.result))
            is TokenPaymentsUiIntent.SchemeChanged,
            is TokenPaymentsUiIntent.TokenChanged,
            is TokenPaymentsUiIntent.LastFourChanged,
            is TokenPaymentsUiIntent.SecurityCodeChanged,
            is TokenPaymentsUiIntent.CardholderNameChanged,
            -> Unit
        }
    }

    private fun launch(
        widgetType: PaymentWidgetType,
        effect: (Judo) -> TokenPaymentsUiEffect,
    ) {
        val judo =
            try {
                createJudo(widgetType)
            } catch (e: IllegalArgumentException) {
                return onLaunchFailed(e)
            } catch (e: IllegalStateException) {
                return onLaunchFailed(e)
            }
        _effects.trySend(effect(judo))
    }

    private fun onLaunchFailed(error: RuntimeException) {
        _uiState.update { it.copy(isBusy = false) }
        _effects.trySend(ShowMessage(error.message ?: "An error occurred, please check your settings."))
    }

    private fun onTokenizeCardResult(result: JudoPaymentResult) {
        if (result is JudoPaymentResult.Success) {
            if (result.result.cardDetails
                    ?.token
                    .isNullOrBlank()
            ) {
                _effects.trySend(ShowMessage("Card token not found"))
            }
            return
        }
        _effects.trySend(
            when (val outcome = result.toPaymentOutcome()) {
                is PaymentOutcome.ShowResult -> OpenResult(outcome.result)
                PaymentOutcome.UserCancelled -> ShowMessage(USER_CANCELLED_MESSAGE)
            },
        )
    }

    /** The settings for [widgetType], paying with the card in the form. */
    private fun createJudo(widgetType: PaymentWidgetType): Judo {
        val state = _uiState.value
        return with(baseJudo) {
            Judo
                .Builder(widgetType)
                .setJudoId(judoId)
                .setAuthorization(authorization)
                .setIsSandboxed(isSandboxed)
                .setAmount(amount)
                .setReference(reference)
                .setUiConfiguration(uiConfiguration)
                .setPaymentMethods(paymentMethods.clone())
                .setSupportedCardNetworks(supportedCardNetworks.clone())
                .setPrimaryAccountDetails(primaryAccountDetails)
                .setAddress(address)
                .setInitialRecurringPayment(initialRecurringPayment)
                .setNetworkTimeout(networkTimeout)
                .setChallengeRequestIndicator(challengeRequestIndicator)
                .setScaExemption(scaExemption)
                .setMobileNumber(mobileNumber)
                .setPhoneCountryCode(phoneCountryCode)
                .setEmailAddress(emailAddress)
                .setThreeDSTwoMaxTimeout(threeDSTwoMaxTimeout)
                .setThreeDSTwoMessageVersion(threeDSTwoMessageVersion)
                .setDelayedAuthorisation(delayedAuthorisation)
                .setAllowIncrement(allowIncrement)
                .setCardToken(if (widgetType.isTokenPayment) state.toCardToken() else null)
                .setCardSecurityCode(state.securityCode.ifBlank { null })
                .setExtras(extras)
                .build()
        }
    }
}

private fun TokenPaymentsUiState.toCardToken() =
    CardToken(lastFour = lastFour, token = token, type = scheme.toIntOrNull() ?: 0, cardHolderName = cardholderName)
