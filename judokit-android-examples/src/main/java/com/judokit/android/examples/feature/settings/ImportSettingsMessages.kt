package com.judokit.android.examples.feature.settings

import android.content.Context
import android.widget.Toast
import com.judokit.android.examples.R
import com.judokit.android.examples.data.settings.ImportSettingsResult

/** Tells the user how importing settings went. */
fun Context.showImportSettingsResult(result: ImportSettingsResult) {
    val (message, duration) =
        when (result) {
            ImportSettingsResult.Success -> getString(R.string.import_settings_success) to Toast.LENGTH_SHORT
            is ImportSettingsResult.InvalidJson ->
                getString(R.string.import_settings_invalid_json, result.detail) to Toast.LENGTH_LONG
            is ImportSettingsResult.Failed -> getString(R.string.import_settings_error, result.detail) to Toast.LENGTH_LONG
            is ImportSettingsResult.ReadFailed -> getString(R.string.import_read_file_error, result.detail) to Toast.LENGTH_LONG
        }
    Toast.makeText(this, message, duration).show()
}
