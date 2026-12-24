package com.infinum.sentinel.extensions

import com.infinum.sentinel.data.models.local.crash.CauseData
import com.infinum.sentinel.data.models.local.crash.ExceptionData
import java.util.Collections
import java.util.IdentityHashMap

// A database row larger than about 2 MB cannot be read back, and one such crash fails loading all of them. JSON takes at
// most 6 bytes for a character, so an exception with this many stays below that whatever its text is. The file name and the
// notes on what was left out come on top, and are small enough to fit in the remaining space
private const val MAX_STORED_CHARS = 262_144
private const val MAX_FILE_NAME_CHARS = 256

// At most a quarter of the characters go to the name and half to the message, which leaves the rest for frames
private const val NAME_DIVISOR = 4
private const val MESSAGE_DIVISOR = 2
private const val MAX_CAUSES = 31
private const val MAX_CAUSE_FRAMES = 256

internal fun Throwable.asExceptionData(isANR: Boolean = false): ExceptionData {
    val causes = causes()
    // Where the root cause was thrown, or the nearest cause around it that has a line number. Native frames have none
    val frame =
        causes
            .asReversed()
            .firstNotNullOfOrNull { cause -> cause.stackTrace.firstOrNull { it.lineNumber >= 0 } }
            ?: stackTrace.firstOrNull()
    val omittedCauses = (causes.size - MAX_CAUSES).coerceAtLeast(0)
    // The root cause is the most useful one, so a long chain loses the causes just before it
    val storedCauses = if (omittedCauses > 0) causes.take(MAX_CAUSES - 1) + causes.last() else causes
    val maxChars = MAX_STORED_CHARS / (storedCauses.size + 1)
    // The message is limited here too, as a wrapper without its own repeats the one of its cause
    val outermost = shortened(maxChars)
    return ExceptionData(
        name = outermost.name,
        message = outermost.message,
        stackTrace = outermost.stackTrace,
        file = frame?.fileName?.shortened(MAX_FILE_NAME_CHARS),
        lineNumber = frame?.lineNumber ?: Int.MIN_VALUE,
        isANRException = isANR,
        causes =
        storedCauses.mapIndexed { index, cause ->
            val data = cause.shortened(maxChars, MAX_CAUSE_FRAMES)
            if (omittedCauses > 0 && index == storedCauses.lastIndex - 1) {
                data.copy(stackTrace = data.stackTrace + "... $omittedCauses more causes")
            } else {
                data
            }
        },
    )
}

private fun Throwable.typeName(): String = toString().replace(": $message", "", true)

private fun Throwable.shortened(
    maxChars: Int,
    maxFrames: Int = Int.MAX_VALUE,
): CauseData {
    // Taken from the full message, which would not be found in the text of the exception once shortened
    val name = typeName().shortened(maxChars / NAME_DIVISOR)
    val message = message?.shortened(maxChars / MESSAGE_DIVISOR)
    return CauseData(
        name = name,
        message = message,
        stackTrace = stackTrace.asStringArray().shortened(maxFrames, maxChars - name.length - (message?.length ?: 0)),
    )
}

private fun String.shortened(maxChars: Int): String =
    if (length > maxChars) "${take(maxChars)}... ${length - maxChars} more characters" else this

private fun List<String>.shortened(
    maxFrames: Int,
    maxChars: Int,
): List<String> {
    var remaining = maxChars
    val kept =
        take(maxFrames).takeWhile {
            // One more for the separator
            remaining -= it.length + 1
            remaining >= 0
        }
    return if (kept.size < size) kept + "... ${size - kept.size} more" else kept
}

// Compared by identity, as a chain may loop back on itself
private fun Throwable.causes(): List<Throwable> {
    val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
    seen.add(this)
    return generateSequence(cause) { it.cause }
        .takeWhile { seen.add(it) }
        .toList()
}
