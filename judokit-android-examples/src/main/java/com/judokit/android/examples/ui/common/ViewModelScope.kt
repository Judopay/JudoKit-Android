package com.judokit.android.examples.ui.common

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * The scope a ViewModel runs in, the same as the default `viewModelScope`. ViewModels take it as a
 * constructor parameter so unit tests can pass a scope with a test dispatcher instead of replacing
 * `Dispatchers.Main`.
 */
fun mainViewModelScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
