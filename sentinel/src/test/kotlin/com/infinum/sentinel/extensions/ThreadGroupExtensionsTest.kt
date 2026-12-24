package com.infinum.sentinel.extensions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class ThreadGroupExtensionsTest {
    private val rootGroup = generateSequence(Thread.currentThread().threadGroup) { it.parent }.last()

    @Test
    fun rootGroup_hasNoParent() {
        val data = rootGroup.asThreadGroupData()

        assertEquals(rootGroup.name, data?.name)
        assertNull(data?.parent)
    }

    @Test
    fun childGroup_hasItsParentsName() {
        val data = ThreadGroup(rootGroup, "child").asThreadGroupData()

        assertEquals("child", data?.name)
        assertEquals(rootGroup.name, data?.parent)
    }
}
