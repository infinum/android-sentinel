package com.infinum.sentinel.extensions

import com.infinum.sentinel.Sentinel
import com.infinum.sentinel.data.models.local.CrashMonitorEntity
import com.infinum.sentinel.ui.crash.anr.SentinelAnrObserver
import com.infinum.sentinel.ui.crash.handler.SentinelExceptionHandler
import org.junit.Assert.assertEquals
import org.junit.Test

internal class CrashMonitorEntityExtensionsTest {
    private val exceptionHandler = FakeExceptionHandler()
    private val anrObserver = FakeAnrObserver()

    @Test
    fun onlyAnrsEnabled_startsAnrObserverAndStopsExceptionHandler() {
        CrashMonitorEntity(id = 0, notifyExceptions = false, notifyAnrs = true)
            .applyTo(exceptionHandler, anrObserver)

        assertEquals(false, exceptionHandler.isStarted)
        assertEquals(true, anrObserver.isStarted)
    }

    @Test
    fun onlyExceptionsEnabled_startsExceptionHandlerAndStopsAnrObserver() {
        CrashMonitorEntity(id = 0, notifyExceptions = true, notifyAnrs = false)
            .applyTo(exceptionHandler, anrObserver)

        assertEquals(true, exceptionHandler.isStarted)
        assertEquals(false, anrObserver.isStarted)
    }

    private class FakeExceptionHandler : SentinelExceptionHandler {
        var isStarted: Boolean? = null

        override fun start() {
            isStarted = true
        }

        override fun stop() {
            isStarted = false
        }

        override fun setExceptionHandler(handler: Thread.UncaughtExceptionHandler?) = Unit

        override fun uncaughtException(
            t: Thread,
            e: Throwable,
        ) = Unit
    }

    private class FakeAnrObserver : SentinelAnrObserver {
        var isStarted: Boolean? = null

        override fun start() {
            isStarted = true
        }

        override fun stop() {
            isStarted = false
        }

        override fun setListener(listener: Sentinel.ApplicationNotRespondingListener?) = Unit
    }
}
