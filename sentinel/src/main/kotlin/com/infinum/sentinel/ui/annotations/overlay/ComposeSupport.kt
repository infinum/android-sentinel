package com.infinum.sentinel.ui.annotations.overlay

import android.util.SparseArray
import android.view.View
import androidx.compose.runtime.Composer
import androidx.compose.runtime.Composition
import androidx.compose.runtime.ExperimentalComposeRuntimeApi
import androidx.compose.runtime.tooling.ComposeStackTraceMode
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.tooling.data.Group
import androidx.compose.ui.tooling.data.UiToolingDataApi
import androidx.compose.ui.tooling.data.asTree
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.roundToIntRect

/**
 * The reflection boundary for Compose support.
 *
 * Compose exposes no public API for reading a live composition, so this mirrors the approach
 * Square's Radiography uses: pull the [Composition] out of the host view's keyed tags, unwrap it
 * to its [Composer], and read the slot table through the tooling library's [asTree].
 *
 * All of this is version sensitive. Every entry point returns `null` rather than throwing when
 * Compose is missing or shaped differently than expected, and callers fall back to the View
 * resolver.
 */
internal object ComposeSupport {
    private const val ANDROID_COMPOSE_VIEW = "androidx.compose.ui.platform.AndroidComposeView"
    private const val WRAPPED_COMPOSITION = "androidx.compose.ui.platform.WrappedComposition"
    private const val COMPOSITION_IMPL = "androidx.compose.runtime.CompositionImpl"

    /** Whether Compose is on the runtime classpath at all. */
    val isAvailable: Boolean by lazy {
        try {
            Class.forName(ANDROID_COMPOSE_VIEW)
            true
        } catch (ignored: Throwable) {
            false
        }
    }

    /**
     * Makes Compose record source information, which gives each group its name and `file:line`.
     *
     * From Compose 1.12 the runtime records it only in [ComposeStackTraceMode.SourceInformation].
     * Without it no group is annotatable, and every tap selects the whole `ComposeView`. The mode
     * applies only to compositions created after this call, so call it at startup. A Compose
     * version without this API is ignored: the 1.11 versions we checked record source information
     * by default. Sentinel runs only in debug builds, so the extra recording cost does not reach
     * release.
     */
    @OptIn(ExperimentalComposeRuntimeApi::class)
    fun enableSourceInformation() {
        if (!isAvailable) return
        try {
            Composer.setDiagnosticStackTraceMode(ComposeStackTraceMode.SourceInformation)
        } catch (ignored: LinkageError) {
            // This Compose version does not have the API.
        }
    }

    /** Whether [view] is the private view type Compose uses to host a composition. */
    fun isComposeHost(view: View): Boolean =
        isAvailable && view.javaClass.name.contains("AndroidComposeView")

    /**
     * The composition under [view] adapted to [TargetNode], or `null` when the composition
     * cannot be read: an unsupported Compose version, or `ui-tooling-data` missing.
     *
     * The catch is wide on purpose. [groupTreeOf] reflects on non-public internals, and any of
     * these errors means the Compose version does not match, so the result is `null`.
     */
    @OptIn(UiToolingDataApi::class)
    fun rootNodeOf(view: View): TargetNode? =
        try {
            groupTreeOf(view)?.let { group ->
                val (offsetX, offsetY) = windowOffsetOf(view)
                ComposeTargetNode(group, parent = null, texts = visibleTextsOf(view), windowOffsetX = offsetX, windowOffsetY = offsetY)
            }
        } catch (ignored: LinkageError) {
            null
        } catch (ignored: Exception) {
            null
        }

    /** The on-screen position of [view]'s window origin: its screen location minus its window location. */
    private fun windowOffsetOf(view: View): Pair<Int, Int> {
        val onScreen = IntArray(2)
        val inWindow = IntArray(2)
        view.getLocationOnScreen(onScreen)
        view.getLocationInWindow(inWindow)
        return (onScreen[0] - inWindow[0]) to (onScreen[1] - inWindow[1])
    }

    /**
     * `file:line`, with any leading path stripped so the value matches what a developer would
     * grep for. `null` when either half is missing.
     */
    fun formatSourceLocation(sourceFile: String?, lineNumber: Int): String? {
        if (sourceFile.isNullOrBlank() || lineNumber <= 0) return null
        return "${sourceFile.substringAfterLast('/')}:$lineNumber"
    }

    /**
     * The displayed text of every semantics node under [view], in window coordinates.
     *
     * The text comes from semantics, not from the slot table, because slot data also holds
     * remembered values such as tokens. A password field and its whole subtree are skipped, and
     * typed input (`EditableText`) is never read.
     */
    private fun visibleTextsOf(view: View): List<ComposeText> {
        val root = (view as? RootForTest)?.semanticsOwner?.unmergedRootSemanticsNode ?: return emptyList()
        val result = mutableListOf<ComposeText>()
        fun visit(node: SemanticsNode) {
            if (node.config.contains(SemanticsProperties.Password)) return
            node.config.getOrNull(SemanticsProperties.Text)
                ?.joinToString(" ") { it.text }
                ?.takeIf { it.isNotBlank() }
                ?.let { result += ComposeText(node.boundsInWindow.roundToIntRect(), it) }
            node.children.forEach(::visit)
        }
        visit(root)
        return result
    }

    @OptIn(UiToolingDataApi::class)
    private fun groupTreeOf(view: View): Group? {
        val composition = view.keyedTags().firstIsInstanceOrNull<Composition>() ?: return null
        val composer = composition.unwrap().composerOrNull() ?: return null
        return composer.compositionData.asTree()
    }

    private fun View.keyedTags(): SparseArray<*> {
        val field =
            try {
                View::class.java.getDeclaredField("mKeyedTags").apply { isAccessible = true }
            } catch (ignored: NoSuchFieldException) {
                return SparseArray<Nothing>(0)
            }
        return field.get(this) as? SparseArray<*> ?: SparseArray<Nothing>(0)
    }

    private inline fun <reified T> SparseArray<*>.firstIsInstanceOrNull(): T? {
        for (index in 0 until size()) {
            val value = valueAt(index)
            if (value is T) return value
        }
        return null
    }

    private fun Composition.unwrap(): Composition {
        if (this::class.java.name != WRAPPED_COMPOSITION) return this
        val field = Class.forName(WRAPPED_COMPOSITION).getDeclaredField("original").apply { isAccessible = true }
        return field.get(this) as Composition
    }

    private fun Composition.composerOrNull(): Composer? {
        if (this::class.java.name != COMPOSITION_IMPL) return null
        val field = Class.forName(COMPOSITION_IMPL).getDeclaredField("composer").apply { isAccessible = true }
        return field.get(this) as? Composer
    }
}

/** A semantics node's displayed text and its bounds in window coordinates. */
internal data class ComposeText(val bounds: IntRect, val text: String)
