package com.infinum.sentinel.ui.crash.handler

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.infinum.sentinel.data.models.local.CrashEntity
import com.infinum.sentinel.data.sources.local.room.dao.CrashesDao
import com.infinum.sentinel.ui.shared.notification.NotificationFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class SentinelUncaughtExceptionHandlerTest {
    private val platformHandler = Thread.getDefaultUncaughtExceptionHandler()

    private val originalHandler = RecordingHandler()

    private val dao = FakeCrashesDao()

    private val notificationFactory = FakeNotificationFactory()

    private val crash = IllegalStateException("Crash")

    private lateinit var handler: SentinelUncaughtExceptionHandler

    @Before
    fun setup() {
        // The handler picks up the default one when it is created.
        Thread.setDefaultUncaughtExceptionHandler(originalHandler)
        handler =
            SentinelUncaughtExceptionHandler(
                ApplicationProvider.getApplicationContext(),
                notificationFactory,
                dao,
            )
        handler.start()
    }

    @After
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(platformHandler)
    }

    @Test
    fun crash_isRecordedAndForwarded() {
        handler.uncaughtException(Thread.currentThread(), crash)

        assertEquals(1, dao.saved.size)
        assertEquals(listOf<Throwable>(crash), originalHandler.received)
    }

    @Test
    fun failedSave_stillForwardsTheCrash() {
        dao.failure = IllegalStateException("Disk full")

        handler.uncaughtException(Thread.currentThread(), crash)

        assertEquals(listOf<Throwable>(crash), originalHandler.received)
    }

    @Test
    fun errorWhileNotifying_stillForwardsTheCrash() {
        notificationFactory.failure = OutOfMemoryError()

        handler.uncaughtException(Thread.currentThread(), crash)

        assertEquals(listOf<Throwable>(crash), originalHandler.received)
    }

    @Test
    fun crashOnRootThreadGroup_isRecordedAndForwarded() {
        val rootGroup = generateSequence(Thread.currentThread().threadGroup) { it.parent }.last()

        handler.uncaughtException(Thread(rootGroup) {}, crash)

        assertEquals(1, dao.saved.size)
        assertEquals(listOf<Throwable>(crash), originalHandler.received)
    }

    @Test
    fun customHandler_replacesTheOriginalOne() {
        val customHandler = RecordingHandler()
        handler.setExceptionHandler(customHandler)

        handler.uncaughtException(Thread.currentThread(), crash)

        assertEquals(listOf<Throwable>(crash), customHandler.received)
        assertTrue(originalHandler.received.isEmpty())
    }

    @Test
    fun nullHandler_restoresTheOriginalOne() {
        handler.setExceptionHandler(RecordingHandler())
        handler.setExceptionHandler(null)

        handler.uncaughtException(Thread.currentThread(), crash)

        assertEquals(listOf<Throwable>(crash), originalHandler.received)
    }

    private class RecordingHandler : Thread.UncaughtExceptionHandler {
        val received = mutableListOf<Throwable>()

        override fun uncaughtException(
            t: Thread,
            e: Throwable,
        ) {
            received += e
        }
    }

    private class FakeNotificationFactory : NotificationFactory {
        var failure: Throwable? = null

        override fun showCrash(
            applicationName: String,
            id: Long,
            entity: CrashEntity,
        ) {
            failure?.let { throw it }
        }

        override fun showAnr(
            applicationName: String,
            id: Long,
            entity: CrashEntity,
        ) = Unit

        override fun showExpiredCertificate(
            applicationName: String,
            count: Int,
        ) = Unit

        override fun showToExpireCertificate(
            applicationName: String,
            count: Int,
        ) = Unit
    }

    private class FakeCrashesDao : CrashesDao {
        val saved = mutableListOf<CrashEntity>()
        var failure: Throwable? = null

        override suspend fun save(entity: CrashEntity): Long {
            failure?.let { throw it }
            saved += entity
            return saved.size.toLong()
        }

        override suspend fun loadById(id: Long): CrashEntity = error("Not used")

        override fun loadAll(): Flow<List<CrashEntity>> = emptyFlow()

        override suspend fun deleteById(id: Long) = Unit

        override suspend fun deleteAll() = Unit
    }
}
