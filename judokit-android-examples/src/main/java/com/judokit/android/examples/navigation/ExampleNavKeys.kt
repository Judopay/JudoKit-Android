package com.judokit.android.examples.navigation

import androidx.navigation3.runtime.NavKey
import com.judokit.android.examples.feature.result.Result
import com.judokit.android.examples.feature.settings.SettingsPage
import kotlinx.serialization.Serializable

// The app's destinations. They are saved with the back stack, so they hold only what a screen needs
// to rebuild itself: each screen's ViewModel reads everything else from the data layer.

@Serializable
data object FeatureListKey : NavKey

@Serializable
data object TokenPaymentsKey : NavKey

@Serializable
data class ResultKey(
    val result: Result,
) : NavKey

@Serializable
data class SettingsKey(
    val page: SettingsPage = SettingsPage.ROOT,
) : NavKey
