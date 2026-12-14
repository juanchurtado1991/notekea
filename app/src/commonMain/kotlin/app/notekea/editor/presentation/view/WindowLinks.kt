package app.notekea.editor.presentation.view

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.reading.ReadLink

/**
 * A click on a wiki link the text field draws as a link (its marks hidden, away from the cursor's line) opens its note,
 * as it does in the blocks drawn around the field; the cursor does not move there. Shift+click still selects, and a
 * link written out on the cursor's line is edited like the rest of it (the developer's smoke of 2026-12-14: the links
 * of the list the cursor was under did nothing).
 */
internal fun Modifier.linkClicks(
    page: EditorPageState,
    onIntent: (EditorIntent) -> Unit
): Modifier = pointerInput(page, onIntent) {
    awaitEachGesture {
        val down = awaitFirstDown(pass = PointerEventPass.Initial)
        val event = currentEvent
        if (!event.buttons.isPrimaryPressed || event.keyboardModifiers.isShiftPressed) return@awaitEachGesture

        val target = page.linkAt(position = down.position) ?: return@awaitEachGesture
        down.consume()

        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial) ?: return@awaitEachGesture
        up.consume()

        onIntent(EditorIntent.OnLinkClick(link = ReadLink.Note(target = target, kind = LinkKind.WIKI)))
    }
}

// The link under [position], in the field, on its text: past a line's end there is none.
private fun EditorPageState.linkAt(position: Offset): String? {
    val layout = currentLayout() ?: return null
    val offset = layout.getOffsetForPosition(position = position)
    val line = layout.getLineForVerticalPosition(vertical = position.y)
    val isOnText = position.x <= layout.getLineRight(lineIndex = line)

    return shown.linkAt(offset = offset).takeIf { isOnText }
}
