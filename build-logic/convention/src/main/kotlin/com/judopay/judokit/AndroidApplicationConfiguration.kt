package com.judopay.judokit

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Project

internal fun Project.configureAndroidApplication(extension: ApplicationExtension) =
    extension.apply {
        val appIdSuffix = findProperty("applicationIdSuffix")?.toString()

        defaultConfig {
            targetSdk = Versions.TARGET_SDK
            versionCode = getVersionCode()

            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            // Test credentials are not compiled into BuildConfig: the APKs are uploaded as public CI artifacts.
            // The instrumented tests read them from instrumentation arguments at run time (see TestConfig).
        }

        buildFeatures {
            compose = true
            viewBinding = true
        }

        buildTypes {
            getByName("release") {
                isMinifyEnabled = true
                proguardFiles(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro",
                )
                applicationIdSuffix = appIdSuffix.takeIf { !it.isNullOrBlank() }
            }
        }
    }
