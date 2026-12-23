package com.judokit.android.examples.feature.noui

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.judokit.android.examples.testing.testJudo
import com.judokit.android.examples.testing.viewModelTestScope
import com.judopay.judokit.android.model.JudoPaymentResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class DemoNoUiPaymentViewModelTest {
    private fun TestScope.createViewModel() = DemoNoUiPaymentViewModel(testJudo(), viewModelTestScope())

    @Test
    fun `starts a payment with the entered card`() =
        runTest {
            val viewModel = createViewModel()

            viewModel.onIntent(DemoNoUiPaymentUiIntent.PaymentClicked(CardInputState(cardNumber = "4976000000003436")))

            assertThat(viewModel.uiState.value).isEqualTo(DemoNoUiPaymentUiState.PayWithCard)
            viewModel.effects.test {
                val request = (awaitItem() as DemoNoUiPaymentUiEffect.StartTransaction).request
                assertThat(request).isInstanceOf(TransactionRequest.Payment::class.java)
                assertThat(request.details.cardNumber).isEqualTo("4976000000003436")
            }
        }

    @Test
    fun `starts a check for the check action`() =
        runTest {
            val viewModel = createViewModel()

            viewModel.onIntent(DemoNoUiPaymentUiIntent.CheckClicked(CardInputState()))

            assertThat(viewModel.uiState.value).isEqualTo(DemoNoUiPaymentUiState.CheckCard)
            viewModel.effects.test {
                assertThat((awaitItem() as DemoNoUiPaymentUiEffect.StartTransaction).request)
                    .isInstanceOf(TransactionRequest.Check::class.java)
            }
        }

    @Test
    fun `finishes with the transaction's result, even one delivered before anything collects`() =
        runTest {
            val viewModel = createViewModel()
            val result = JudoPaymentResult.UserCancelled()
            viewModel.onIntent(DemoNoUiPaymentUiIntent.PreAuthClicked(CardInputState()))

            viewModel.onIntent(DemoNoUiPaymentUiIntent.ResultReceived(result))

            assertThat(viewModel.uiState.value).isEqualTo(DemoNoUiPaymentUiState.Idle)
            viewModel.effects.test {
                skipItems(1)
                assertThat(awaitItem()).isEqualTo(DemoNoUiPaymentUiEffect.Finish(result))
            }
        }
}
