package app.notekea.core.presentation

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerButtons
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull

/** Every node of the scene, unmerged, as a screen reader would list them. */
fun ImageComposeScene.nodes(): List<SemanticsNode> = semanticsOwners.flatMap {
    it.getAllSemanticsNodes(false)
}

fun ImageComposeScene.texts(): List<String> = nodes().mapNotNull { node ->
    node
        .config
        .getOrNull(SemanticsProperties.Text)
        ?.joinToString { it.text }
}

/** The content descriptions the scene names (icons, dots). */
fun ImageComposeScene.descriptions(): List<String> = nodes().flatMap { node ->
    node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

/**
 * Moves the pointer onto the middle of the node showing [text] (the [occurrence]-th one, from 0, when several show it),
 * presses and releases it, then renders [frames].
 */
fun ImageComposeScene.clickText(
    text: String,
    occurrence: Int = 0,
    frames: () -> Unit
) = clickNode(occurrence, frames) { node ->
    node
        .config
        .getOrNull(SemanticsProperties.Text)
        .orEmpty()
        .any { it.text == text }
}

/** Moves the pointer onto the node showing [text], presses and releases the right button, then renders [frames]. */
fun ImageComposeScene.rightClickText(text: String, frames: () -> Unit) {
    val center = nodes()
        .first { node ->
            node
                .config
                .getOrNull(SemanticsProperties.Text)
                .orEmpty()
                .any { it.text == text }
        }.boundsInRoot
        .center

    val pressed = PointerButtons(isSecondaryPressed = true)

    sendPointerEvent(PointerEventType.Move, center)

    sendPointerEvent(
        PointerEventType.Press,
        center,
        buttons = pressed,
        button = PointerButton.Secondary
    )

    frames()

    sendPointerEvent(
        PointerEventType.Release,
        center,
        button = PointerButton.Secondary
    )

    frames()
}

/** As [clickText], on the node named [description] (an icon button). */
fun ImageComposeScene.clickDescription(
    description: String,
    frames: () -> Unit
) = clickNode(0, frames) { node ->
    node
        .config
        .getOrNull(SemanticsProperties.ContentDescription)
        ?.contains(element = description) == true
}

/** Moves the pointer to [position], presses and releases it, then renders [frames]. */
fun ImageComposeScene.click(position: Offset, frames: () -> Unit) {
    sendPointerEvent(PointerEventType.Move, position)
    sendPointerEvent(PointerEventType.Press, position)
    sendPointerEvent(PointerEventType.Release, position)
    frames()
}

/** Drags with the main button in [steps] equal moves, rendering [frames] after each and after letting go. */
fun ImageComposeScene.drag(
    from: Offset,
    to: Offset,
    steps: Int,
    frames: () -> Unit
) {
    val pressed = PointerButtons(isPrimaryPressed = true)

    sendPointerEvent(PointerEventType.Move, from)

    sendPointerEvent(
        PointerEventType.Press,
        from,
        buttons = pressed,
        button = PointerButton.Primary
    )

    (1..steps).forEach { step ->
        sendPointerEvent(
            PointerEventType.Move,
            from + (to - from) * (step.toFloat() / steps),
            buttons = pressed
        )

        frames()
    }

    sendPointerEvent(
        PointerEventType.Release,
        to,
        buttons = PointerButtons(),
        button = PointerButton.Primary
    )

    frames()
}

private fun ImageComposeScene.clickNode(
    occurrence: Int,
    frames: () -> Unit,
    isTarget: (SemanticsNode) -> Boolean
) {
    val center = nodes().filter(predicate = isTarget)[occurrence].boundsInRoot.center
    click(center, frames)
}
