package com.judokit.android.examples.feature.result

import com.google.common.truth.Truth.assertThat
import com.judopay.judokit.android.model.JudoError
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.JudoResult
import com.judopay.judokit.android.model.USER_CANCELLED
import org.junit.jupiter.api.Test

class PaymentOutcomeTest {
    @Test
    fun `shows a successful payment's result`() {
        val outcome = JudoPaymentResult.Success(JudoResult(receiptId = "123")).toPaymentOutcome()

        assertThat((outcome as PaymentOutcome.ShowResult).result.title).isEqualTo("JudoResult")
    }

    @Test
    fun `reports a plain cancellation, whether it came as a cancellation or an error`() {
        assertThat(JudoPaymentResult.UserCancelled().toPaymentOutcome()).isEqualTo(PaymentOutcome.UserCancelled)
        assertThat(JudoPaymentResult.Error(JudoError.userCancelled()).toPaymentOutcome()).isEqualTo(PaymentOutcome.UserCancelled)
    }

    @Test
    fun `shows errors, and cancellations with details, on the result screen`() {
        val declined = JudoPaymentResult.Error(JudoError(1, "Declined")).toPaymentOutcome()
        val cancelledWithDetails =
            JudoPaymentResult
                .UserCancelled(
                    JudoError(USER_CANCELLED, "Cancelled", mutableListOf(JudoError(2, "3DS failed"))),
                ).toPaymentOutcome()

        assertThat((declined as PaymentOutcome.ShowResult).result.title).isEqualTo("JudoError")
        assertThat(cancelledWithDetails).isInstanceOf(PaymentOutcome.ShowResult::class.java)
    }
}
