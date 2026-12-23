package com.infinum.sentinel.ui.crash.anr

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.infinum.sentinel.data.models.local.CrashEntity
import com.infinum.sentinel.data.sources.local.room.dao.CrashesDao
import com.infinum.sentinel.ui.shared.notification.NotificationFactory
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class SentinelUiAnrObserverTest {
    private val executor = Executors.newSingleThreadExecutor()

    private val notificationFactory = RecordingNotificationFactory()

    private val observer =
        SentinelUiAnrObserver(
            SentinelAnrObserverRunnable(
                ApplicationProvider.getApplicationContext(),
                notificationFactory,
                NoOpCrashesDao,
            ),
            executor,
        )

    @After
    fun tearDown() {
        executor.shutdownNow()
    }

    @Test
    fun startAfterStop_keepsObserving() {
        // Startup with ANR monitoring off, then the switch turned on in Settings.
        observer.stop()
        observer.start()

        // Queued behind the observer loop, so it only runs once the loop has given up.
        val observerExited = executor.submit {}
        Thread.sleep(OBSERVATION_MILLIS)

        assertFalse(observerExited.isDone)
        // A reported ANR would also keep the loop blocked, so rule that out.
        assertEquals(0, notificationFactory.anrCount)
        observerExited.cancel(false)
        executor.shutdownNow()
        executor.awaitTermination(1, TimeUnit.SECONDS)
    }

    private class RecordingNotificationFactory : NotificationFactory {
        @Volatile
        var anrCount = 0


        override fun showCrash(
            applicationName: String,
            id: Long,
            entity: CrashEntity,
        ) = Unit

        override fun showAnr(
            applicationName: String,
            id: Long,
            entity: CrashEntity,
        ) {
            anrCount++
        }

        override fun showExpiredCertificate(
            applicationName: String,
            count: Int,
        ) = Unit

        override fun showToExpireCertificate(
            applicationName: String,
            count: Int,
        ) = Unit
    }

    private object NoOpCrashesDao : CrashesDao {
        override suspend fun save(entity: CrashEntity): Long = 0

        override suspend fun loadById(id: Long): CrashEntity = error("Not used")

        override fun loadAll(): Flow<List<CrashEntity>> = emptyFlow()

        override suspend fun deleteById(id: Long) = Unit

        override suspend fun deleteAll() = Unit
    }

    private companion object {
        // Longer than one ANR check plus the 2 second grace period before a stopped observer exits.
        const val OBSERVATION_MILLIS = 6_000L
    }
}
