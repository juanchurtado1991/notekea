package app.notekea.autotest

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction

internal fun SemanticsNodeInteraction.top(): Float = fetchSemanticsNode().boundsInRoot.top

internal fun SemanticsNodeInteraction.left(): Float = fetchSemanticsNode().boundsInRoot.left

internal fun SemanticsNodeInteraction.editableText(): String = fetchSemanticsNode()
    .config[SemanticsProperties.EditableText]
    .text
