package com.judokit.android.examples.test.card

import androidx.test.platform.app.InstrumentationRegistry

/**
 * Configuration for the instrumented tests, read from instrumentation arguments at run time.
 *
 * The values are deliberately not compiled into `BuildConfig`: the app and test APKs are uploaded
 * as CI artifacts, so anything compiled into them can be read by anyone who downloads them.
 *
 * - Firebase Test Lab: the `test_sample_apps_firebase` lane passes them with `--environment-variables`.
 * - Locally: `./gradlew :judokit-android-examples:connectedDebugAndroidTest
 *   -Pandroid.testInstrumentationRunnerArguments.judo_id=... (and api_token, api_secret,
 *   recommendation_url, recommendation_rsa_exponent, recommendation_rsa_modulus)`.
 *
 * The RSA key has the format `exponent|modulus`. Its parts are passed separately because Test Lab
 * appears to reject values that contain `|`.
 */
object TestConfig {
    private val arguments get() = InstrumentationRegistry.getArguments()

    val judoId: String get() = required("judo_id")
    val apiToken: String get() = required("api_token")
    val apiSecret: String get() = required("api_secret")
    val recommendationUrl: String get() = required("recommendation_url")
    val recommendationRsaKey: String
        get() = "${required("recommendation_rsa_exponent")}|${required("recommendation_rsa_modulus")}"

    private fun required(name: String): String =
        checkNotNull(arguments.getString(name)?.takeIf { it.isNotBlank() }) {
            "Missing instrumentation argument '$name'. See TestConfig for how to pass it."
        }
}
