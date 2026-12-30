package app.notekea.feature.editor.presentation.view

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
import app.notekea.feature.editor.domain.blocks.PieceContent
import app.notekea.feature.editor.domain.blocks.PieceText
import app.notekea.feature.editor.presentation.markdown.MarkdownElement
import app.notekea.feature.editor.presentation.reading.ReadLink
import app.notekea.feature.editor.presentation.reading.ReadModeLinks

internal fun Modifier.linkClicks(page: EditorPageState, onLink: (ReadLink) -> Unit): Modifier = pointerInput(page) {
    // Restarting the gesture for a new `onLink` would lose a click between press and release.
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        val event = currentEvent
        val isPlainClick = event.buttons.isPrimaryPressed && !event.keyboardModifiers.isShiftPressed
        if (!isPlainClick) return@awaitEachGesture
        val target = page.linkAt(down.position) ?: return@awaitEachGesture
        down.consume()
        val up = waitForUpOrCancellation(PointerEventPass.Initial) ?: return@awaitEachGesture

        if (page.linkAt(position = up.position) != target) return@awaitEachGesture
        up.consume()
        onLink(target)
    }
}

internal fun Modifier.linkHovers(page: EditorPageState, onOverLink: (Boolean) -> Unit): Modifier = pointerInput(page) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val position = event.changes.first().position
            val isInside = event.type != PointerEventType.Exit
            val isOver = isInside && page.linkAt(position = position) != null
            onOverLink(isOver)
        }
    }
}

internal fun Modifier.linkHand(isOverLink: Boolean): Modifier = if (isOverLink) {
    pointerHoverIcon(PointerIcon.Hand, true)
} else {
    this
}

private fun EditorPageState.linkAt(position: Offset): ReadLink? = elementAt(position)?.let {
    ReadModeLinks().linkOf(shown.written(it))
}

internal fun EditorPageState.elementAt(position: Offset): MarkdownElement? = elementInText(position - textInset)

internal fun EditorPageState.editableLinkAt(position: Offset): IntRange? {
    val link = elementInText(position) ?: return null
    val shown = shown
    val isEditable = PieceText.read(written = shown.written(link)) is PieceContent.Link
    if (!isEditable) return null
    return shown.toShown(offset = link.contentStart) until shown.toShown(link.contentEnd)
}

private fun EditorPageState.elementInText(inText: Offset): MarkdownElement? {
    val layout = currentLayout() ?: return null
    val line = layout.getLineForVerticalPosition(inText.y)

    val isOnText =
        inText.x >= 0f &&
            inText.x <= layout.getLineRight(line) &&
            inText.y <= layout.getLineBottom(line)

    if (!isOnText) return null

    val caret = layout.getOffsetForPosition(inText)

    val caretX = layout.getHorizontalPosition(caret, true)
    val isAfter = caret > 0 && inText.x < caretX

    val index = if (isAfter) caret - 1 else caret

    return shown.linkAt(index)
}
