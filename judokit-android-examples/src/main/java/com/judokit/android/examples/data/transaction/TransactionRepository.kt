package com.judokit.android.examples.data.transaction

import android.content.Context
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.api.error.toJudoError
import com.judopay.judokit.android.api.factory.JudoApiServiceFactory
import com.judopay.judokit.android.api.model.response.JudoApiCallResult
import com.judopay.judokit.android.api.model.response.toJudoResult
import com.judopay.judokit.android.model.JudoPaymentResult
import retrofit2.await

/** Looks up transactions that were already made. */
fun interface TransactionRepository {
    /**
     * Fetches the transaction with [receiptId], authenticating with [judo].
     *
     * @return [JudoPaymentResult.Success] with the transaction, or [JudoPaymentResult.Error] with
     *         the API's error.
     * @throws IllegalStateException if the API returned neither.
     */
    suspend fun fetchTransaction(
        judo: Judo,
        receiptId: String,
    ): JudoPaymentResult
}

/** Fetches transactions with the SDK's API service. */
class JudoApiTransactionRepository(
    private val context: Context,
) : TransactionRepository {
    override suspend fun fetchTransaction(
        judo: Judo,
        receiptId: String,
    ): JudoPaymentResult {
        // Retrofit's await() runs the call on OkHttp's own threads.
        val service = JudoApiServiceFactory.createApiService(context, judo)
        return when (val result = service.fetchTransactionWithReceiptId(receiptId).await()) {
            is JudoApiCallResult.Success ->
                JudoPaymentResult.Success(checkNotNull(result.data?.toJudoResult()) { "Unexpected null result object" })
            is JudoApiCallResult.Failure ->
                JudoPaymentResult.Error(checkNotNull(result.error?.toJudoError()) { "Unexpected null error object" })
        }
    }
}
