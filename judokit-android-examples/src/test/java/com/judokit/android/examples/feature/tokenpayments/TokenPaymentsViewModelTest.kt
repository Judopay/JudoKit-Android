package com.judokit.android.examples.feature.tokenpayments

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.judokit.android.examples.feature.result.USER_CANCELLED_MESSAGE
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiIntent.CardholderNameChanged
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiIntent.LastFourChanged
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiIntent.SchemeChanged
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiIntent.SecurityCodeChanged
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsUiIntent.TokenChanged
import com.judokit.android.examples.testing.FakeJudoConfigurationRepository
import com.judokit.android.examples.testing.viewModelTestScope
import com.judopay.judokit.android.api.model.response.CardToken
import com.judopay.judokit.android.model.JudoError
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.JudoResult
import com.judopay.judokit.android.model.PaymentWidgetType
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class TokenPaymentsViewModelTest {
    private val judoConfigurationRepository = FakeJudoConfigurationRepository()

    private fun TestScope.createViewModel() = TokenPaymentsViewModel(judoConfigurationRepository, viewModelTestScope())

    private fun TokenPaymentsViewModel.enterCard() {
        onIntent(SchemeChanged("1"))
        onIntent(TokenChanged("tok_123"))
        onIntent(LastFourChanged("4242"))
        onIntent(SecurityCodeChanged("123"))
        onIntent(CardholderNameChanged("Jane Doe"))
    }

    @Nested
    @DisplayName("reduce")
    inner class Reduce {
        @Test
        fun `limits the scheme to 2 digits and the last four to 4`() {
            val state =
                listOf(SchemeChanged("123"), LastFourChanged("424242"))
                    .fold(TokenPaymentsUiState(), ::reduce)

            assertThat(state.scheme).isEqualTo("12")
            assertThat(state.lastFour).isEqualTo("4242")
        }

        @Test
        fun `limits the security code to the card network's length`() {
            val state = reduce(TokenPaymentsUiState(scheme = "1"), SecurityCodeChanged("123456"))

            assertThat(state.securityCode).hasLength(state.securityCodeLength)
        }

        @Test
        fun `needs a scheme, token and last four to pay`() {
            assertThat(TokenPaymentsUiState(scheme = "1", token = "tok").isFormValid).isFalse()
            assertThat(TokenPaymentsUiState(scheme = "1", token = "tok", lastFour = "4242").isFormValid).isTrue()
        }
    }

    @Nested
    @DisplayName("Tokenizing a card")
    inner class TokenizingACard {
        @Test
        fun `starts the SDK's save card screen and waits for it`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(TokenPaymentsUiIntent.TokenizeCardClicked)

                assertThat(viewModel.uiState.value.isBusy).isTrue()
                viewModel.effects.test {
                    val effect = awaitItem() as TokenPaymentsUiEffect.LaunchTokenizeCard
                    assertThat(effect.judo.paymentWidgetType).isEqualTo(PaymentWidgetType.CREATE_CARD_TOKEN)
                }
            }

        @Test
        fun `fills in the saved card`() =
            runTest {
                val viewModel = createViewModel()
                val card = CardToken(lastFour = "1111", token = "tok_new", type = 2, cardHolderName = "John Doe")

                viewModel.onIntent(TokenPaymentsUiIntent.TokenizeCardClicked)
                viewModel.onIntent(
                    TokenPaymentsUiIntent.TokenizeCardResultReceived(JudoPaymentResult.Success(JudoResult(cardDetails = card))),
                )

                assertThat(viewModel.uiState.value)
                    .isEqualTo(TokenPaymentsUiState(scheme = "2", token = "tok_new", lastFour = "1111", cardholderName = "John Doe"))
            }

        @Test
        fun `reports a saved card without a token`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(TokenPaymentsUiIntent.TokenizeCardResultReceived(JudoPaymentResult.Success(JudoResult())))

                assertThat(viewModel.uiState.value.token).isEmpty()
                viewModel.effects.test {
                    assertThat(awaitItem()).isEqualTo(TokenPaymentsUiEffect.ShowMessage("Card token not found"))
                }
            }

        @Test
        fun `reports a cancellation and shows other errors on the result screen`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(TokenPaymentsUiIntent.TokenizeCardResultReceived(JudoPaymentResult.UserCancelled()))
                viewModel.onIntent(TokenPaymentsUiIntent.TokenizeCardResultReceived(JudoPaymentResult.Error(JudoError(1, "Declined"))))

                viewModel.effects.test {
                    assertThat(awaitItem()).isEqualTo(TokenPaymentsUiEffect.ShowMessage(USER_CANCELLED_MESSAGE))
                    assertThat(awaitItem()).isInstanceOf(TokenPaymentsUiEffect.OpenResult::class.java)
                }
            }
    }

    @Nested
    @DisplayName("Paying with the token")
    inner class PayingWithTheToken {
        @Test
        fun `pays with the card in the form`() =
            runTest {
                val viewModel = createViewModel()
                viewModel.enterCard()

                viewModel.onIntent(TokenPaymentsUiIntent.TokenPaymentClicked)

                viewModel.effects.test {
                    val judo = (awaitItem() as TokenPaymentsUiEffect.LaunchTokenPayment).judo
                    assertThat(judo.paymentWidgetType).isEqualTo(PaymentWidgetType.TOKEN_PAYMENT)
                    assertThat(judo.cardToken?.token).isEqualTo("tok_123")
                    assertThat(judo.cardToken?.lastFour).isEqualTo("4242")
                    assertThat(judo.cardToken?.type).isEqualTo(1)
                    assertThat(judo.cardSecurityCode).isEqualTo("123")
                }
            }

        @Test
        fun `pre-authorises with the token, reusing the settings it read for the first transaction`() =
            runTest {
                val viewModel = createViewModel()
                viewModel.enterCard()

                viewModel.onIntent(TokenPaymentsUiIntent.TokenPaymentClicked)
                viewModel.onIntent(TokenPaymentsUiIntent.TokenPreAuthClicked)

                assertThat(judoConfigurationRepository.requestedWidgetTypes).containsExactly(PaymentWidgetType.TOKEN_PAYMENT)
                viewModel.effects.test {
                    skipItems(1)
                    val judo = (awaitItem() as TokenPaymentsUiEffect.LaunchTokenPayment).judo
                    assertThat(judo.paymentWidgetType).isEqualTo(PaymentWidgetType.TOKEN_PRE_AUTH)
                }
            }

        @Test
        fun `finishes with the payment's result`() =
            runTest {
                val viewModel = createViewModel()
                val result = JudoPaymentResult.Success(JudoResult(receiptId = "123"))
                viewModel.onIntent(TokenPaymentsUiIntent.TokenPaymentClicked)

                viewModel.onIntent(TokenPaymentsUiIntent.TokenPaymentResultReceived(result))

                assertThat(viewModel.uiState.value.isBusy).isFalse()
                viewModel.effects.test {
                    skipItems(1)
                    assertThat(awaitItem()).isEqualTo(TokenPaymentsUiEffect.Finish(result))
                }
            }

        @Test
        fun `reports invalid settings and stays usable`() =
            runTest {
                judoConfigurationRepository.error = IllegalStateException("Judo ID is missing")
                val viewModel = createViewModel()

                viewModel.onIntent(TokenPaymentsUiIntent.TokenPaymentClicked)

                assertThat(viewModel.uiState.value.isBusy).isFalse()
                viewModel.effects.test {
                    assertThat(awaitItem()).isEqualTo(TokenPaymentsUiEffect.ShowMessage("Judo ID is missing"))
                }
            }
    }
}
