package com.infinum.sentinel

import android.content.Context
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class SecondaryProcessTest {
    @Test
    fun watch_isIgnored() = assertIgnored("watch")

    @Test
    fun show_isIgnored() = assertIgnored("show")

    @Test
    fun setExceptionHandler_isIgnored() = assertIgnored("setExceptionHandler")

    @Test
    fun setAnrListener_isIgnored() = assertIgnored("setAnrListener")

    private fun assertIgnored(method: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val result = context.contentResolver.call(SecondaryProcessProvider.URI, method, null, null)!!

        assertNotEquals(Process.myPid(), result.getInt(SecondaryProcessProvider.KEY_PID))
        assertFalse(result.getBoolean(SecondaryProcessProvider.KEY_INITIALIZED))
        assertNull(result.getString(SecondaryProcessProvider.KEY_FAILURE))
    }
}
