package com.infinum.sentinel.data.sources.local.room.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.infinum.sentinel.data.models.local.CrashEntity
import com.infinum.sentinel.data.models.local.crash.CrashData
import com.infinum.sentinel.data.sources.local.room.SentinelDatabase
import com.infinum.sentinel.extensions.asExceptionData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class CrashesDaoTest {
    private val database =
        Room
            .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), SentinelDatabase::class.java)
            .build()

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun crashWithHugeCauseMessage_canBeReadBack() {
        val cause = IllegalStateException("x".repeat(HUGE_MESSAGE_LENGTH))

        assertCanBeReadBack(IllegalArgumentException("Wrapper", cause))
    }

    @Test
    fun crashWithHugeCauseMessageRepeatedByItsWrapper_canBeReadBack() {
        // Without a message of its own, the wrapper takes over the text of its cause.
        assertCanBeReadBack(RuntimeException(IllegalStateException("x".repeat(HUGE_MESSAGE_LENGTH))))
    }

    @Test
    fun crashWithLongCauseChain_canBeReadBack() {
        val frames = Array(200) { StackTraceElement("com.example.feature.Repository", "load", "Repository.kt", it) }
        val root: Throwable = IllegalStateException("Root").apply { stackTrace = frames }

        assertCanBeReadBack(
            (1..500).fold(root) { cause, index ->
                IllegalArgumentException("Wrapper $index", cause).apply { stackTrace = frames }
            },
        )
    }

    private fun assertCanBeReadBack(exception: Throwable) =
        runBlocking {
            val entity =
                CrashEntity(
                    applicationName = "Test",
                    timestamp = 0,
                    data = CrashData(exception = exception.asExceptionData()),
                )
            val id = database.crashes().save(entity)

            assertEquals(listOf(entity.copy(id = id)), database.crashes().loadAll().first())
        }

    private companion object {
        const val HUGE_MESSAGE_LENGTH = 2_100_000
    }
}
