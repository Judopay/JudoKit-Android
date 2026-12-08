package com.judokit.android.examples.feature.featurelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.judokit.android.examples.data.judo.JudoConfigurationRepository
import com.judokit.android.examples.data.settings.SettingsRepository
import com.judokit.android.examples.data.transaction.TransactionRepository
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.LaunchJudoWidget
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.LaunchNoUiPayment
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.OpenResult
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.OpenTokenPayments
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.ShowImportSettingsResult
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.ShowMessage
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.ErrorDismissed
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.FeatureSelected
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.ImportSettings
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.ImportSettingsClicked
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.ImportSettingsDismissed
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.ImportSettingsFile
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.PaymentResultReceived
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.TransactionDetailsRequested
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.TransactionDialogDismissed
import com.judokit.android.examples.feature.result.PaymentOutcome
import com.judokit.android.examples.feature.result.USER_CANCELLED_MESSAGE
import com.judokit.android.examples.feature.result.toPaymentOutcome
import com.judokit.android.examples.ui.common.mainViewModelScope
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.model.PaymentWidgetType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val INVALID_SETTINGS_MESSAGE = "An error occurred, please check your settings."

class DemoFeatureListViewModel(
    private val judoConfigurationRepository: JudoConfigurationRepository,
    private val transactionRepository: TransactionRepository,
    private val settingsRepository: SettingsRepository,
    coroutineScope: CoroutineScope = mainViewModelScope(),
) : ViewModel(coroutineScope) {
    private val _uiState = MutableStateFlow(DemoFeatureListUiState())
    val uiState: StateFlow<DemoFeatureListUiState> = _uiState.asStateFlow()

    // A Channel rather than a SharedFlow: a payment result can arrive before the screen is STARTED
    // (e.g. after process death), and the effect it leads to must wait for the screen, not be dropped.
    private val _effects = Channel<DemoFeatureListUiEffect>(Channel.BUFFERED)
    val effects: Flow<DemoFeatureListUiEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: DemoFeatureListUiIntent) {
        _uiState.update { reduce(it, intent) }
        when (intent) {
            is FeatureSelected -> selectFeature(intent.feature)
            is PaymentResultReceived -> showOutcome(intent.result.toPaymentOutcome())
            is TransactionDetailsRequested -> fetchTransaction(intent.receiptId)
            is ImportSettings -> _effects.trySend(ShowImportSettingsResult(settingsRepository.importSettings(intent.json)))
            is ImportSettingsFile ->
                viewModelScope.launch {
                    _effects.send(ShowImportSettingsResult(settingsRepository.importSettings(intent.uri)))
                }
            TransactionDialogDismissed, ErrorDismissed, ImportSettingsClicked, ImportSettingsDismissed -> Unit
        }
    }

    private fun selectFeature(feature: DemoFeature) {
        val judo = createJudo(feature.widgetType) ?: return
        when (feature) {
            DemoFeature.GET_TRANSACTION_DETAILS -> _uiState.update { it.copy(transactionDialog = TransactionDialogState.INPUT) }
            DemoFeature.NO_UI -> _effects.trySend(LaunchNoUiPayment(judo))
            DemoFeature.TOKEN_PAYMENTS -> _effects.trySend(OpenTokenPayments)
            else -> _effects.trySend(LaunchJudoWidget(judo))
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun fetchTransaction(receiptId: String) {
        val judo = createJudo(PaymentWidgetType.CARD_PAYMENT) ?: return
        viewModelScope.launch {
            try {
                showOutcome(transactionRepository.fetchTransaction(judo, receiptId).toPaymentOutcome())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The request can fail in many ways (I/O, HTTP, parsing): each is shown, none is fatal.
                _uiState.update { it.withError(e.message ?: "An error occurred") }
            }
        }
    }

    private fun createJudo(widgetType: PaymentWidgetType): Judo? =
        try {
            judoConfigurationRepository.createJudo(widgetType)
        } catch (e: IllegalArgumentException) {
            _uiState.update { it.withError(e.message ?: INVALID_SETTINGS_MESSAGE) }
            null
        } catch (e: IllegalStateException) {
            _uiState.update { it.withError(e.message ?: INVALID_SETTINGS_MESSAGE) }
            null
        }

    private fun showOutcome(outcome: PaymentOutcome) {
        _uiState.update { it.copy(transactionDialog = TransactionDialogState.HIDDEN) }
        _effects.trySend(
            when (outcome) {
                is PaymentOutcome.ShowResult -> OpenResult(outcome.result)
                PaymentOutcome.UserCancelled -> ShowMessage(USER_CANCELLED_MESSAGE)
            },
        )
    }
}

private val DemoFeature.widgetType: PaymentWidgetType
    get() =
        when (this) {
            DemoFeature.GET_TRANSACTION_DETAILS,
            DemoFeature.PAYMENT,
            DemoFeature.NO_UI,
            -> PaymentWidgetType.CARD_PAYMENT
            DemoFeature.PREAUTH -> PaymentWidgetType.PRE_AUTH
            DemoFeature.CREATE_CARD_TOKEN -> PaymentWidgetType.CREATE_CARD_TOKEN
            DemoFeature.CHECK_CARD -> PaymentWidgetType.CHECK_CARD
            DemoFeature.PAYMENT_METHODS -> PaymentWidgetType.PAYMENT_METHODS
            DemoFeature.PREAUTH_PAYMENT_METHODS -> PaymentWidgetType.PRE_AUTH_PAYMENT_METHODS
            DemoFeature.SERVER_TO_SERVER_PAYMENT_METHODS -> PaymentWidgetType.SERVER_TO_SERVER_PAYMENT_METHODS
            DemoFeature.GOOGLE_PAY_PAYMENT -> PaymentWidgetType.GOOGLE_PAY
            DemoFeature.GOOGLE_PAY_PREAUTH -> PaymentWidgetType.PRE_AUTH_GOOGLE_PAY
            DemoFeature.TOKEN_PAYMENTS -> PaymentWidgetType.TOKEN_PAYMENT
        }
