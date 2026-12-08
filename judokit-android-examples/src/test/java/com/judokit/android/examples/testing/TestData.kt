package com.judokit.android.examples.testing

import android.os.Parcel
import com.judopay.judokit.android.Judo
import com.judopay.judokit.android.api.model.Authorization
import com.judopay.judokit.android.model.Amount
import com.judopay.judokit.android.model.Currency
import com.judopay.judokit.android.model.PaymentWidgetType
import com.judopay.judokit.android.model.Reference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import okhttp3.Headers

fun testJudo(widgetType: PaymentWidgetType = PaymentWidgetType.CARD_PAYMENT): Judo =
    Judo
        .Builder(widgetType)
        .setJudoId("111111111")
        .setAuthorization(FakeAuthorization)
        .setAmount(
            Amount
                .Builder()
                .setAmount("1.50")
                .setCurrency(Currency.GBP)
                .build(),
        ).setReference(
            Reference
                .Builder()
                .setConsumerReference("consumer")
                .setPaymentReference("payment")
                .build(),
        ).build()

/** A ViewModel scope that runs coroutines eagerly on the test's scheduler and ends with the test. */
fun TestScope.viewModelTestScope(): CoroutineScope =
    CoroutineScope(
        backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler),
    )

// The SDK's BasicAuthorization encodes its credentials with android.util.Base64, which the JVM stubs
// don't implement.
private object FakeAuthorization : Authorization {
    override val headers: Headers = Headers.headersOf("Authorization", "Basic dG9rZW46c2VjcmV0")

    override fun describeContents() = 0

    override fun writeToParcel(
        dest: Parcel,
        flags: Int,
    ) = Unit
}
