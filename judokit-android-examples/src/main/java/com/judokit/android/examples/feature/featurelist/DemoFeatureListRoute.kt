package com.judokit.android.examples.feature.featurelist

import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.judokit.android.examples.feature.noui.DemoNoUiPaymentActivity
import com.judokit.android.examples.feature.result.Result
import com.judokit.android.examples.feature.settings.ImportSettingsDialog
import com.judokit.android.examples.feature.settings.showImportSettingsResult
import com.judokit.android.examples.ui.common.CollectEffects
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.JudoActivityResultContracts
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.PaymentWidgetType

private val SETTINGS_FILE_TYPES = arrayOf("application/json", "text/plain", "*/*")

/** The feature list destination: connects [DemoFeatureListScreen] to its [DemoFeatureListViewModel]. */
@Composable
@Suppress("LongParameterList")
fun DemoFeatureListRoute(
    viewModel: DemoFeatureListViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit,
    onOpenTokenPayments: () -> Unit,
    onOpenResult: (Result) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Launchers are registered on every composition of this destination, so a result that arrives
    // after the Activity is recreated (even after process death) is still delivered.
    val onPaymentResult: (JudoPaymentResult) -> Unit = { viewModel.onIntent(PaymentResultReceived(it)) }
    val judoLaunchers = rememberJudoLaunchers(onPaymentResult)
    val noUiPaymentLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            onPaymentResult(JudoActivityResultContracts.CardPayment().parseResult(it.resultCode, it.data))
        }
    val pickFileLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let { viewModel.onIntent(ImportSettingsFile(it)) }
        }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is LaunchJudoWidget -> judoLaunchers[effect.judo.paymentWidgetType]?.launch(effect.judo)
            is LaunchNoUiPayment -> noUiPaymentLauncher.launch(DemoNoUiPaymentActivity.createIntent(context, effect.judo))
            OpenTokenPayments -> onOpenTokenPayments()
            is OpenResult -> onOpenResult(effect.result)
            is ShowMessage -> onShowMessage(effect.message)
            is ShowImportSettingsResult -> context.showImportSettingsResult(effect.result)
        }
    }

    DemoFeatureListScreen(
        features = state.features,
        snackbarHostState = snackbarHostState,
        onFeatureClick = { viewModel.onIntent(FeatureSelected(it)) },
        onSettingsClick = onOpenSettings,
        onImportSettingsClick = { viewModel.onIntent(ImportSettingsClicked) },
        modifier = modifier,
    )

    if (state.transactionDialog != TransactionDialogState.HIDDEN) {
        GetTransactionDialog(
            isLoading = state.transactionDialog == TransactionDialogState.LOADING,
            onConfirm = { viewModel.onIntent(TransactionDetailsRequested(it)) },
            onDismiss = { viewModel.onIntent(TransactionDialogDismissed) },
        )
    }
    state.errorMessage?.let { message ->
        ErrorDialog(message = message, onDismiss = { viewModel.onIntent(ErrorDismissed) })
    }
    if (state.isImportDialogVisible) {
        ImportSettingsDialog(
            onImport = { viewModel.onIntent(ImportSettings(it)) },
            onPickFile = { pickFileLauncher.launch(SETTINGS_FILE_TYPES) },
            onDismiss = { viewModel.onIntent(ImportSettingsDismissed) },
        )
    }
}

/** One launcher per SDK payment screen, each started with its own typed contract. */
@Composable
private fun rememberJudoLaunchers(
    onResult: (JudoPaymentResult) -> Unit,
): Map<PaymentWidgetType, ManagedActivityResultLauncher<Judo, JudoPaymentResult>> {
    val cardPayment = rememberLauncherForActivityResult(JudoActivityResultContracts.CardPayment(), onResult)
    val preAuth = rememberLauncherForActivityResult(JudoActivityResultContracts.CardPreAuth(), onResult)
    val createCardToken = rememberLauncherForActivityResult(JudoActivityResultContracts.CreateCardToken(), onResult)
    val checkCard = rememberLauncherForActivityResult(JudoActivityResultContracts.CheckCard(), onResult)
    val googlePay = rememberLauncherForActivityResult(JudoActivityResultContracts.GooglePay(), onResult)
    val preAuthGooglePay = rememberLauncherForActivityResult(JudoActivityResultContracts.PreAuthGooglePay(), onResult)
    val paymentMethods = rememberLauncherForActivityResult(JudoActivityResultContracts.PaymentMethods(), onResult)
    val preAuthPaymentMethods = rememberLauncherForActivityResult(JudoActivityResultContracts.PreAuthPaymentMethods(), onResult)
    val serverToServerPaymentMethods =
        rememberLauncherForActivityResult(JudoActivityResultContracts.ServerToServerPaymentMethods(), onResult)
    // Each launcher is remembered, so the map only needs building once.
    return remember {
        mapOf(
            PaymentWidgetType.CARD_PAYMENT to cardPayment,
            PaymentWidgetType.PRE_AUTH to preAuth,
            PaymentWidgetType.CREATE_CARD_TOKEN to createCardToken,
            PaymentWidgetType.CHECK_CARD to checkCard,
            PaymentWidgetType.GOOGLE_PAY to googlePay,
            PaymentWidgetType.PRE_AUTH_GOOGLE_PAY to preAuthGooglePay,
            PaymentWidgetType.PAYMENT_METHODS to paymentMethods,
            PaymentWidgetType.PRE_AUTH_PAYMENT_METHODS to preAuthPaymentMethods,
            PaymentWidgetType.SERVER_TO_SERVER_PAYMENT_METHODS to serverToServerPaymentMethods,
        )
    }
}
