package com.infinum.sentinel.data.sources.local.room.typeconverters

import com.infinum.sentinel.data.models.local.crash.CrashData
import com.infinum.sentinel.extensions.asThreadData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class CrashDataConverterTest {
    private val converter = CrashDataConverter()

    @Test
    fun crashOnRootThreadGroup_survivesARoundTrip() {
        val rootGroup = generateSequence(Thread.currentThread().threadGroup) { it.parent }.last()
        val data = CrashData(thread = Thread(rootGroup) {}.asThreadData())

        val restored = converter.toEntity(converter.fromEntity(data))

        assertEquals(data, restored)
        assertNull(restored.thread?.group?.parent)
    }
}
