package com.judokit.android.examples.feature.settings.pages

import android.os.Bundle
import com.judokit.android.examples.R

class ThreeDSSDKUICustomisationFragment : SettingsPageFragment() {
    override fun onCreatePreferences(
        savedInstanceState: Bundle?,
        rootKey: String?,
    ) {
        setPreferencesFromResource(R.xml.three_ds_sdk_ui_customisation_preferences, rootKey)
    }
}
