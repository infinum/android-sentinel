package com.infinum.sentinel.extensions

import com.infinum.sentinel.data.models.local.CrashMonitorEntity
import com.infinum.sentinel.ui.crash.anr.SentinelAnrObserver
import com.infinum.sentinel.ui.crash.handler.SentinelExceptionHandler

internal fun CrashMonitorEntity.applyTo(
    exceptionHandler: SentinelExceptionHandler,
    anrObserver: SentinelAnrObserver,
) {
    if (notifyExceptions) {
        exceptionHandler.start()
    } else {
        exceptionHandler.stop()
    }
    if (notifyAnrs) {
        anrObserver.start()
    } else {
        anrObserver.stop()
    }
}
