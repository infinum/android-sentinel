package com.infinum.sentinel.ui.annotations.overlay

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InspectableValue
import androidx.compose.ui.tooling.data.Group
import androidx.compose.ui.tooling.data.UiToolingDataApi

/**
 * Adapts a Compose tooling [Group] to [TargetNode].
 *
 * A group is annotatable when it has both a name and a source location, that is, it is a
 * composable the developer wrote rather than an anonymous framework group.
 *
 * [Group.box] and the semantics [texts] are in window coordinates. [windowOffsetX] and
 * [windowOffsetY] are the window's position on screen, which [bounds] adds so the node is in
 * screen coordinates like the tap point and every other [TargetNode]. In split-screen or a
 * freeform window the offset is not zero.
 */
@OptIn(UiToolingDataApi::class)
internal class ComposeTargetNode(
    val group: Group,
    override val parent: TargetNode?,
    private val texts: List<ComposeText> = emptyList(),
    private val windowOffsetX: Int = 0,
    private val windowOffsetY: Int = 0,
) : TargetNode {
    override val type: String = group.name.orEmpty()

    override val viewId: String? = null

    /**
     * Only an emitted layout node carries modifiers, and a named composable is a call group with
     * none. So the tag is this node's own, or the tag of the layout node it emits (a descendant
     * with the same bounds), or else the nearest tag on an ancestor node.
     */
    override val testTag: String? = emittedTagOf(group, group.box) ?: parent?.testTag

    override val sourceLocation: String? =
        ComposeSupport.formatSourceLocation(group.location?.sourceFile, group.location?.lineNumber ?: -1)

    /**
     * The first displayed text inside this group, from semantics. It is never read from
     * [Group.data], because that slot data can hold remembered secrets.
     */
    override val text: String? =
        texts.firstOrNull { it.bounds.isInside(group.box) }?.text

    override val bounds: Bounds =
        Bounds(
            group.box.left + windowOffsetX,
            group.box.top + windowOffsetY,
            group.box.right + windowOffsetX,
            group.box.bottom + windowOffsetY,
        )

    override val annotatable: Boolean = type.isNotEmpty() && sourceLocation != null

    override val children: List<TargetNode> =
        group.children.filter { !it.box.isEmpty() }.map { ComposeTargetNode(it, this, texts, windowOffsetX, windowOffsetY) }

    private companion object {
        private val TEST_TAG_REGEX = Regex("""testTag=([A-Za-z0-9_\-.]+)""")

        /**
         * Compose 1.12 reads the tag from the element's inspector properties, because its
         * `toString()` no longer includes the tag. Older versions print `testTag=<tag>`.
         */
        private fun testTagOf(modifier: Modifier): String? {
            val inspectable = modifier as? InspectableValue
            if (inspectable?.nameFallback == TEST_TAG) {
                return inspectable.valueOverride as? String
                    ?: inspectable.inspectableElements.firstOrNull { it.name == "tag" }?.value as? String
            }
            return TEST_TAG_REGEX.find(modifier.toString())?.groupValues?.get(1)
        }

        private const val TEST_TAG = "testTag"

        /**
         * The tag of [group], or of a descendant that fills the same [box]. A child with other
         * bounds is a different element, so its tag does not identify [group].
         */
        private fun emittedTagOf(group: Group, box: androidx.compose.ui.unit.IntRect): String? =
            group.modifierInfo.firstNotNullOfOrNull { testTagOf(it.modifier) }
                ?: group.children
                    .filter { !box.isEmpty() && it.box == box }
                    .firstNotNullOfOrNull { emittedTagOf(it, box) }

        private fun androidx.compose.ui.unit.IntRect.isEmpty(): Boolean = width <= 0 || height <= 0

        private fun androidx.compose.ui.unit.IntRect.isInside(other: androidx.compose.ui.unit.IntRect): Boolean =
            !isEmpty() && intersect(other) == this
    }
}
