package app.notekea.autotest

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction

/** Where the node starts from the window's top. */
internal fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

/** Where the node starts from the window's left edge. */
internal fun SemanticsNodeInteraction.left(): Float = fetchSemanticsNode().boundsInRoot.left

/** The text a field holds, as it is edited. */
internal fun SemanticsNodeInteraction.editableText(): String = fetchSemanticsNode()
    .config[SemanticsProperties.EditableText]
    .text
