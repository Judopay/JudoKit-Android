package com.judokit.android.examples.di

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.chuckerteam.chucker.api.ChuckerCollector
import com.chuckerteam.chucker.api.ChuckerInterceptor
import com.judokit.android.examples.data.judo.JudoConfigurationRepository
import com.judokit.android.examples.data.judo.SharedPreferencesJudoConfigurationRepository
import com.judokit.android.examples.data.paymentsession.PaymentSessionRepository
import com.judokit.android.examples.data.paymentsession.RemotePaymentSessionRepository
import com.judokit.android.examples.data.settings.SettingsRepository
import com.judokit.android.examples.data.settings.SharedPreferencesSettingsRepository
import com.judokit.android.examples.data.transaction.JudoApiTransactionRepository
import com.judokit.android.examples.data.transaction.TransactionRepository
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient

private const val CHUCKER_MAX_CONTENT_LENGTH = 250_000L

/** The app's dependencies, created once per process by [com.judokit.android.examples.ExampleApplication]. */
interface AppContainer {
    val settingsRepository: SettingsRepository
    val judoConfigurationRepository: JudoConfigurationRepository
    val transactionRepository: TransactionRepository
    val paymentSessionRepository: PaymentSessionRepository

    /** Records HTTP traffic in Chucker; shared by the SDK's and the app's own HTTP clients. */
    val chuckerInterceptor: ChuckerInterceptor
}

class DefaultAppContainer(
    context: Context,
) : AppContainer {
    private val appContext = context.applicationContext

    private val preferences: SharedPreferences by lazy { PreferenceManager.getDefaultSharedPreferences(appContext) }

    override val chuckerInterceptor: ChuckerInterceptor by lazy {
        ChuckerInterceptor
            .Builder(appContext)
            .collector(ChuckerCollector(appContext))
            .maxContentLength(CHUCKER_MAX_CONTENT_LENGTH)
            .redactHeaders(emptySet())
            .alwaysReadResponseBody(false)
            .build()
    }

    override val settingsRepository: SettingsRepository by lazy {
        SharedPreferencesSettingsRepository(preferences, appContext.contentResolver, Dispatchers.IO)
    }

    override val judoConfigurationRepository: JudoConfigurationRepository by lazy {
        SharedPreferencesJudoConfigurationRepository(preferences)
    }

    override val transactionRepository: TransactionRepository by lazy { JudoApiTransactionRepository(appContext) }

    override val paymentSessionRepository: PaymentSessionRepository by lazy {
        RemotePaymentSessionRepository(
            preferences,
            OkHttpClient.Builder().addInterceptor(chuckerInterceptor).build(),
        )
    }
}
