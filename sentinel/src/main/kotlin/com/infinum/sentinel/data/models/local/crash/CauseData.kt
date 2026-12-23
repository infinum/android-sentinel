package com.infinum.sentinel.data.models.local.crash

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CauseData(
    @SerialName("message")
    val message: String?,
    @SerialName("name")
    val name: String?,
    @SerialName("stack_trace")
    val stackTrace: List<String>,
)
