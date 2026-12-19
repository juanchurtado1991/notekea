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
import app.notekea.editor.domain.PieceContent
import app.notekea.editor.domain.PieceText
import app.notekea.editor.presentation.markdown.MarkdownElement
import app.notekea.editor.presentation.reading.ReadLink
import app.notekea.editor.presentation.reading.ReadModeLinks

/**
 * A click on a link of the text field opens what it leads to ([onLink]), as it does in the blocks drawn around the
 * field; the cursor does not move there. Shift+click still selects, and in Source a link is text.
 */
internal fun Modifier.linkClicks(
    page: EditorPageState,
    onLink: (ReadLink) -> Unit
): Modifier = pointerInput(page) {
    // The gesture is not restarted for a new [onLink], which would lose a click between its press and its release.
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
        onLink(target)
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

// Where the link under [position], in the field, leads.
private fun EditorPageState.linkAt(
    position: Offset
): ReadLink? = elementAt(position = position)?.let {
    ReadModeLinks().linkOf(written = shown.written(element = it))
}

/** The link of the character under [position], in the field: none past a line's end or below the text. */
internal fun EditorPageState.elementAt(position: Offset): MarkdownElement? =
    elementInText(inText = position - textInset)

/** The characters of the link at [position] of the field's text that a button edits, as the field shows them. */
internal fun EditorPageState.editableLinkAt(position: Offset): IntRange? {
    val link = elementInText(inText = position) ?: return null
    val shown = shown
    val isEditable = PieceText.read(written = shown.written(element = link)) is PieceContent.Link
    if (!isEditable) return null
    return shown.toShown(offset = link.contentStart) until shown.toShown(offset = link.contentEnd)
}

private fun EditorPageState.elementInText(inText: Offset): MarkdownElement? {
    val layout = currentLayout() ?: return null
    val line = layout.getLineForVerticalPosition(vertical = inText.y)

    val isOnText =
        inText.x >= 0f &&
            inText.x <= layout.getLineRight(lineIndex = line) &&
            inText.y <= layout.getLineBottom(lineIndex = line)

    if (!isOnText) return null

    // The caret's place nearest the pointer is after the character when the pointer is on its right half.
    val caret = layout.getOffsetForPosition(position = inText)

    val caretX = layout.getHorizontalPosition(offset = caret, usePrimaryDirection = true)
    val isAfter = caret > 0 && inText.x < caretX

    val index = if (isAfter) caret - 1 else caret

    return shown.linkAt(index = index)
}
