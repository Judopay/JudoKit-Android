import com.judopay.judokit.Namespaces
import com.judopay.judokit.Versions
import com.judopay.judokit.configureConsumerKeepRulesVerification

plugins {
    id("judokit.android.library")
    id("judokit.android.kotlin")
    id("judokit.android.lint")
    id("judo3ds2.kotlinx.kover")
    id("judokit.maven-publish")
}

// Internal toggle for sample-app builds distributed via Firebase (set by fastlane's
// `build_sample_app` lane) so screenshots/screen recordings work for testers.
// Defaults to false; published artifacts must never be built with it enabled.
val disableSecureFlag = providers.gradleProperty("judoDisableSecureFlag").orNull == "true"

if (disableSecureFlag && gradle.startParameter.taskNames.any { it.contains("publish", ignoreCase = true) }) {
    throw GradleException("judoDisableSecureFlag=true must not be used when publishing judokit-android.")
}

android {
    namespace = Namespaces.LIBRARY
    version = Versions.VERSION_NAME

    defaultConfig {
        buildConfigField("boolean", "DISABLE_SECURE_FLAG", disableSecureFlag.toString())
    }
}

dependencies {
    // For the UI configuration classes
    api(libs.judopay.judo3ds2)

    implementation(libs.bundles.kotlinx.coroutines)
    implementation(libs.bundles.androidx.lifecycle)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.bundles.androidx.navigation)

    // For the exposed API client callbacks interfaces
    api(libs.squareup.retrofit2)
    implementation(libs.squareup.retrofit2.converter.gson)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.vectordrawable)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.activity.ktx)

    implementation(libs.android.material)

    implementation(libs.play.services.wallet)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    compileOnly(libs.ravelin.encrypt)

    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.vintage.engine)
    testRuntimeOnly(libs.junit.jupiter.engine)

    testImplementation(libs.squareup.okhttp3.mockwebserver)
    testImplementation(platform(libs.squareup.okhttp3.bom))
    testImplementation(libs.mockk)
    testImplementation(libs.google.truth)
    testImplementation(libs.androidx.core.testing)

    testImplementation(project(":judokit-android"))
}

// Fails `check` if consumer-rules.pro gets broad enough to stop R8 shrinking apps that use the
// SDK. Measured with the R8 Configuration Analyzer on the sample app's release build; the SDK's
// rules kept 628 items when this was added.
configureConsumerKeepRulesVerification(
    appProjectPath = ":judokit-android-examples",
    maxKeptItems = 700,
    allowedDontwarn = listOf("com.judopay.", "com.ravelin."),
)
