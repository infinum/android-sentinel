package com.infinum.sentinel

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.Process
import com.infinum.sentinel.di.LibraryComponents

/**
 * Runs in the `:secondary` process, where App Startup does not initialize Sentinel, and calls Sentinel there.
 */
internal class SecondaryProcessProvider : ContentProvider() {
    companion object {
        val URI: Uri = Uri.parse("content://com.infinum.sentinel.test.secondary")

        const val KEY_PID = "pid"
        const val KEY_INITIALIZED = "initialized"
        const val KEY_FAILURE = "failure"
    }

    override fun onCreate(): Boolean = true

    override fun call(
        method: String,
        arg: String?,
        extras: Bundle?,
    ): Bundle {
        val result =
            runCatching {
                when (method) {
                    "watch" -> Sentinel.watch()
                    "show" -> Sentinel.show()
                    "setExceptionHandler" -> Sentinel.setExceptionHandler(null)
                    "setAnrListener" -> Sentinel.setAnrListener(null)
                    else -> error("Unknown method $method")
                }
            }
        return Bundle().apply {
            putInt(KEY_PID, Process.myPid())
            putBoolean(KEY_INITIALIZED, LibraryComponents.isInitialized)
            putString(KEY_FAILURE, result.exceptionOrNull()?.stackTraceToString())
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
