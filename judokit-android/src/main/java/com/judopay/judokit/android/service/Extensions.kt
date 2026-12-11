@file:Suppress("MatchingDeclarationName")

package com.judopay.judokit.android.service

import com.judopay.judo3ds2.model.CompletionEvent
import com.judopay.judo3ds2.model.ProtocolErrorEvent
import com.judopay.judo3ds2.model.RuntimeErrorEvent
import com.judopay.judo3ds2.transaction.challenge.ErrorMessage
import com.judopay.judo3ds2.ui.challenge.ChallengeActivityResult

internal object ThreeDSSDKChallengeStatus {
    const val CANCELLED = "Cancelled"
    const val TIMEOUT = "Timeout"
    const val COMPLETED = "Completed"
    const val PROTOCOL_ERROR = "ProtocolError"
    const val RUNTIME_ERROR = "RuntimeError"
}

private fun buildEventString(
    eventType: String,
    vararg pairs: Pair<String, Any?>,
): String =
    buildString {
        append(eventType)
        pairs.forEach { (key, value) ->
            append("|$key=$value")
        }
    }

private fun formatCompleted(
    sdkTransactionId: String?,
    transactionStatus: String?,
): String =
    buildEventString(
        ThreeDSSDKChallengeStatus.COMPLETED,
        "SDKTransactionID" to sdkTransactionId,
        "transactionStatus" to transactionStatus,
    )

private fun formatProtocolError(
    sdkTransactionId: String?,
    errorMessage: ErrorMessage,
): String =
    buildEventString(
        ThreeDSSDKChallengeStatus.PROTOCOL_ERROR,
        "SDKTransactionID" to sdkTransactionId,
        "errorMessage" to
            buildString {
                append("{")
                with(errorMessage) {
                    append(
                        buildEventString(
                            "",
                            "errorCode" to errorCode,
                            "errorComponent" to errorComponent,
                            "errorDescription" to errorDescription,
                            "errorDetails" to errorDetails,
                            "errorMessageType" to errorMessageType,
                            "messageVersionNumber" to messageVersionNumber,
                        ).trimStart('|'),
                    )
                }
                append("}")
            },
    )

private fun formatRuntimeError(
    errorCode: String?,
    errorMessage: String?,
): String =
    buildEventString(
        ThreeDSSDKChallengeStatus.RUNTIME_ERROR,
        "errorCode" to errorCode,
        "errorMessage" to errorMessage,
    )

internal fun CompletionEvent.toFormattedEventString(): String = formatCompleted(sdkTransactionID, transactionStatus)

internal fun ProtocolErrorEvent.toFormattedEventString(): String = formatProtocolError(sdkTransactionID, errorMessage)

internal fun RuntimeErrorEvent.toFormattedEventString(): String = formatRuntimeError(errorCode, errorMessage)

/** The `threeDSSDKChallengeStatus` string for a challenge that could not run at all. */
internal fun runtimeErrorChallengeStatus(
    errorMessage: String,
    errorCode: String? = null,
): String = formatRuntimeError(errorCode, errorMessage)

/**
 * Formats a [ChallengeActivityResult] into the same `threeDSSDKChallengeStatus` string the
 * legacy `ChallengeStatusReceiver` callbacks produce, so `complete3ds2` receives identical values
 * regardless of which 3DS2 SDK API ran the challenge.
 */
internal fun ChallengeActivityResult.toFormattedEventString(): String =
    when (this) {
        is ChallengeActivityResult.Completed -> formatCompleted(sdkTransactionId, transactionStatus)
        is ChallengeActivityResult.Cancelled -> ThreeDSSDKChallengeStatus.CANCELLED
        is ChallengeActivityResult.TimedOut -> ThreeDSSDKChallengeStatus.TIMEOUT
        is ChallengeActivityResult.ProtocolError -> formatProtocolError(sdkTransactionId, errorMessage)
        is ChallengeActivityResult.RuntimeError -> formatRuntimeError(errorCode, errorMessage)
    }
