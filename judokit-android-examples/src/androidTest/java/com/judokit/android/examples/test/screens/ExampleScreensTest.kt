package com.judokit.android.examples.test.screens

import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.judokit.android.examples.feature.featurelist.DemoFeature
import com.judokit.android.examples.feature.featurelist.DemoFeatureListScreen
import com.judokit.android.examples.feature.featurelist.FEATURE_LIST_TAG
import com.judokit.android.examples.feature.featurelist.SETTINGS_ACTION_TAG
import com.judokit.android.examples.feature.noui.CardInputState
import com.judokit.android.examples.feature.noui.DemoNoUiPaymentScreen
import com.judokit.android.examples.feature.noui.DemoNoUiPaymentUiState
import com.judokit.android.examples.feature.result.Result
import com.judokit.android.examples.feature.result.ResultItem
import com.judokit.android.examples.feature.result.ResultScreen
import com.judokit.android.examples.feature.result.resultItemTag
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExampleScreensTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun featureListOpensTheClickedFeature() {
        var selected: DemoFeature? = null
        var settingsClicked = false
        composeTestRule.setContent {
            JudoKitAndroidTheme {
                DemoFeatureListScreen(
                    features = DemoFeature.entries,
                    snackbarHostState = SnackbarHostState(),
                    onFeatureClick = { selected = it },
                    onSettingsClick = { settingsClicked = true },
                    onImportSettingsClick = {},
                )
            }
        }

        val lastTitle = context.getString(DemoFeature.GET_TRANSACTION_DETAILS.title)
        composeTestRule.onNodeWithTag(FEATURE_LIST_TAG).performScrollToNode(hasText(lastTitle))
        composeTestRule.onNodeWithText(lastTitle).performClick()
        composeTestRule.onNodeWithTag(SETTINGS_ACTION_TAG).performClick()

        assertThat(selected).isEqualTo(DemoFeature.GET_TRANSACTION_DETAILS)
        assertThat(settingsClicked).isTrue()
    }

    @Test
    fun resultItemsOpenSubResultsOnClickAndCopyValuesOnLongClick() {
        val subResultItem = ResultItem("cardDetails", "", Result("CardDetails", emptyList()))
        val valueItem = ResultItem("receiptId", "123456")
        val clicked = mutableListOf<ResultItem>()
        composeTestRule.setContent {
            JudoKitAndroidTheme {
                ResultScreen(
                    result = Result("JudoResult", listOf(valueItem, subResultItem)),
                    snackbarHostState = SnackbarHostState(),
                    onItemClick = { clicked += it },
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("JudoResult").assertIsDisplayed()
        composeTestRule.onNodeWithText("123456").assertIsDisplayed()

        // A plain click on a value item does nothing; a long click copies it.
        composeTestRule.onNodeWithTag(resultItemTag(0)).performClick()
        composeTestRule.onNodeWithTag(resultItemTag(0)).performTouchInput { longClick() }
        composeTestRule.onNodeWithTag(resultItemTag(1)).performClick()

        assertThat(clicked).containsExactly(valueItem, subResultItem).inOrder()
    }

    @Test
    fun noUiPaymentPassesTheEnteredCardDetails() {
        var submitted: CardInputState? = null
        composeTestRule.setContent {
            JudoKitAndroidTheme {
                DemoNoUiPaymentScreen(
                    state = DemoNoUiPaymentUiState.Idle,
                    initialCardInput = CardInputState(),
                    onPayment = { submitted = it },
                    onPreAuth = {},
                    onCheck = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("CHALLENGE").performTextReplacement("Jane Doe")
        composeTestRule.onNodeWithText("PAY WITH CARD").performScrollTo().performClick()

        assertThat(submitted).isEqualTo(CardInputState(cardholderName = "Jane Doe"))
    }

    @Test
    fun noUiPaymentDisablesTheOtherActionsWhileOneIsInProgress() {
        composeTestRule.setContent {
            JudoKitAndroidTheme {
                DemoNoUiPaymentScreen(
                    state = DemoNoUiPaymentUiState.PayWithCard,
                    initialCardInput = CardInputState(),
                    onPayment = {},
                    onPreAuth = {},
                    onCheck = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("PRE-AUTH WITH CARD").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithText("CHECK CARD").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithText("PAY WITH CARD").assertDoesNotExist()
    }

    @Test
    fun noUiPaymentEnablesAllActionsWhenIdle() {
        composeTestRule.setContent {
            JudoKitAndroidTheme {
                DemoNoUiPaymentScreen(
                    state = DemoNoUiPaymentUiState.Idle,
                    initialCardInput = CardInputState(),
                    onPayment = {},
                    onPreAuth = {},
                    onCheck = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithText("CHECK CARD").performScrollTo().assertIsEnabled()
    }
}
