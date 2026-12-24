package com.infinum.sentinel.data.models.local.crash

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ExceptionData(
    @SerialName("message")
    val message: String?,
    @SerialName("name")
    val name: String?,
    @SerialName("file")
    val file: String?,
    @SerialName("lineNumber")
    val lineNumber: Int,
    @SerialName("stack_trace")
    val stackTrace: List<String>,
    @SerialName("is_ANR_exception")
    val isANRException: Boolean = false,
    // Outermost first, so the root cause is last. Defaulted so that crashes stored without it still decode
    @SerialName("causes")
    val causes: List<CauseData> = emptyList(),
) {
    fun asPrint(spacer: String = "\n\t\t\t"): String =
        printThrowable(name, message, stackTrace, spacer) +
            causes.joinToString("") {
                "${spacer}Caused by: ${printThrowable(it.name, it.message, it.stackTrace, spacer)}"
            }

    private fun printThrowable(
        name: String?,
        message: String?,
        stackTrace: List<String>,
        spacer: String,
    ): String = "$name: $message ${stackTrace.joinToString { "$spacer at $it" }}"
}
