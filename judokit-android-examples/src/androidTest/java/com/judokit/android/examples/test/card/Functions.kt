package com.judokit.android.examples.test.card

import androidx.annotation.IdRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.IdlingResource
import androidx.test.espresso.action.ViewActions
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import com.chuckerteam.chucker.api.Chucker
import com.judokit.android.examples.MainActivity
import com.judokit.android.examples.feature.featurelist.FEATURE_LIST_TAG
import com.judokit.android.examples.feature.featurelist.SETTINGS_ACTION_TAG
import com.judokit.android.examples.feature.result.RESULT_LIST_TAG
import com.judokit.android.examples.feature.result.resultItemTag
import org.hamcrest.CoreMatchers.allOf
import org.hamcrest.CoreMatchers.containsString
import org.hamcrest.Matchers
import com.chuckerteam.chucker.R as ChuckerR
import com.judopay.judokit.android.R as SDK

const val COMPOSE_WAIT_MILLIS = 10_000L

private val context = InstrumentationRegistry.getInstrumentation().targetContext
private val sharedPrefs = PreferenceManager.getDefaultSharedPreferences(context)

/*
* Wait for an activity to be resumed before running a function
*/
fun awaitActivityThenRun(
    activityClassName: String,
    func: () -> Unit,
) {
    val idlingResource =
        ActivityResumeIdlingResource(
            customName = "[activity-check-idling-resource]-$activityClassName",
            activityClassName = activityClassName,
        )

    awaitIdlingResourceThenRun(idlingResource, func)
}

/*
 * Wait for an idling resource to be idle before running a function
 */
fun <IR : IdlingResource> awaitIdlingResourceThenRun(
    idlingResource: IR,
    func: () -> Unit,
) = IdlingRegistry.getInstance().apply {
    register(idlingResource)
    func()
    unregister(idlingResource)
}

/*
 * Complete the 3DS2 process
 */
fun clickCompleteOn3DS2Screen() {
    assertOnView(withText("COMPLETE"))
    Thread.sleep(30000)
    onView(withText("COMPLETE"))
        .perform(ViewActions.longClick())
}

/*
 * Scroll the demo feature list to the feature labelled [label] and open it
 */
fun ComposeTestRule.clickFeature(label: String) {
    waitUntil(COMPOSE_WAIT_MILLIS) { onAllNodesWithTag(FEATURE_LIST_TAG).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithTag(FEATURE_LIST_TAG).performScrollToNode(hasText(label))
    onNodeWithText(label).performClick()
}

/*
 * Wait for, then assert, a node with [text] in any Compose screen, e.g. a snackbar
 */
fun ComposeTestRule.assertTextDisplayed(text: String) {
    waitUntil(COMPOSE_WAIT_MILLIS) { onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithText(text).assertIsDisplayed()
}

/*
 * Assert that the result screen lists an item whose texts include [text]
 */
fun ComposeTestRule.assertResultContains(text: String) {
    waitUntil(COMPOSE_WAIT_MILLIS) { onAllNodesWithTag(RESULT_LIST_TAG).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithTag(RESULT_LIST_TAG).performScrollToNode(hasText(text))
    onNodeWithText(text).assertIsDisplayed()
}

/*
 * Assert receipt object values
 */
fun ComposeTestRule.assertReceiptObject(
    message: String,
    receiptId: String,
    result: String,
    type: String,
) {
    awaitActivityThenRun(MainActivity::class.java.name) {
        waitUntil(COMPOSE_WAIT_MILLIS) { onAllNodesWithTag(RESULT_LIST_TAG).fetchSemanticsNodes().isNotEmpty() }

        assertResultItem(9, hasTextStartingWith(message))
        assertResultItem(14, hasTextOtherThan(receiptId))
        assertResultItem(15, hasText(result))
        assertResultItem(16, hasText(type))
    }
}

private fun ComposeTestRule.assertResultItem(
    index: Int,
    matcher: SemanticsMatcher,
) {
    onNodeWithTag(RESULT_LIST_TAG).performScrollToIndex(index)
    onNodeWithTag(resultItemTag(index)).assert(matcher)
}

private fun hasTextStartingWith(prefix: String) =
    SemanticsMatcher("has a text starting with '$prefix'") { node ->
        node.config
            .getOrNull(SemanticsProperties.Text)
            .orEmpty()
            .any { it.text.startsWith(prefix) }
    }

private fun hasTextOtherThan(text: String) =
    SemanticsMatcher("has a text other than '$text'") { node ->
        node.config
            .getOrNull(SemanticsProperties.Text)
            .orEmpty()
            .any { it.text != text }
    }

/*
 * Fill card payment sheet
 */
fun enterPaymentSheetDetails(
    cardNumber: String,
    cardHolder: String,
    cardExpiry: String,
    cardSecurityCode: String,
) {
    fillTextField(SDK.id.numberTextInputEditText, cardNumber)

    fillTextField(SDK.id.nameTextInputEditText, cardHolder)

    fillTextField(SDK.id.expirationDateTextInputEditText, cardExpiry)

    fillTextField(SDK.id.securityNumberTextInputEditText, cardSecurityCode)
}

fun fillTextField(
    @IdRes textFieldId: Int,
    text: String,
) {
    doOnView(withId(textFieldId), clearText(), typeText(text))
}

fun ComposeTestRule.updateRecommendationUrlWith(suffix: String) {
    val recommendationURL = TestConfig.recommendationUrl
    sharedPrefs
        .edit()
        .apply {
            putString("recommendation_url", recommendationURL + suffix)
        }.commit()

    onNodeWithTag(SETTINGS_ACTION_TAG).performClick()

    onView(withText("Generate payment session"))
        .perform(click())

    Thread.sleep(20000)
}

fun fillBillingDetails(
    email: String,
    country: String,
    phone: String,
    addressLineOne: String,
    city: String,
    postcode: String,
    state: String? = null,
) {
    fillTextField(SDK.id.emailTextInputEditText, email)

    selectFromMultipleAndEnterText(SDK.id.countryTextInputEditText, country)

    onView(withText(country)).perform(click())

    Thread.sleep(500)

    if ((country == "India" || country == "China") && state != null) {
        fillTextField(SDK.id.administrativeDivisionTextInputEditText, state)
        onView(withText(state)).perform(click())
    }

    fillTextField(SDK.id.mobileNumberTextInputEditText, phone)

    fillTextField(SDK.id.addressLine1TextInputEditText, addressLineOne)

    fillTextField(SDK.id.cityTextInputEditText, city)

    fillTextField(SDK.id.postalCodeTextInputEditText, postcode)
}

fun selectFromMultipleAndEnterText(
    @IdRes textFieldId: Int,
    text: String,
) {
    onView(
        Matchers.allOf(
            withId(textFieldId),
            ViewMatchers.withEffectiveVisibility(ViewMatchers.Visibility.VISIBLE),
        ),
    ).perform(clearText(), typeText(text))
}

fun toggleBillingInfoSetting(state: Boolean) {
    sharedPrefs
        .edit()
        .apply {
            putBoolean("should_ask_for_billing_information", state)
        }.commit()
}

fun assertUsingChucker(
    cri: String? = null,
    sca: String? = null,
    checkCRI: Boolean,
    checkSCA: Boolean,
    challenge: Boolean? = true,
) {
    openChucker()

    // Open transaction
    onView(withId(ChuckerR.id.transactionsRecyclerView))
        .check(matches(isDisplayed()))

    if (challenge == true) {
        onView(withId(ChuckerR.id.transactionsRecyclerView))
            .perform(
                RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                    1,
                    click(),
                ),
            )
    } else {
        onView(withId(ChuckerR.id.transactionsRecyclerView))
            .perform(
                RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                    0,
                    click(),
                ),
            )
    }

    // Open request
    onView(withId(ChuckerR.id.tabLayout))
        .check(matches(isDisplayed()))

    onView(
        allOf(
            withText("Request"),
        ),
    ).perform(click())

    // Assertion
    if (checkCRI && cri != null) {
        waitForView(withText(containsString("\"challengeRequestIndicator\": \"$cri\"")))
            .check(matches(isDisplayed()))
    }

    if (checkSCA && sca != null) {
        waitForView(withText(containsString("\"scaExemption\": \"$sca\"")))
            .check(matches(isDisplayed()))
    }
}

fun openChucker() {
    val context = InstrumentationRegistry.getInstrumentation().targetContext

    val intent = Chucker.getLaunchIntent(context)
    context.startActivity(intent)

    onView(withText("Chucker")).check(matches(isDisplayed()))

    Thread.sleep(5000)
}

fun assertPADTransaction() {
    openChucker()
    onView(withId(ChuckerR.id.transactionsRecyclerView))
        .check(matches(isDisplayed()))
    onView(withId(ChuckerR.id.transactionsRecyclerView))
        .perform(
            RecyclerViewActions.actionOnItemAtPosition<RecyclerView.ViewHolder>(
                1,
                click(),
            ),
        )
    onView(withId(ChuckerR.id.tabLayout))
        .check(matches(isDisplayed()))

    onView(
        allOf(
            withText("Request"),
        ),
    ).perform(click())
    onView(withText(containsString("\"primaryAccountDetails\": ")))
        .check(matches(isDisplayed()))
}
