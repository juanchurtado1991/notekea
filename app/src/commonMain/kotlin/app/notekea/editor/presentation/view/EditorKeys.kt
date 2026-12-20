package app.notekea.editor.presentation.view

import androidx.compose.foundation.text.input.delete
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.ShortcutModifier
import app.notekea.core.presentation.platform.matches
import app.notekea.editor.domain.ListAction
import app.notekea.editor.domain.ListEditing
import app.notekea.editor.presentation.markdown.LineOpening
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.toolbar.FormatActions

/**
 * The keys pressed in the text that the editor handles itself: the formatting shortcuts and the list keys, sent as
 * intents, and the keys that leave the blocks the text field shows: at the window's edges an arrow stops and
 * Backspace deletes nothing, so those keys move the cursor, or delete, across the edge here.
 */
internal class EditorKeys(
    private val page: EditorPageState,
    private val platformConventions: PlatformConventions,
    private val formats: FormatActions,
    private val onIntent: (EditorIntent) -> Unit
) {
    private val listEditing = ListEditing()

    private val cardKeys = CardKeys(page = page, onIntent = onIntent)

    private val cellKeys = CellKeys(page = page, onIntent = onIntent)

    private val markKeys = MarkKeys(page = page)

    private val isMac = platformConventions.primaryModifier == ShortcutModifier.COMMAND

    /** False for the text field to handle the key. */
    fun onKey(event: KeyEvent): Boolean {
        val isHandled =
            cardKeys.onKey(event = event) ||
                cellKeys.onKey(event = event) ||
                markKeys.onKey(event = event)

        if (isHandled) return true

        val intent = formatShortcut(event = event)
            ?: completionKey(event = event)
            ?: listKey(event = event)

        if (intent != null) {
            onIntent(intent)
            return true
        }

        if (event.type != KeyEventType.KeyDown) return false

        return moveAcross(event = event) || deleteAcross(event = event)
    }

    /** The toolbar action of a formatting shortcut (bold, italic, links), or null for any other key. */
    private fun formatShortcut(event: KeyEvent): EditorIntent? = when {
        platformConventions.boldShortcut.matches(event = event) ->
            EditorIntent.OnFormat(action = formats.bold)

        platformConventions.italicShortcut.matches(event = event) ->
            EditorIntent.OnFormat(action = formats.italic)

        platformConventions.noteLinkShortcut.matches(event = event) ->
            EditorIntent.OnNoteLinkRequest

        platformConventions.webLinkShortcut.matches(event = event) ->
            EditorIntent.OnPieceAdd(content = FormatActions.NEW_WEB_LINK)

        // A copied image is attached; copied text is pasted by the editor too, so both behave the same.
        platformConventions.pasteShortcut.matches(event = event) -> EditorIntent.OnPaste

        else -> null
    }

    /** Enter at the end of a line that starts code, a table or a video: the element takes its place. */
    private fun completionKey(event: KeyEvent): EditorIntent? {
        val isEnter = event.type == KeyEventType.KeyDown &&
            (event.key == Key.Enter || event.key == Key.NumPadEnter)

        val isAlone =
            !event.isShiftPressed &&
                !event.isCtrlPressed &&
                !event.isAltPressed &&
                !event.isMetaPressed

        val completion = if (isEnter && isAlone) page.lineCompletion() else null
        return completion?.let { EditorIntent.OnLineComplete }
    }

    /**
     * Enter, Tab, Shift+Tab or Backspace where they edit a list (`ListEditing`); null where the key types as usual, so
     * the text field handles it.
     */
    private fun listKey(event: KeyEvent): EditorIntent? {
        val isIgnored =
            event.type != KeyEventType.KeyDown ||
                event.isCtrlPressed ||
                event.isMetaPressed ||
                event.isAltPressed

        if (isIgnored) return null

        val action = when (event.key) {
            Key.Enter, Key.NumPadEnter -> ListAction.NEW_ITEM.takeUnless { event.isShiftPressed }
            Key.Tab -> if (event.isShiftPressed) ListAction.OUTDENT else ListAction.INDENT
            Key.Backspace -> ListAction.REMOVE_MARKER.takeUnless { event.isShiftPressed }
            else -> null
        } ?: return null

        val selection = page.buffer.selection

        val edit = listEditing.edit(
            text = page.buffer.text.toString(),
            selectionStart = selection.start,
            selectionEnd = selection.end,
            action = action
        )

        return edit?.let { EditorIntent.OnListKey(action = action) }
    }

    /** Select all, and the keys that move the cursor out of the shown blocks; Shift selects up to there. */
    private fun moveAcross(event: KeyEvent): Boolean {
        val buffer = page.buffer
        val isMod = if (isMac) event.isMetaPressed else event.isCtrlPressed

        if (isMod && event.key == Key.A) {
            buffer.edit { selection = TextRange(start = 0, end = length) }
            return true
        }

        val target = target(event = event, isMod = isMod) ?: return false

        buffer.edit {
            selection = TextRange(
                start = if (event.isShiftPressed) selection.start else target,
                end = target
            )
        }

        return true
    }

    /** Where the cursor goes when the key takes it out of the shown blocks; null when it stays in them. */
    private fun target(event: KeyEvent, isMod: Boolean): Int? {
        val selection = page.buffer.selection
        val length = page.buffer.text.length
        val shown = page.mode.range
        val place = page.shown.toShown(offset = selection.end)
        val isAtStart = place == 0
        val isAtEnd = place == page.shown.text.length

        val before = (shown.min - 1).takeIf { it >= 0 }

        val after = (shown.max + 1).takeIf { it <= length }

        val isPlain =
            !event.isCtrlPressed &&
                !event.isAltPressed &&
                !event.isMetaPressed

        val key = event.key

        return when {
            isMod && (key == Key.MoveHome || (isMac && key == Key.DirectionUp)) -> 0

            isMod && (key == Key.MoveEnd || (isMac && key == Key.DirectionDown)) -> length

            // Without Shift, an arrow first puts the cursor at the selection's end: the field does that.
            !selection.collapsed && !event.isShiftPressed -> null

            key == Key.DirectionLeft &&
                !event.isMetaPressed &&
                isAtStart -> before

            key == Key.DirectionRight &&
                !event.isMetaPressed &&
                isAtEnd -> after

            isPlain &&
                key == Key.DirectionUp &&
                isOnLine(isLast = false) -> before

            isPlain &&
                key == Key.DirectionDown &&
                isOnLine(isLast = true) -> after

            else -> null
        }
    }

    /** Whether the cursor is on the first line the field shows, or on the last one. */
    private fun isOnLine(isLast: Boolean): Boolean {
        val layout = page.currentLayout() ?: return false

        val line =
            layout.getLineForOffset(offset = page.shown.toShown(offset = page.buffer.selection.end))

        return line == if (isLast) layout.lineCount - 1 else 0
    }

    /** Backspace at the start of the shown blocks and Delete at their end remove the line break across the edge. */
    private fun deleteAcross(event: KeyEvent): Boolean {
        val selection = page.buffer.selection
        val shown = page.mode.range
        val place = page.shown.toShown(offset = selection.end)

        val isPlain =
            !event.isCtrlPressed &&
                !event.isAltPressed &&
                !event.isMetaPressed

        val start = when {
            !selection.collapsed || !isPlain -> null
            event.key == Key.Backspace && place == 0 -> shown.min - 1
            event.key == Key.Delete && place == page.shown.text.length -> shown.max
            else -> null
        }

        if (start == null ||
            start < 0 ||
            start >= page.buffer.text.length
        ) {
            return false
        }

        if (selectsCard(start = start)) return true

        page.buffer.edit {
            delete(
                start = start,
                end = start + 1 + openingAfter(start = start)
            )

            this.selection = TextRange(index = start)
        }

        return true
    }

    /**
     * Text is not joined to a card: deleting the line break at [start], between them, selects the card instead. An
     * empty line beside a card does go, and the cursor is then on the card.
     */
    private fun selectsCard(start: Int): Boolean {
        val text = page.buffer.text
        val cursor = page.buffer.selection.end
        val isLineEmpty = text.lineStartAt(index = cursor) == text.lineEndAt(index = cursor)
        val other = if (start < cursor) start - 1 else start + 1
        val card = page.cardAt(offset = other)?.takeUnless { isLineEmpty } ?: return false
        page.buffer.edit { selection = TextRange(start = card.start, end = card.end) }
        return true
    }

    /** How long the marks are of the line that starts after [start], when it joins the end of one with text. */
    private fun openingAfter(start: Int): Int {
        val text = page.buffer.text
        val isAfterText = start > text.lineStartAt(index = start)

        val line = text.substring(
            startIndex = start + 1,
            endIndex = text.lineEndAt(index = start + 1)
        )

        val opening = LineOpening.of(line = line, isCode = false, isInQuote = false)
        return opening?.length?.takeIf { isAfterText } ?: 0
    }
}
