package com.judokit.android.examples.feature.tokenpayments

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.judokit.android.examples.feature.result.Result
import com.judokit.android.examples.ui.common.CollectEffects
import com.judopay.judokit.android.JudoActivityResultContracts
import com.judopay.judokit.android.model.JudoPaymentResult

/** The token payments destination: connects [TokenPaymentsScreen] to its [TokenPaymentsViewModel]. */
@Composable
@Suppress("LongParameterList")
fun TokenPaymentsRoute(
    viewModel: TokenPaymentsViewModel,
    snackbarHostState: SnackbarHostState,
    onOpenResult: (Result) -> Unit,
    onShowMessage: (String) -> Unit,
    onFinish: (JudoPaymentResult) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val tokenizeCardLauncher =
        rememberLauncherForActivityResult(JudoActivityResultContracts.CreateCardToken()) {
            viewModel.onIntent(TokenPaymentsUiIntent.TokenizeCardResultReceived(it))
        }
    val tokenPaymentLauncher =
        rememberLauncherForActivityResult(JudoActivityResultContracts.CardTokenPayment()) {
            viewModel.onIntent(TokenPaymentsUiIntent.TokenPaymentResultReceived(it))
        }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is TokenPaymentsUiEffect.LaunchTokenizeCard -> tokenizeCardLauncher.launch(effect.judo)
            is TokenPaymentsUiEffect.LaunchTokenPayment -> tokenPaymentLauncher.launch(effect.judo)
            is TokenPaymentsUiEffect.OpenResult -> onOpenResult(effect.result)
            is TokenPaymentsUiEffect.ShowMessage -> onShowMessage(effect.message)
            is TokenPaymentsUiEffect.Finish -> onFinish(effect.result)
        }
    }

    TokenPaymentsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        onClose = onClose,
        modifier = modifier,
    )
}
