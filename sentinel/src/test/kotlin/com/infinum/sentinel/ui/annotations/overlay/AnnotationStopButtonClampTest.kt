package com.infinum.sentinel.ui.annotations.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

internal class AnnotationStopButtonClampTest {
    // A 100 px control laid out at 800 in a 1000 px parent can move 800 px back and 100 px on.

    @Test
    fun `keeps an in-bounds drag unchanged`() {
        assertEquals(-300f, AnnotationStopButton.clampTranslation(-300f, start = 800, size = 100, parentSize = 1000), 0f)
    }

    @Test
    fun `stops at the parent's far edge`() {
        assertEquals(100f, AnnotationStopButton.clampTranslation(500f, start = 800, size = 100, parentSize = 1000), 0f)
    }

    @Test
    fun `stops at the parent's near edge`() {
        assertEquals(-800f, AnnotationStopButton.clampTranslation(-2000f, start = 800, size = 100, parentSize = 1000), 0f)
    }

    @Test
    fun `does not limit the drag before the parent is measured`() {
        assertEquals(5000f, AnnotationStopButton.clampTranslation(5000f, start = 800, size = 100, parentSize = 0), 0f)
        assertEquals(5000f, AnnotationStopButton.clampTranslation(5000f, start = 800, size = 100, parentSize = null), 0f)
    }
}
