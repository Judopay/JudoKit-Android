package com.judokit.android.examples.feature.settings

import androidx.annotation.StringRes
import com.judokit.android.examples.R
import com.judokit.android.examples.feature.settings.pages.GooglePaySettingsFragment
import com.judokit.android.examples.feature.settings.pages.RootFragment
import com.judokit.android.examples.feature.settings.pages.SettingsPageFragment
import com.judokit.android.examples.feature.settings.pages.ThreeDSSDKUICustomisationFragment
import kotlinx.serialization.Serializable

/** A settings screen, shown by the [PreferenceFragmentCompat][androidx.preference.PreferenceFragmentCompat] that defines it. */
@Serializable
enum class SettingsPage(
    @StringRes val title: Int,
    val fragmentClass: Class<out SettingsPageFragment>,
) {
    ROOT(R.string.title_settings, RootFragment::class.java),
    THREE_DS_UI_CUSTOMISATION(R.string.three_ds_ui_customisation_title, ThreeDSSDKUICustomisationFragment::class.java),
    GOOGLE_PAY(R.string.google_pay_configuration_title, GooglePaySettingsFragment::class.java),
    ;

    companion object {
        /** The page a preference's `app:fragment` attribute opens, if it names one of the pages. */
        fun forFragment(className: String?): SettingsPage? = entries.firstOrNull { it.fragmentClass.name == className }
    }
}
