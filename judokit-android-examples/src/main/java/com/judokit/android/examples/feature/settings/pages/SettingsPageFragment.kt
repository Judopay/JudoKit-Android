package com.judokit.android.examples.feature.settings.pages

import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.judokit.android.examples.feature.settings.SettingsPage

/**
 * A settings page. It is a destination of its own: a preference that opens another page calls
 * [onOpenPage] instead of the fragment replacing itself, so the app's back stack holds every page.
 */
abstract class SettingsPageFragment : PreferenceFragmentCompat() {
    var onOpenPage: ((SettingsPage) -> Unit)? = null

    /** Leaves the settings. */
    var onClose: (() -> Unit)? = null

    override fun onPreferenceTreeClick(preference: Preference): Boolean {
        val page = SettingsPage.forFragment(preference.fragment)
        val openPage = onOpenPage
        if (page != null && openPage != null) {
            openPage(page)
            return true
        }
        return super.onPreferenceTreeClick(preference)
    }
}
