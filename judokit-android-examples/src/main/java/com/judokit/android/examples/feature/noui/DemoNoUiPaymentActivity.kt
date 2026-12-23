package com.judokit.android.examples.feature.noui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme
import com.judopay.judokit.android.JUDO_OPTIONS
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.JudoCardTransactionClient
import com.judopay.judokit.android.model.code
import com.judopay.judokit.android.model.toIntent
import kotlinx.coroutines.launch

/**
 * Pays with [JudoCardTransactionClient], the SDK's API for paying without its UI.
 *
 * This is the app's one screen outside `MainActivity`: the client hosts the 3DS2 challenge on an
 * Activity (or Fragment) that creates it before it is STARTED, so that a challenge result survives
 * the Activity being recreated, even after process death. A Compose destination can't do that.
 * The result is returned with [setResult], like the SDK's own payment screens.
 */
class DemoNoUiPaymentActivity : ComponentActivity() {
    private val judo: Judo by lazy {
        requireNotNull(intent.parcelable<Judo>(JUDO_OPTIONS)) { "Judo object is required" }.apply {
            address?.administrativeDivision = ""
        }
    }

    private val viewModel: DemoNoUiPaymentViewModel by viewModels { DemoNoUiPaymentViewModel.factory(judo) }

    private lateinit var client: JudoCardTransactionClient

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Created on every onCreate (before STARTED) so a recreated Activity, even after process
        // death during the 3DS2 challenge, re-registers the challenge launcher and gets the result.
        client =
            JudoCardTransactionClient.create(this, judo) {
                viewModel.onIntent(DemoNoUiPaymentUiIntent.ResultReceived(it))
            }

        setContent {
            JudoKitAndroidTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                DemoNoUiPaymentScreen(
                    state = state,
                    initialCardInput = viewModel.initialCardInput,
                    onPayment = { viewModel.onIntent(DemoNoUiPaymentUiIntent.PaymentClicked(it)) },
                    onPreAuth = { viewModel.onIntent(DemoNoUiPaymentUiIntent.PreAuthClicked(it)) },
                    onCheck = { viewModel.onIntent(DemoNoUiPaymentUiIntent.CheckClicked(it)) },
                    onBack = { onBackPressedDispatcher.onBackPressed() },
                )
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.effects.collect(::handleEffect)
            }
        }
    }

    private fun handleEffect(effect: DemoNoUiPaymentUiEffect) {
        when (effect) {
            is DemoNoUiPaymentUiEffect.StartTransaction ->
                when (val request = effect.request) {
                    is TransactionRequest.Payment -> client.payment(request.details)
                    is TransactionRequest.PreAuth -> client.preAuth(request.details)
                    is TransactionRequest.Check -> client.check(request.details)
                }
            is DemoNoUiPaymentUiEffect.Finish -> {
                setResult(effect.result.code, effect.result.toIntent())
                finish()
            }
        }
    }

    companion object {
        fun createIntent(
            context: Context,
            judo: Judo,
        ): Intent = Intent(context, DemoNoUiPaymentActivity::class.java).putExtra(JUDO_OPTIONS, judo)
    }
}

private inline fun <reified T : Parcelable> Intent.parcelable(key: String): T? =
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> getParcelableExtra(key, T::class.java)
        else -> {
            @Suppress("DEPRECATION")
            getParcelableExtra(key) as? T
        }
    }
