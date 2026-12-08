import com.judopay.judokit.Namespaces
import com.judopay.judokit.Versions

plugins {
    id("judokit.android.application")
    id("judokit.android.kotlin")
    id("judokit.android.lint")
    id("judokit.firebase")
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.junit5)
}

android {
    namespace = Namespaces.EXAMPLE_APP

    defaultConfig {
        applicationId = Namespaces.EXAMPLE_APP
        versionName = Versions.VERSION_NAME
        // Navigation 3 needs API 24. Only the example app: the SDK itself still supports API 23.
        minSdk = 24
    }
}

dependencies {
    implementation(project(":judokit-android"))

    implementation(libs.kotlin.reflect)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.core.ktx)
    implementation(libs.android.material)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.chucker)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.fragment.compose)
    implementation(libs.kotlinx.serialization.core)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.activity.ktx)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.material.icons.core)
    implementation(libs.androidx.ui.tooling.preview)

    implementation(libs.squareup.retrofit2)
    implementation(libs.squareup.retrofit2.converter.gson)
    // Pin gson to the catalog version so the app and androidTest runtime classpaths resolve consistently.
    implementation(libs.gson)
    implementation(libs.ravelin.encrypt)
    implementation(libs.androidx.material3.android)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // https://issuetracker.google.com/issues/122321150
    debugImplementation(libs.androidx.junit.ktx)
    debugImplementation(libs.androidx.espresso.contrib)

    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.google.truth)
    testImplementation(libs.turbine)

    androidTestImplementation(libs.gson)
    androidTestImplementation(libs.bundles.androidx.espresso)
    androidTestImplementation(libs.bundles.androidx.test)
    androidTestImplementation(libs.androidx.ui.test.junit4)
    androidTestImplementation(libs.google.truth)
    androidTestImplementation(libs.androidx.room.runtime)
}
