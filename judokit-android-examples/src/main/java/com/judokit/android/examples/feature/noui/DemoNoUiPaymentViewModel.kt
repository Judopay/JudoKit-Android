package com.judokit.android.examples.feature.noui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.judokit.android.examples.ui.common.mainViewModelScope
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.TransactionDetails
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/** Which transaction, if any, is in progress. */
sealed interface DemoNoUiPaymentUiState {
    data object Idle : DemoNoUiPaymentUiState

    data object PayWithCard : DemoNoUiPaymentUiState

    data object PreAuthWithCard : DemoNoUiPaymentUiState

    data object CheckCard : DemoNoUiPaymentUiState
}

data class CardInputState(
    val cardNumber: String = "4000000000000002",
    val expirationDate: String = "12/30",
    val cardholderName: String = "CHALLENGE",
    val securityNumber: String = "543",
)

sealed interface DemoNoUiPaymentUiIntent {
    data class PaymentClicked(
        val cardInput: CardInputState,
    ) : DemoNoUiPaymentUiIntent

    data class PreAuthClicked(
        val cardInput: CardInputState,
    ) : DemoNoUiPaymentUiIntent

    data class CheckClicked(
        val cardInput: CardInputState,
    ) : DemoNoUiPaymentUiIntent

    data class ResultReceived(
        val result: JudoPaymentResult,
    ) : DemoNoUiPaymentUiIntent
}

sealed interface DemoNoUiPaymentUiEffect {
    /** Start [request] on the Activity's [com.judopay.judokit.android.JudoCardTransactionClient]. */
    data class StartTransaction(
        val request: TransactionRequest,
    ) : DemoNoUiPaymentUiEffect

    /** The transaction finished: return [result] to the screen that opened this one. */
    data class Finish(
        val result: JudoPaymentResult,
    ) : DemoNoUiPaymentUiEffect
}

/** A transaction to start on the [com.judopay.judokit.android.JudoCardTransactionClient]. */
sealed interface TransactionRequest {
    val details: TransactionDetails

    data class Payment(
        override val details: TransactionDetails,
    ) : TransactionRequest

    data class PreAuth(
        override val details: TransactionDetails,
    ) : TransactionRequest

    data class Check(
        override val details: TransactionDetails,
    ) : TransactionRequest
}

/** The UI state that [intent] leads to. */
internal fun reduce(intent: DemoNoUiPaymentUiIntent): DemoNoUiPaymentUiState =
    when (intent) {
        is DemoNoUiPaymentUiIntent.PaymentClicked -> DemoNoUiPaymentUiState.PayWithCard
        is DemoNoUiPaymentUiIntent.PreAuthClicked -> DemoNoUiPaymentUiState.PreAuthWithCard
        is DemoNoUiPaymentUiIntent.CheckClicked -> DemoNoUiPaymentUiState.CheckCard
        is DemoNoUiPaymentUiIntent.ResultReceived -> DemoNoUiPaymentUiState.Idle
    }

/**
 * The [com.judopay.judokit.android.JudoCardTransactionClient] is bound to the Activity (it registers
 * the 3DS2 challenge launcher), so the Activity owns it: this ViewModel asks it to start a
 * transaction with [DemoNoUiPaymentUiEffect.StartTransaction] and receives the outcome as
 * [DemoNoUiPaymentUiIntent.ResultReceived].
 */
class DemoNoUiPaymentViewModel(
    private val judo: Judo,
    coroutineScope: CoroutineScope = mainViewModelScope(),
) : ViewModel(coroutineScope) {
    private val _uiState = MutableStateFlow<DemoNoUiPaymentUiState>(DemoNoUiPaymentUiState.Idle)
    val uiState: StateFlow<DemoNoUiPaymentUiState> = _uiState.asStateFlow()

    // A Channel rather than a SharedFlow: after process death the result can arrive while the
    // Activity is only CREATED and not yet collecting, and must not be dropped.
    private val _effects = Channel<DemoNoUiPaymentUiEffect>(Channel.BUFFERED)
    val effects: Flow<DemoNoUiPaymentUiEffect> = _effects.receiveAsFlow()

    val initialCardInput = CardInputState()

    fun onIntent(intent: DemoNoUiPaymentUiIntent) {
        _uiState.value = reduce(intent)
        _effects.trySend(
            when (intent) {
                is DemoNoUiPaymentUiIntent.PaymentClicked -> start(TransactionRequest.Payment(transactionDetails(intent.cardInput)))
                is DemoNoUiPaymentUiIntent.PreAuthClicked -> start(TransactionRequest.PreAuth(transactionDetails(intent.cardInput)))
                is DemoNoUiPaymentUiIntent.CheckClicked -> start(TransactionRequest.Check(transactionDetails(intent.cardInput)))
                is DemoNoUiPaymentUiIntent.ResultReceived -> DemoNoUiPaymentUiEffect.Finish(intent.result)
            },
        )
    }

    private fun start(request: TransactionRequest) = DemoNoUiPaymentUiEffect.StartTransaction(request)

    private fun transactionDetails(cardInput: CardInputState): TransactionDetails =
        TransactionDetails
            .Builder()
            .setEmail(judo.emailAddress)
            .setCountryCode(judo.address?.countryCode.toString())
            .setPhoneCountryCode(judo.phoneCountryCode)
            .setMobileNumber(judo.mobileNumber)
            .setAddressLine1(judo.address?.line1)
            .setAddressLine2(judo.address?.line2)
            .setAddressLine3(judo.address?.line3)
            .setCity(judo.address?.town)
            .setPostalCode(judo.address?.postCode)
            .setAdministrativeDivision(judo.address?.state)
            .setCardNumber(cardInput.cardNumber)
            .setExpirationDate(cardInput.expirationDate)
            .setCardHolderName(cardInput.cardholderName)
            .setSecurityNumber(cardInput.securityNumber)
            .build()

    companion object {
        fun factory(judo: Judo) = viewModelFactory { initializer { DemoNoUiPaymentViewModel(judo) } }
    }
}
