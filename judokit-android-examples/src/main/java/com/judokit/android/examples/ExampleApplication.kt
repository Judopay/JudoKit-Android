package com.judokit.android.examples

import android.app.Application
import android.content.Context
import androidx.preference.PreferenceManager
import com.judokit.android.examples.di.AppContainer
import com.judokit.android.examples.di.DefaultAppContainer
import com.judopay.judokit.android.api.factory.JudoHttpInterceptors

class ExampleApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)

        // Seed the settings with their XML defaults on first launch, before anything reads them.
        PreferenceManager.setDefaultValues(this, R.xml.root_preferences, false)
        PreferenceManager.setDefaultValues(this, R.xml.google_pay_preferences, false)

        JudoHttpInterceptors.interceptors = listOf(container.chuckerInterceptor)
    }
}

/** The [AppContainer] of the app this [Context] belongs to. */
val Context.appContainer: AppContainer
    get() = (applicationContext as ExampleApplication).container
