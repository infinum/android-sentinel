package com.infinum.sentinel.ui.crash.handler

import android.content.Context
import android.util.Log
import com.infinum.sentinel.data.models.local.CrashEntity
import com.infinum.sentinel.data.models.local.crash.CrashData
import com.infinum.sentinel.data.sources.local.room.dao.CrashesDao
import com.infinum.sentinel.extensions.applicationName
import com.infinum.sentinel.extensions.asExceptionData
import com.infinum.sentinel.extensions.asThreadData
import com.infinum.sentinel.ui.shared.notification.NotificationFactory
import kotlinx.coroutines.runBlocking
import me.tatarka.inject.annotations.Inject

@Inject
internal class SentinelUncaughtExceptionHandler(
    private val context: Context,
    private val notificationFactory: NotificationFactory,
    private val dao: CrashesDao,
) : SentinelExceptionHandler {
    private var catchUncaughtExceptions: Boolean = false

    private val originalDefaultHandler: Thread.UncaughtExceptionHandler? = Thread.getDefaultUncaughtExceptionHandler()

    private var currentDefaultHandler: Thread.UncaughtExceptionHandler? = originalDefaultHandler

    /**
     * Even when recording throws, the next handler must still run: it is what reports the crash
     * to the host's crash reporter and ends the process.
     */
    @Suppress("TooGenericExceptionCaught")
    override fun uncaughtException(
        t: Thread,
        e: Throwable,
    ) {
        try {
            if (catchUncaughtExceptions) {
                record(t, e)
            }
        } catch (recordingFailure: Throwable) {
            Log.e("Sentinel", "Failed to record a crash or to notify about it", recordingFailure)
        } finally {
            currentDefaultHandler?.uncaughtException(t, e)
        }
    }

    override fun start() {
        catchUncaughtExceptions = true
    }

    override fun stop() {
        catchUncaughtExceptions = false
    }

    override fun setExceptionHandler(handler: Thread.UncaughtExceptionHandler?) {
        this.currentDefaultHandler = handler ?: originalDefaultHandler
    }

    private fun record(
        t: Thread,
        e: Throwable,
    ) {
        val entity =
            CrashEntity(
                applicationName = context.applicationName,
                timestamp = System.currentTimeMillis(),
                data =
                CrashData(
                    thread = t.asThreadData(),
                    exception = e.asExceptionData(),
                ),
            )
        val id: Long = runBlocking { dao.save(entity) }
        notificationFactory.showCrash(context.applicationName, id, entity)
    }
}
