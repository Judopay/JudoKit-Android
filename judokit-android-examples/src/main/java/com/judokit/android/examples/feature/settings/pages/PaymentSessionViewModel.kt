package com.judokit.android.examples.feature.settings.pages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.judokit.android.examples.data.paymentsession.PaymentSessionRepository
import com.judokit.android.examples.ui.common.mainViewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class PaymentSessionUiState(
    val isLoading: Boolean = false,
)

sealed interface PaymentSessionUiIntent {
    data object GenerateClicked : PaymentSessionUiIntent
}

sealed interface PaymentSessionUiEffect {
    data object SessionCreated : PaymentSessionUiEffect

    data class ShowError(
        val message: String,
    ) : PaymentSessionUiEffect
}

/** Generates the payment session that the "payment session" authorization mode pays with. */
class PaymentSessionViewModel(
    private val paymentSessionRepository: PaymentSessionRepository,
    coroutineScope: CoroutineScope = mainViewModelScope(),
) : ViewModel(coroutineScope) {
    private val _uiState = MutableStateFlow(PaymentSessionUiState())
    val uiState: StateFlow<PaymentSessionUiState> = _uiState.asStateFlow()

    private val _effects = Channel<PaymentSessionUiEffect>(Channel.BUFFERED)
    val effects: Flow<PaymentSessionUiEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: PaymentSessionUiIntent) {
        when (intent) {
            PaymentSessionUiIntent.GenerateClicked -> generate()
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun generate() {
        if (_uiState.value.isLoading) return
        _uiState.value = PaymentSessionUiState(isLoading = true)
        viewModelScope.launch {
            val effect =
                try {
                    paymentSessionRepository.createPaymentSession()
                    PaymentSessionUiEffect.SessionCreated
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // The request can fail in many ways (I/O, HTTP, parsing): each is shown, none is fatal.
                    PaymentSessionUiEffect.ShowError(e.localizedMessage ?: "Failed to generate payment session.")
                }
            _uiState.value = PaymentSessionUiState(isLoading = false)
            _effects.send(effect)
        }
    }

    companion object {
        fun factory(paymentSessionRepository: PaymentSessionRepository) =
            viewModelFactory { initializer { PaymentSessionViewModel(paymentSessionRepository) } }
    }
}
