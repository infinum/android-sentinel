package com.infinum.sentinel.extensions

import com.infinum.sentinel.data.models.local.crash.CauseData
import com.infinum.sentinel.data.models.local.crash.ExceptionData
import java.util.Collections
import java.util.IdentityHashMap

// Keeps a stored crash well within what a database row can be read back with, even after a stack overflow
private const val MAX_CAUSE_FRAMES = 256

internal fun Throwable.asExceptionData(isANR: Boolean = false): ExceptionData {
    val causes = causes()
    // Where the root cause was thrown, or the nearest cause around it that has a line number. Native frames have none
    val frame =
        causes
            .asReversed()
            .firstNotNullOfOrNull { cause -> cause.stackTrace.firstOrNull { it.lineNumber >= 0 } }
            ?: stackTrace.firstOrNull()
    return ExceptionData(
        name = typeName(),
        message = message,
        stackTrace = stackTrace.asStringArray(),
        file = frame?.fileName,
        lineNumber = frame?.lineNumber ?: Int.MIN_VALUE,
        isANRException = isANR,
        causes =
        causes.map {
            CauseData(
                name = it.typeName(),
                message = it.message,
                stackTrace = it.shortenedStackTrace(),
            )
        },
    )
}

private fun Throwable.typeName(): String = toString().replace(": $message", "", true)

private fun Throwable.shortenedStackTrace(): List<String> {
    val frames = stackTrace.asStringArray()
    val omitted = frames.size - MAX_CAUSE_FRAMES
    return if (omitted > 0) frames.take(MAX_CAUSE_FRAMES) + "... $omitted more" else frames
}

// Compared by identity, as a chain may loop back on itself
private fun Throwable.causes(): List<Throwable> {
    val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
    seen.add(this)
    return generateSequence(cause) { it.cause }
        .takeWhile { seen.add(it) }
        .toList()
}
