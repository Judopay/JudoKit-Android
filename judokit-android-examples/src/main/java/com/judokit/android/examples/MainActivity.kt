package com.judokit.android.examples

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.judokit.android.examples.feature.settings.showImportSettingsResult
import com.judokit.android.examples.navigation.ExampleNavDisplay
import com.judokit.android.examples.ui.common.CollectEffects
import com.judokit.android.examples.ui.common.NotificationPermissionRequest
import com.judokit.android.examples.ui.theme.JudoKitAndroidTheme

/**
 * Intent extra holding a settings JSON, base64 encoded, to import at launch. Lets UI tests set up the
 * app in one step, e.g. `adb shell am start -n <app>/.MainActivity --es import_settings_base64 <base64 JSON>`
 * (the old `.feature.DemoFeatureListActivity` name still works, as an alias).
 *
 * The Activity is `singleTop`: if it is already running the extra arrives through `onNewIntent`,
 * otherwise a new instance imports it in `onCreate`. The screen on top, such as an in-progress
 * payment, is left in place.
 */
const val IMPORT_SETTINGS_EXTRA = "import_settings_base64"

/**
 * The app's only Activity besides the no-UI payment one: every screen is a Navigation 3 destination
 * of [ExampleNavDisplay]. It is an [AppCompatActivity] because the settings screens are
 * `PreferenceFragmentCompat`s, which need a `FragmentActivity` with an AppCompat theme.
 */
class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels { MainViewModel.factory(appContainer.settingsRepository) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // A recreated Activity gets its original intent back, so only import on a fresh start.
        if (savedInstanceState == null) importSettings(intent)

        setContent {
            JudoKitAndroidTheme {
                CollectEffects(viewModel.effects) { effect ->
                    when (effect) {
                        is MainUiEffect.ShowImportSettingsResult -> showImportSettingsResult(effect.result)
                    }
                }
                NotificationPermissionRequest()
                ExampleNavDisplay(container = appContainer)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        importSettings(intent)
    }

    private fun importSettings(intent: Intent) {
        val encoded = intent.getStringExtra(IMPORT_SETTINGS_EXTRA) ?: return
        intent.removeExtra(IMPORT_SETTINGS_EXTRA)
        viewModel.onIntent(MainUiIntent.LaunchedWithSettings(encoded))
    }
}
