package com.judokit.android.examples.navigation

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.result.ResultEffect
import androidx.navigation3.runtime.result.ResultEventBus
import androidx.navigation3.runtime.result.rememberResultEventBus
import androidx.navigation3.ui.NavDisplay
import com.judokit.android.examples.di.AppContainer
import com.judokit.android.examples.feature.featurelist.DemoFeatureListRoute
import com.judokit.android.examples.feature.featurelist.DemoFeatureListUiIntent
import com.judokit.android.examples.feature.featurelist.DemoFeatureListViewModel
import com.judokit.android.examples.feature.result.ResultRoute
import com.judokit.android.examples.feature.settings.SettingsRoute
import com.judokit.android.examples.feature.settings.SettingsViewModel
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsRoute
import com.judokit.android.examples.feature.tokenpayments.TokenPaymentsViewModel
import com.judopay.judokit.android.model.JudoPaymentResult
import kotlinx.coroutines.launch

/**
 * The app's screens, on a back stack that survives configuration changes and process death. Each
 * destination gets its own ViewModel, created from [container] and cleared when it is popped.
 */
@Composable
fun ExampleNavDisplay(
    container: AppContainer,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(FeatureListKey)

    // Shared by every screen, so a message outlives the screen that showed it.
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val messages =
        Messages(snackbarHostState) { message ->
            coroutineScope.launch { snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Long) }
        }

    // Carries a token payment's result back to the feature list, which shows it.
    val resultEventBus = rememberResultEventBus()

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        entryProvider =
            entryProvider {
                paymentEntries(backStack, container, messages, resultEventBus)
                resultEntry(backStack, messages)
                settingsEntry(backStack, container)
            },
    )
}

/** Where screens show short messages: a snackbar that every screen's scaffold displays. */
private class Messages(
    val snackbarHostState: SnackbarHostState,
    val show: (String) -> Unit,
)

private fun EntryProviderScope<NavKey>.paymentEntries(
    backStack: NavBackStack<NavKey>,
    container: AppContainer,
    messages: Messages,
    resultEventBus: ResultEventBus,
) {
    entry<FeatureListKey> {
        val viewModel =
            viewModel {
                DemoFeatureListViewModel(
                    container.judoConfigurationRepository,
                    container.transactionRepository,
                    container.settingsRepository,
                )
            }
        ResultEffect<JudoPaymentResult>(resultEventBus) {
            viewModel.onIntent(DemoFeatureListUiIntent.PaymentResultReceived(it))
        }
        DemoFeatureListRoute(
            viewModel = viewModel,
            snackbarHostState = messages.snackbarHostState,
            onOpenSettings = { backStack.add(SettingsKey()) },
            onOpenTokenPayments = { backStack.add(TokenPaymentsKey) },
            onOpenResult = { backStack.add(ResultKey(it)) },
            onShowMessage = messages.show,
        )
    }
    entry<TokenPaymentsKey> {
        TokenPaymentsRoute(
            viewModel = viewModel { TokenPaymentsViewModel(container.judoConfigurationRepository) },
            snackbarHostState = messages.snackbarHostState,
            onOpenResult = { backStack.add(ResultKey(it)) },
            onShowMessage = messages.show,
            onFinish = { result ->
                resultEventBus.sendResult<JudoPaymentResult>(result = result)
                backStack.removeLastOrNull()
            },
            onClose = { backStack.removeLastOrNull() },
        )
    }
}

private fun EntryProviderScope<NavKey>.resultEntry(
    backStack: NavBackStack<NavKey>,
    messages: Messages,
) {
    entry<ResultKey> { key ->
        ResultRoute(
            result = key.result,
            snackbarHostState = messages.snackbarHostState,
            onOpenResult = { backStack.add(ResultKey(it)) },
            onShowMessage = messages.show,
            onBack = { backStack.removeLastOrNull() },
        )
    }
}

private fun EntryProviderScope<NavKey>.settingsEntry(
    backStack: NavBackStack<NavKey>,
    container: AppContainer,
) {
    entry<SettingsKey> { key ->
        SettingsRoute(
            page = key.page,
            viewModel = viewModel { SettingsViewModel(container.settingsRepository) },
            onOpenPage = { backStack.add(SettingsKey(it)) },
            onBack = { backStack.removeLastOrNull() },
            onClose = { backStack.removeAll { it is SettingsKey } },
        )
    }
}
