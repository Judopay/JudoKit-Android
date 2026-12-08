package com.judokit.android.examples.data.paymentsession

import android.content.SharedPreferences
import android.util.Base64
import androidx.core.content.edit
import com.judopay.judokit.android.model.ApiEnvironment
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.nio.charset.StandardCharsets
import java.util.UUID

/** Creates payment sessions for the "payment session" authorization mode. */
fun interface PaymentSessionRepository {
    /**
     * Creates a payment session for the amount and credentials in the settings, then stores the
     * session and its payment reference in the settings.
     *
     * @return the new session's reference.
     * @throws java.io.IOException if the request fails.
     * @throws retrofit2.HttpException if the API rejects the request.
     * @throws IllegalStateException if the API returned no session.
     */
    suspend fun createPaymentSession(): String
}

class RemotePaymentSessionRepository(
    private val prefs: SharedPreferences,
    private val httpClient: OkHttpClient,
) : PaymentSessionRepository {
    override suspend fun createPaymentSession(): String {
        val paymentReference = UUID.randomUUID().toString()
        prefs.edit { putString("payment_reference", paymentReference) }

        val response =
            createApi().createPaymentSession(
                CreatePaymentSessionRequest(
                    judoId = prefs.getString("judo_id", "") ?: "",
                    amount = prefs.getString("amount", "") ?: "",
                    currency = prefs.getString("currency", "") ?: "",
                    yourPaymentReference = paymentReference,
                    yourConsumerReference = "my-unique-ref",
                    disableNetworkTokenisation = prefs.getBoolean("is_disable_network_tokenisation_on", false),
                ),
            )
        val session = response.reference
        check(!session.isNullOrBlank()) { "Failed to generate payment session." }
        prefs.edit { putString("payment_session", session) }
        return session
    }

    // Built per request: the environment and credentials come from settings that can change.
    private fun createApi(): PaymentSessionApi {
        val baseUrl = if (prefs.getBoolean("is_sandboxed", false)) ApiEnvironment.SANDBOX.host else ApiEnvironment.LIVE.host
        val credentials = "${prefs.getString("token", "")}:${prefs.getString("secret", "")}"
        val encodedCredentials =
            Base64.encodeToString(credentials.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)

        val client =
            httpClient
                .newBuilder()
                .addInterceptor { chain ->
                    chain.proceed(
                        chain
                            .request()
                            .newBuilder()
                            .header("User-Agent", "JudoKit-Android Examples")
                            .header("Accept", "application/json")
                            .header("Content-Type", "application/json")
                            .header("Api-Version", "6.26.0")
                            .header("Cache-Control", "no-cache")
                            .header("Authorization", "Basic $encodedCredentials")
                            .build(),
                    )
                }.build()

        return Retrofit
            .Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PaymentSessionApi::class.java)
    }
}
