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

fun ImageComposeScene.nodes(): List<SemanticsNode> = semanticsOwners.flatMap {
    it.getAllSemanticsNodes(false)
}

fun ImageComposeScene.texts(): List<String> = nodes().mapNotNull { node ->
    node
        .config
        .getOrNull(SemanticsProperties.Text)
        ?.joinToString { it.text }
}

fun ImageComposeScene.descriptions(): List<String> = nodes().flatMap { node ->
    node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
}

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

fun ImageComposeScene.clickDescription(description: String, frames: () -> Unit) = clickNode(0, frames) { node ->
    node
        .config
        .getOrNull(SemanticsProperties.ContentDescription)
        ?.contains(element = description) == true
}

fun ImageComposeScene.click(position: Offset, frames: () -> Unit) {
    sendPointerEvent(PointerEventType.Move, position)
    sendPointerEvent(PointerEventType.Press, position)
    sendPointerEvent(PointerEventType.Release, position)
    frames()
}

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
