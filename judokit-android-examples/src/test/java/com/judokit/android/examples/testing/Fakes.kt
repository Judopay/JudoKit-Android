package com.judokit.android.examples.testing

import android.net.Uri
import com.judokit.android.examples.data.judo.JudoConfigurationRepository
import com.judokit.android.examples.data.settings.ImportSettingsResult
import com.judokit.android.examples.data.settings.SettingsRepository
import com.judokit.android.examples.data.transaction.TransactionRepository
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.model.JudoPaymentResult
import com.judopay.judokit.android.model.PaymentWidgetType

class FakeJudoConfigurationRepository : JudoConfigurationRepository {
    /** Thrown by [createJudo] instead of returning a configuration, when set. */
    var error: RuntimeException? = null
    val requestedWidgetTypes = mutableListOf<PaymentWidgetType>()

    override fun createJudo(widgetType: PaymentWidgetType): Judo {
        requestedWidgetTypes += widgetType
        error?.let { throw it }
        return testJudo(widgetType)
    }
}

class FakeTransactionRepository : TransactionRepository {
    var result: JudoPaymentResult = JudoPaymentResult.UserCancelled()
    var error: Exception? = null
    val requestedReceiptIds = mutableListOf<String>()

    override suspend fun fetchTransaction(
        judo: Judo,
        receiptId: String,
    ): JudoPaymentResult {
        requestedReceiptIds += receiptId
        error?.let { throw it }
        return result
    }
}

class FakeSettingsRepository : SettingsRepository {
    var importResult: ImportSettingsResult = ImportSettingsResult.Success
    var exportedJson = """{"api":{}}"""
    val importedJson = mutableListOf<String>()
    val importedEncoded = mutableListOf<String>()

    override fun exportSettings(): String = exportedJson

    override fun importSettings(json: String): ImportSettingsResult {
        importedJson += json
        return importResult
    }

    override suspend fun importSettings(uri: Uri): ImportSettingsResult = importResult

    override fun importEncodedSettings(base64: String): ImportSettingsResult {
        importedEncoded += base64
        return importResult
    }
}
