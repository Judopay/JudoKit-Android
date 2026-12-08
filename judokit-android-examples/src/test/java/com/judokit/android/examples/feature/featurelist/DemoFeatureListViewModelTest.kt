package com.judokit.android.examples.feature.featurelist

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.LaunchJudoWidget
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.LaunchNoUiPayment
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiEffect.OpenResult
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.FeatureSelected
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent.PaymentResultReceived
import com.judokit.android.examples.feature.result.USER_CANCELLED_MESSAGE
import com.judokit.android.examples.testing.FakeJudoConfigurationRepository
import com.judokit.android.examples.testing.FakeSettingsRepository
import com.judokit.android.examples.testing.FakeTransactionRepository
import com.judokit.android.examples.testing.viewModelTestScope
import com.judopay.judokit.android.model.JudoError
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.JudoResult
import com.judopay.judokit.android.model.PaymentWidgetType
import com.judopay.judokit.android.model.USER_CANCELLED
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.IOException

class DemoFeatureListViewModelTest {
    private val judoConfigurationRepository = FakeJudoConfigurationRepository()
    private val transactionRepository = FakeTransactionRepository()
    private val settingsRepository = FakeSettingsRepository()

    private fun TestScope.createViewModel() =
        DemoFeatureListViewModel(
            judoConfigurationRepository,
            transactionRepository,
            settingsRepository,
            viewModelTestScope(),
        )

    @Nested
    @DisplayName("Selecting a feature")
    inner class SelectingAFeature {
        @Test
        fun `launches the SDK screen for a payment feature, configured for it`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(FeatureSelected(DemoFeature.PREAUTH))

                viewModel.effects.test {
                    val effect = awaitItem()
                    assertThat(effect).isInstanceOf(LaunchJudoWidget::class.java)
                    assertThat((effect as LaunchJudoWidget).judo.paymentWidgetType).isEqualTo(PaymentWidgetType.PRE_AUTH)
                }
            }

        @Test
        fun `opens the token payments screen for token payments`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(FeatureSelected(DemoFeature.TOKEN_PAYMENTS))

                viewModel.effects.test { assertThat(awaitItem()).isEqualTo(DemoFeatureListUiEffect.OpenTokenPayments) }
            }

        @Test
        fun `starts the no-UI payment screen with a card payment configuration`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(FeatureSelected(DemoFeature.NO_UI))

                viewModel.effects.test {
                    val effect = awaitItem() as LaunchNoUiPayment
                    assertThat(effect.judo.paymentWidgetType).isEqualTo(PaymentWidgetType.CARD_PAYMENT)
                }
            }

        @Test
        fun `asks for a receipt ID for transaction details`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(FeatureSelected(DemoFeature.GET_TRANSACTION_DETAILS))

                assertThat(viewModel.uiState.value.transactionDialog).isEqualTo(TransactionDialogState.INPUT)
                viewModel.effects.test { expectNoEvents() }
            }

        @Test
        fun `shows the error instead when the settings are invalid`() =
            runTest {
                judoConfigurationRepository.error = IllegalArgumentException("Invalid amount")
                val viewModel = createViewModel()

                viewModel.onIntent(FeatureSelected(DemoFeature.PAYMENT))

                assertThat(viewModel.uiState.value.errorMessage).isEqualTo("Invalid amount")
                viewModel.effects.test { expectNoEvents() }
            }
    }

    @Nested
    @DisplayName("A payment result")
    inner class PaymentResult {
        @Test
        fun `opens the result screen when the payment succeeded`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(PaymentResultReceived(JudoPaymentResult.Success(JudoResult(receiptId = "123"))))

                viewModel.effects.test {
                    val result = (awaitItem() as OpenResult).result
                    assertThat(result.title).isEqualTo("JudoResult")
                    assertThat(result.items.single { it.title == "receiptId" }.value).isEqualTo("123")
                }
            }

        @Test
        fun `shows a message when the user cancelled`() =
            runTest {
                val viewModel = createViewModel()

                viewModel.onIntent(PaymentResultReceived(JudoPaymentResult.UserCancelled()))

                viewModel.effects.test {
                    assertThat(awaitItem()).isEqualTo(DemoFeatureListUiEffect.ShowMessage(USER_CANCELLED_MESSAGE))
                }
            }

        @Test
        fun `opens the result screen for a cancellation that has details`() =
            runTest {
                val viewModel = createViewModel()
                val error = JudoError(USER_CANCELLED, "Cancelled", mutableListOf(JudoError(1, "3DS failed")))

                viewModel.onIntent(PaymentResultReceived(JudoPaymentResult.UserCancelled(error)))

                viewModel.effects.test { assertThat(awaitItem()).isInstanceOf(OpenResult::class.java) }
            }
    }

    @Nested
    @DisplayName("Fetching transaction details")
    inner class FetchingTransactionDetails {
        @Test
        fun `fetches the receipt and shows it, closing the dialog`() =
            runTest {
                transactionRepository.result = JudoPaymentResult.Success(JudoResult(receiptId = "123"))
                val viewModel = createViewModel()
                viewModel.onIntent(FeatureSelected(DemoFeature.GET_TRANSACTION_DETAILS))

                viewModel.onIntent(DemoFeatureListUiIntent.TransactionDetailsRequested("123"))

                assertThat(transactionRepository.requestedReceiptIds).containsExactly("123")
                assertThat(viewModel.uiState.value.transactionDialog).isEqualTo(TransactionDialogState.HIDDEN)
                viewModel.effects.test { assertThat(awaitItem()).isInstanceOf(OpenResult::class.java) }
            }

        @Test
        fun `shows the error when the request fails`() =
            runTest {
                transactionRepository.error = IOException("No network")
                val viewModel = createViewModel()

                viewModel.onIntent(DemoFeatureListUiIntent.TransactionDetailsRequested("123"))

                assertThat(viewModel.uiState.value)
                    .isEqualTo(DemoFeatureListUiState(transactionDialog = TransactionDialogState.HIDDEN, errorMessage = "No network"))
            }
    }

    @Test
    fun `imports pasted settings and reports the outcome`() =
        runTest {
            settingsRepository.importResult = ImportSettingsResult.InvalidJson("Unexpected end")
            val viewModel = createViewModel()
            viewModel.onIntent(DemoFeatureListUiIntent.ImportSettingsClicked)

            viewModel.onIntent(DemoFeatureListUiIntent.ImportSettings("{"))

            assertThat(settingsRepository.importedJson).containsExactly("{")
            assertThat(viewModel.uiState.value.isImportDialogVisible).isFalse()
            viewModel.effects.test {
                assertThat(awaitItem())
                    .isEqualTo(DemoFeatureListUiEffect.ShowImportSettingsResult(ImportSettingsResult.InvalidJson("Unexpected end")))
            }
        }

    @Nested
    @DisplayName("reduce")
    inner class Reduce {
        @Test
        fun `shows the loading dialog while transaction details are requested`() {
            val state = DemoFeatureListUiState(transactionDialog = TransactionDialogState.INPUT)

            val reduced = reduce(state, DemoFeatureListUiIntent.TransactionDetailsRequested("123"))

            assertThat(reduced.transactionDialog).isEqualTo(TransactionDialogState.LOADING)
        }

        @Test
        fun `clears the error when it is dismissed`() {
            val reduced = reduce(DemoFeatureListUiState(errorMessage = "Oops"), DemoFeatureListUiIntent.ErrorDismissed)

            assertThat(reduced.errorMessage).isNull()
        }

        @Test
        fun `leaves the state alone when a feature is selected`() {
            val state = DemoFeatureListUiState()

            assertThat(reduce(state, FeatureSelected(DemoFeature.PAYMENT))).isSameInstanceAs(state)
        }
    }
}
