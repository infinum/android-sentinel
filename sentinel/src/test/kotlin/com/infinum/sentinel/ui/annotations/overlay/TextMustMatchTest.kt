package com.infinum.sentinel.ui.annotations.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

internal class TextMustMatchTest {
    @Test
    fun `a label with captured text must match even when it has an id`() {
        assertTrue(ViewTargetNode.textMustMatch(isTextField = false, capturedViewId = "title", capturedText = "Row 1"))
    }

    @Test
    fun `a text field with an id matches on the id alone`() {
        assertFalse(ViewTargetNode.textMustMatch(isTextField = true, capturedViewId = "email", capturedText = "a@b.c"))
    }

    @Test
    fun `a text field without an id must match its captured text`() {
        assertTrue(ViewTargetNode.textMustMatch(isTextField = true, capturedViewId = null, capturedText = "Row 1"))
    }

    @Test
    fun `nothing to match when no text was captured`() {
        assertFalse(ViewTargetNode.textMustMatch(isTextField = false, capturedViewId = null, capturedText = null))
        assertFalse(ViewTargetNode.textMustMatch(isTextField = true, capturedViewId = null, capturedText = null))
    }
}
