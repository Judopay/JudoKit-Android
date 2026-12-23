package com.judokit.android.examples.feature.result

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

/**
 * The result destination. It has no ViewModel: it only shows [result], which it is given. Clicking an
 * item opens its sub-result; long clicking a value copies it.
 */
@Composable
@Suppress("LongParameterList")
fun ResultRoute(
    result: Result,
    snackbarHostState: SnackbarHostState,
    onOpenResult: (Result) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    ResultScreen(
        result = result,
        snackbarHostState = snackbarHostState,
        onItemClick = { item ->
            val subResult = item.subResult
            if (subResult != null) {
                onOpenResult(subResult)
            } else {
                context
                    .getSystemService(ClipboardManager::class.java)
                    ?.setPrimaryClip(ClipData.newPlainText("text", item.value))
                onShowMessage("Value of '${item.title}' copied to clipboard.")
            }
        },
        onBack = onBack,
        modifier = modifier,
    )
}
