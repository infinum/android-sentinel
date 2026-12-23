package com.infinum.sentinel.extensions

import com.infinum.sentinel.data.models.local.crash.CrashData
import com.infinum.sentinel.data.sources.local.room.typeconverters.CrashDataConverter
import org.junit.Assert.assertEquals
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
