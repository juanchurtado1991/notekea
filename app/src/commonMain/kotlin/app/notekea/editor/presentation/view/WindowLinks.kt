package app.notekea.editor.presentation.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink

/**
 * A click on a wiki link the text field draws as a link (its marks hidden, away from the cursor's line) opens its note,
 * as it does in the blocks drawn around the field; the cursor does not move there. Shift+click still selects, and a
 * link written out on the cursor's line is edited like the rest of it.
 */
internal fun Modifier.linkClicks(
    page: EditorPageState,
    onIntent: () -> (EditorIntent) -> Unit
): Modifier = pointerInput(page) {
    // [onIntent] gives the latest handler: the gesture is not restarted for a new one, which would lose a click
    // between its press and its release.
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        val event = currentEvent
        val isPlainClick = event.buttons.isPrimaryPressed && !event.keyboardModifiers.isShiftPressed
        if (!isPlainClick) return@awaitEachGesture

        val target = page.linkAt(position = down.position) ?: return@awaitEachGesture
        down.consume()

        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial) ?: return@awaitEachGesture

        // Let go on the same link: a drag away from it opens nothing.
        if (page.linkAt(position = up.position) != target) return@awaitEachGesture
        up.consume()

        onIntent()(
            EditorIntent.OnLinkClick(
                link = ReadLink.Note(target = target, kind = LinkKind.WIKI)
            )
        )
    }
}

/**
 * Tells [onOverLink] whether the pointer is over a link the field draws, as it moves, so the field shows a hand there
 * ([linkHand]) as a link does everywhere else.
 */
internal fun Modifier.linkHovers(
    page: EditorPageState,
    onOverLink: (Boolean) -> Unit
): Modifier = pointerInput(page) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
            val position = event.changes.first().position
            val isInside = event.type != PointerEventType.Exit
            val isOver = isInside && page.linkAt(position = position) != null
            onOverLink(isOver)
        }
    }
}

/** The hand over a link, in place of the text field's own I-beam, while [isOverLink]. */
internal fun Modifier.linkHand(isOverLink: Boolean): Modifier = if (isOverLink) {
    pointerHoverIcon(icon = PointerIcon.Hand, overrideDescendants = true)
} else {
    this
}

// The link of the character under [position], in the field: none past a line's end or below the text.
private fun EditorPageState.linkAt(position: Offset): String? {
    val layout = currentLayout() ?: return null
    val line = layout.getLineForVerticalPosition(vertical = position.y)

    val isOnText = position.x <= layout.getLineRight(lineIndex = line) &&
        position.y <= layout.getLineBottom(lineIndex = line)

    if (!isOnText) return null

    // The caret's place nearest the pointer is after the character when the pointer is on its right half.
    val caret = layout.getOffsetForPosition(position = position)

    val caretX = layout.getHorizontalPosition(offset = caret, usePrimaryDirection = true)
    val isAfter = caret > 0 && position.x < caretX

    val index = if (isAfter) caret - 1 else caret

    return shown.linkAt(index = index)
}
