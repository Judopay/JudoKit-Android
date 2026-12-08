package com.judokit.android.examples.feature.result

import kotlinx.serialization.Serializable

@Serializable
data class ResultItem(
    val title: String,
    val value: String,
    val subResult: Result? = null,
)

@Serializable
data class Result(
    val title: String,
    val items: List<ResultItem>,
)
