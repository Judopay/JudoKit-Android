package com.judokit.android.examples.feature.featurelist

import android.net.Uri
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.feature.result.Result
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.model.JudoPaymentResult

enum class TransactionDialogState { HIDDEN, INPUT, LOADING }

data class DemoFeatureListUiState(
    val features: List<DemoFeature> = DemoFeature.entries,
    val transactionDialog: TransactionDialogState = TransactionDialogState.HIDDEN,
    val errorMessage: String? = null,
    val isImportDialogVisible: Boolean = false,
)

sealed interface DemoFeatureListUiIntent {
    data class FeatureSelected(
        val feature: DemoFeature,
    ) : DemoFeatureListUiIntent

    /** A payment that this screen started, in the SDK or on another screen, finished. */
    data class PaymentResultReceived(
        val result: JudoPaymentResult,
    ) : DemoFeatureListUiIntent

    data class TransactionDetailsRequested(
        val receiptId: String,
    ) : DemoFeatureListUiIntent

    data object TransactionDialogDismissed : DemoFeatureListUiIntent

    data object ErrorDismissed : DemoFeatureListUiIntent

    data object ImportSettingsClicked : DemoFeatureListUiIntent

    data object ImportSettingsDismissed : DemoFeatureListUiIntent

    data class ImportSettings(
        val json: String,
    ) : DemoFeatureListUiIntent

    data class ImportSettingsFile(
        val uri: Uri,
    ) : DemoFeatureListUiIntent
}

sealed interface DemoFeatureListUiEffect {
    /** Start the SDK's own payment UI. */
    data class LaunchJudoWidget(
        val judo: Judo,
    ) : DemoFeatureListUiEffect

    /** Start the Activity that pays through the SDK without its UI. */
    data class LaunchNoUiPayment(
        val judo: Judo,
    ) : DemoFeatureListUiEffect

    data object OpenTokenPayments : DemoFeatureListUiEffect

    data class OpenResult(
        val result: Result,
    ) : DemoFeatureListUiEffect

    data class ShowMessage(
        val message: String,
    ) : DemoFeatureListUiEffect

    data class ShowImportSettingsResult(
        val result: ImportSettingsResult,
    ) : DemoFeatureListUiEffect
}

/** The UI state that [intent] leads to straight away. Work it starts updates the state when it finishes. */
internal fun reduce(
    state: DemoFeatureListUiState,
    intent: DemoFeatureListUiIntent,
): DemoFeatureListUiState =
    when (intent) {
        is DemoFeatureListUiIntent.TransactionDetailsRequested -> state.copy(transactionDialog = TransactionDialogState.LOADING)
        DemoFeatureListUiIntent.TransactionDialogDismissed -> state.copy(transactionDialog = TransactionDialogState.HIDDEN)
        DemoFeatureListUiIntent.ErrorDismissed -> state.copy(errorMessage = null)
        DemoFeatureListUiIntent.ImportSettingsClicked -> state.copy(isImportDialogVisible = true)
        DemoFeatureListUiIntent.ImportSettingsDismissed,
        is DemoFeatureListUiIntent.ImportSettings,
        is DemoFeatureListUiIntent.ImportSettingsFile,
        -> state.copy(isImportDialogVisible = false)
        is DemoFeatureListUiIntent.FeatureSelected,
        is DemoFeatureListUiIntent.PaymentResultReceived,
        -> state
    }

/** Shows [message] in the error dialog, in place of the transaction dialog. */
internal fun DemoFeatureListUiState.withError(message: String): DemoFeatureListUiState =
    copy(transactionDialog = TransactionDialogState.HIDDEN, errorMessage = message)
