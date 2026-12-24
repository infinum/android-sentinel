package com.infinum.sentinel.extensions

import com.infinum.sentinel.data.models.local.crash.CrashData
import com.infinum.sentinel.data.models.local.crash.ExceptionData
import com.infinum.sentinel.data.sources.local.room.typeconverters.CrashDataConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class ThrowableExtensionsTest {
    private val converter = CrashDataConverter()

    private val appFrame = frame("com.example.Repository", "load", "Repository.kt", 42)
    private val wrapperFrame = frame("com.example.Screen", "open", "Screen.kt", 17)
    private val frameworkFrame = frame("android.app.ActivityThread", "performLaunchActivity", "ActivityThread.java", 3782)

    @Test
    fun wrappedException_takesFileAndLineFromRootCause() {
        val data = wrapped().asExceptionData()

        assertEquals("java.lang.RuntimeException", data.name)
        assertEquals("Unable to start activity", data.message)
        assertEquals("Repository.kt", data.file)
        assertEquals(42, data.lineNumber)
    }

    @Test
    fun wrappedException_printsEveryCauseWithItsFrames() {
        val print = wrapped().asExceptionData().asPrint("\n")

        assertEquals(
            "java.lang.RuntimeException: Unable to start activity " +
                "\n at android.app.ActivityThread.performLaunchActivity(ActivityThread.java:3782)" +
                "\nCaused by: java.lang.IllegalArgumentException: bad screen " +
                "\n at com.example.Screen.open(Screen.kt:17)" +
                "\nCaused by: java.lang.IllegalStateException: boom " +
                "\n at com.example.Repository.load(Repository.kt:42)",
            print,
        )
    }

    @Test
    fun causesSurviveStorage() {
        val stored = converter.fromEntity(CrashData(exception = wrapped().asExceptionData()))

        val print = converter.toEntity(stored).exception?.asPrint().orEmpty()

        assertTrue(print, print.contains("Caused by: java.lang.IllegalStateException: boom"))
    }

    @Test
    fun rootCauseWithoutFrames_takesFileAndLineFromNearestCauseWithFrames() {
        val exception = wrapped()
        exception.cause!!.cause!!.stackTrace = emptyArray()

        val data = exception.asExceptionData()

        assertEquals("Screen.kt", data.file)
        assertEquals(17, data.lineNumber)
    }

    @Test
    fun rootCauseThrownFromNativeCode_takesFirstFrameWithALineNumber() {
        val exception = wrapped()
        exception.cause!!.cause!!.stackTrace = arrayOf(frame("libcore.io.Linux", "open", "Linux.java", -2), appFrame)

        val data = exception.asExceptionData()

        assertEquals("Repository.kt", data.file)
        assertEquals(42, data.lineNumber)
    }

    @Test
    fun veryDeepCauseStackTrace_isShortened() {
        val exception = wrapped()
        exception.cause!!.cause!!.stackTrace = Array(5_000) { appFrame }

        val rootCause = exception.asExceptionData().asPrint("\n").substringAfter("IllegalStateException")

        assertEquals(256, Regex("Repository.kt").findAll(rootCause).count())
        assertTrue(rootCause, rootCause.endsWith("... 4744 more"))
    }

    @Test
    fun hugeCauseMessageRepeatedByItsWrapper_isShortenedInBoth() {
        val data = RuntimeException(IllegalStateException("x".repeat(3_000_000))).asExceptionData()

        assertFitsInDatabaseRow(data)
        assertEquals("java.lang.RuntimeException", data.name)
        assertTrue(data.message.orEmpty().startsWith("java.lang.IllegalStateException: xxx"))
        assertTrue(data.message.orEmpty().endsWith(" more characters"))
        val cause = data.causes.single()
        assertEquals("java.lang.IllegalStateException", cause.name)
        assertEquals("x".repeat(65_536) + "... 2934464 more characters", cause.message)
    }

    @Test
    fun hugeMessageOfEscapedCharacters_fitsInDatabaseRow() {
        val message = "\u0001".repeat(3_000_000)

        assertFitsInDatabaseRow(IllegalStateException(message, IllegalStateException(message)).asExceptionData())
    }

    @Test
    fun hugeTextInsteadOfTypeName_fitsInDatabaseRow() {
        val exception =
            object : RuntimeException("boom") {
                override fun toString() = "\u0001".repeat(3_000_000)
            }

        assertFitsInDatabaseRow(RuntimeException("Wrapper", exception).asExceptionData())
    }

    @Test
    fun hugeFileName_isShortened() {
        val fileName = "\u0001".repeat(3_000_000)
        val exception =
            IllegalStateException("boom").apply { stackTrace = arrayOf(frame("com.example.Repository", "load", fileName, 42)) }

        val data = exception.asExceptionData()

        assertFitsInDatabaseRow(data)
        assertEquals("\u0001".repeat(256) + "... 2999744 more characters", data.file)
        assertEquals(42, data.lineNumber)
    }

    @Test
    fun longCauseChain_keepsRootCauseAndCountsOmittedCauses() {
        val data = chainOf(causes = 1_000, frames = Array(300) { wrapperFrame }).asExceptionData()

        assertFitsInDatabaseRow(data)
        assertEquals(31, data.causes.size)
        assertEquals("Wrapper 999", data.message)
        assertEquals("Wrapper 998", data.causes.first().message)
        assertEquals("... 969 more causes", data.causes[29].stackTrace.last())
        assertEquals("boom", data.causes.last().message)
        assertEquals("com.example.Repository.load(Repository.kt:42)", data.causes.last().stackTrace.first())
        assertEquals("Repository.kt", data.file)
        assertEquals(42, data.lineNumber)
    }

    @Test
    fun longCauseChainWithoutFrames_fitsInDatabaseRow() {
        assertFitsInDatabaseRow(chainOf(causes = 50_000, frames = emptyArray()).asExceptionData())
    }

    @Test
    fun longestCauseChainThatIsKeptWhole_hasNoOmittedCauses() {
        val data = chainOf(causes = 31, frames = arrayOf(wrapperFrame)).asExceptionData()

        assertEquals(31, data.causes.size)
        assertFalse(data.asPrint().contains("more causes"))
    }

    @Test
    fun veryDeepOutermostStackTrace_fitsInDatabaseRow() {
        val exception = StackOverflowError().apply { stackTrace = Array(100_000) { appFrame } }

        val data = exception.asExceptionData()

        assertFitsInDatabaseRow(data)
        assertEquals("... ${100_001 - data.stackTrace.size} more", data.stackTrace.last())
    }

    @Test(timeout = 5_000)
    fun cyclicCauses_areListedOnce() {
        val first = IllegalStateException("first").apply { stackTrace = arrayOf(wrapperFrame) }
        val second = IllegalStateException("second").apply { stackTrace = arrayOf(appFrame) }
        first.initCause(second)
        second.initCause(first)

        val data = first.asExceptionData()

        assertEquals("Repository.kt", data.file)
        assertEquals(1, Regex("Caused by").findAll(data.asPrint()).count())
    }

    @Test
    fun exceptionWithoutCause_printsAsBefore() {
        val data =
            IllegalStateException("boom")
                .apply { stackTrace = arrayOf(appFrame, wrapperFrame) }
                .asExceptionData()

        assertEquals("Repository.kt", data.file)
        assertEquals(
            "java.lang.IllegalStateException: boom " +
                "\n at com.example.Repository.load(Repository.kt:42), " +
                "\n at com.example.Screen.open(Screen.kt:17)",
            data.asPrint("\n"),
        )
    }

    @Test
    fun crashStoredBeforeCausesWereRecorded_stillDecodes() {
        val stored =
            """{"exception":{"message":"boom","name":"java.lang.IllegalStateException",""" +
                """"file":"Repository.kt","lineNumber":42,"stack_trace":["a"],"is_ANR_exception":false}}"""

        val exception = converter.toEntity(stored).exception

        assertEquals("java.lang.IllegalStateException: boom \n at a", exception?.asPrint("\n"))
    }

    // Less than the 2 MB that Android reads a row into, to leave room for its other columns
    private fun assertFitsInDatabaseRow(data: ExceptionData) {
        val size = converter.fromEntity(CrashData(exception = data)).toByteArray().size

        assertTrue("$size bytes", size < 1_900_000)
    }

    private fun chainOf(
        causes: Int,
        frames: Array<StackTraceElement>,
    ): Throwable {
        val root: Throwable = IllegalStateException("boom").apply { stackTrace = arrayOf(appFrame) }
        return (0 until causes).fold(root) { cause, index ->
            IllegalArgumentException("Wrapper $index", cause).apply { stackTrace = frames }
        }
    }

    private fun wrapped(): Throwable {
        val root = IllegalStateException("boom").apply { stackTrace = arrayOf(appFrame) }
        val middle = IllegalArgumentException("bad screen", root).apply { stackTrace = arrayOf(wrapperFrame) }
        return RuntimeException("Unable to start activity", middle).apply { stackTrace = arrayOf(frameworkFrame) }
    }

    private fun frame(
        className: String,
        methodName: String,
        fileName: String,
        lineNumber: Int,
    ) = StackTraceElement(className, methodName, fileName, lineNumber)
}
