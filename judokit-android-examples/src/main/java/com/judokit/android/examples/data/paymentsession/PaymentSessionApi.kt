package com.judokit.android.examples.data.paymentsession

import retrofit2.http.Body
import retrofit2.http.POST

data class CreatePaymentSessionRequest(
    val judoId: String,
    val amount: String,
    val currency: String,
    val yourConsumerReference: String,
    val yourPaymentReference: String,
    val disableNetworkTokenisation: Boolean = false,
)

data class CreatePaymentSessionResponse(
    val payByLinkUrl: String?,
    val postUrl: String?,
    val reference: String?,
)

/** The Judo web payments API, which creates the payment sessions the example app pays with. */
interface PaymentSessionApi {
    @POST("/webpayments/payments")
    suspend fun createPaymentSession(
        @Body request: CreatePaymentSessionRequest,
    ): CreatePaymentSessionResponse
}
