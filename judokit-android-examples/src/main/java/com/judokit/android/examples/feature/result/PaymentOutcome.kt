package com.judokit.android.examples.feature.result

import com.judopay.judokit.android.model.JudoError
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.USER_CANCELLED

/** What the app shows for a [JudoPaymentResult]. */
sealed interface PaymentOutcome {
    /** Show the transaction, or the error that the API returned, on the result screen. */
    data class ShowResult(
        val result: Result,
    ) : PaymentOutcome

    /** The user closed the payment screen without paying. */
    data object UserCancelled : PaymentOutcome
}

fun JudoPaymentResult.toPaymentOutcome(): PaymentOutcome =
    when (this) {
        is JudoPaymentResult.Success -> PaymentOutcome.ShowResult(result.toResult())
        is JudoPaymentResult.Error -> error.toPaymentOutcome()
        is JudoPaymentResult.UserCancelled -> error.toPaymentOutcome()
    }

// An error with details is a cancellation the SDK reports with extra information worth showing.
private fun JudoError.toPaymentOutcome(): PaymentOutcome =
    if (code == USER_CANCELLED && details.isEmpty()) PaymentOutcome.UserCancelled else PaymentOutcome.ShowResult(toResult())

const val USER_CANCELLED_MESSAGE = "User cancelled the payment."
