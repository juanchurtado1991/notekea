package app.notekea.editor.presentation.view

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.lineEndAt
import app.notekea.core.domain.lineStartAt
import app.notekea.editor.domain.LineCompletion
import app.notekea.editor.domain.NoteBlocks
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.domain.TableCell
import app.notekea.editor.domain.TableText
import app.notekea.editor.presentation.markdown.MarkdownOutputTransformation
import app.notekea.editor.presentation.markdown.ShownMarks
import app.notekea.editor.presentation.markdown.ShownText
import app.notekea.editor.presentation.markdown.ShownTextBuilder
import app.notekea.editor.presentation.toolbar.ActiveFormats
import app.notekea.editor.presentation.toolbar.ToolbarFormat

/**
 * What the pieces of the editor's page share: the note's text ([buffer]) cut into the list's [items], the list, and
 * the text field over the cursor's blocks, with its layout and its place, which clicks, keys and drags need to move
 * the cursor from one block to another. In a block that is one table the field is over one [cell] only.
 */
@Stable
internal class EditorPageState(
    val buffer: TextFieldState,
    val listState: LazyListState,
    val focusRequester: FocusRequester,
    private val isSource: () -> Boolean,
    private val isDeck: () -> Boolean = { false }
) {
    private val shownTexts = ShownTextBuilder()
    private val formats = ActiveFormats()

    /** The line last typed in, by its start and its text: while the cursor is in it, it is not yet an element. */
    var typedLine: IndexedValue<String>? by mutableStateOf(value = null)

    /** Where the line being written starts; null once the cursor leaves it, or it changes in another way. */
    val writtenAt: Int? by derivedStateOf {
        typedLine?.index?.takeIf {
            typedLine == lineAtCursor()
        }
    }

    private val blocks by derivedStateOf {
        NoteBlocks.of(text = buffer.text, isDeck = isDeck(), written = writtenAt)
    }

    val items: BlockItems by derivedStateOf {
        val selection = buffer.selection

        val window = when {
            // Source shows the whole note as written, in the text field.
            isSource() -> 0 until blocks.size

            else -> blocks.window(selectionMin = selection.min, selectionMax = selection.max)
        }

        BlockItems(blocks = blocks, window = window)
    }

    /** The cursor's block if it is one table and nothing else, to edit by cells; never in Source. */
    private val blockTable: TableText? by derivedStateOf {
        val window = items.window
        val block = window.first

        if (isSource() || block != window.last) return@derivedStateOf null

        TableText.of(
            text = items.textOf(text = buffer.text, block = block),
            offset = items.blocks.start(index = block)
        )
    }

    /** The cursor's block if it is always drawn, as a card; never in Source, nor with several blocks selected. */
    private val blockCard: NoteCard? by derivedStateOf {
        val window = items.window
        val block = window.first
        if (isSource() || block != window.last) return@derivedStateOf null
        cardOf(block = block)
    }

    /**
     * Where the field starts while the cursor is under its block's text, past the blank line that ends it: the block
     * is then drawn as it reads, and what is typed goes under it. Null in a window of several blocks and in Source.
     */
    val underStart: Int? by derivedStateOf {
        val window = items.window
        val shown = items.shown
        val text = buffer.text
        val blanks = (shown.min until shown.max).reversed().takeWhile { text[it].isWhitespace() }
        val textEnd = shown.max - blanks.size
        // The line under a card is already outside it.
        val gap = if (blockCard == null) UNDER_GAP else 1
        val under = textEnd + gap

        val isUnder =
            !isSource() &&
                window.first == window.last &&
                textEnd > shown.min &&
                under <= shown.max &&
                (textEnd until under).all { text[it] == NEW_LINE_CHAR } &&
                buffer.selection.min >= under

        under.takeIf { isUnder }
    }

    /** The card the selection is in, selected whole: it is drawn, and the field only hears its keys. */
    val card: NoteCard? by derivedStateOf {
        blockCard?.takeIf { underStart == null }
    }

    /** Whether the cursor's block is drawn: selected as a card, or with the field over one of its cells or under it. */
    val isBlockDrawn: Boolean get() =
        cell != null ||
            underStart != null ||
            card != null

    /** The table's cell the text field is over: the cursor's, while the selection stays inside one cell. */
    val cell: TableCell? by derivedStateOf {
        val selection = buffer.selection

        blockTable
            ?.takeIf { underStart == null }
            ?.cellAt(offset = selection.start)
            ?.takeIf {
                selection.collapsed || (selection.min >= it.start && selection.max <= it.end)
            }
    }

    /** The table whose [cell] the field is over; null where the cursor is not in a cell. */
    val table: TableText? by derivedStateOf {
        blockTable?.takeIf { cell != null }
    }

    /** The part of the note the text field shows: the cursor's blocks, or its [cell], or what is under its block. */
    val fieldRange: TextRange by derivedStateOf {
        val cell = cell
        val after = underStart
        val card = card

        when {
            cell != null -> TextRange(start = cell.start, end = cell.end)
            after != null -> TextRange(start = after, end = items.shown.max)
            card != null -> TextRange(start = card.start, end = card.end)
            else -> items.shown
        }
    }

    /** Whether the text field has the keyboard. */
    var hasFocus: Boolean by mutableStateOf(value = false)

    /** The toolbar's formats the cursor is in, which mark their buttons; none while the text has no keyboard. */
    val activeFormats: Set<ToolbarFormat> by derivedStateOf {
        if (hasFocus) {
            formats.at(text = buffer.text, cursor = buffer.selection.start)
        } else {
            emptySet()
        }
    }

    /** What the text field shows of the note: its window, without the Markdown marks except in Source. */
    val shown: ShownText by derivedStateOf {
        val marks = when {
            isSource() || card != null -> ShownMarks.WRITTEN
            cell != null -> ShownMarks.HIDDEN_IN_CELL
            else -> ShownMarks.HIDDEN
        }

        shownTexts.of(note = buffer.text, window = fieldRange, marks = marks)
    }

    /** The text field's layout, set while the field is on the page. */
    var layout: () -> TextLayoutResult? by mutableStateOf(value = { null })

    /** A click waiting for the text field to show the block it was made on. */
    var placement: Placement? by mutableStateOf(value = null)
        private set

    /** The height of the toolbar stuck at the top of the list, set when it is laid out; read only while scrolling. */
    var toolbarHeight: Float = 0f

    var fieldPlace: LayoutCoordinates? = null
    var listPlace: LayoutCoordinates? = null

    /** Where the text is, inside the field: further in when all of it is a quote, drawn with its margins. */
    var textPlace: LayoutCoordinates? = null

    /** How far the text is from the field's corner. */
    val textInset: Offset
        get() {
            val field = fieldPlace?.takeIf { it.isAttached } ?: return Offset.Zero
            val text = textPlace?.takeIf { it.isAttached } ?: return Offset.Zero
            return field.localPositionOf(sourceCoordinates = text, relativeToSource = Offset.Zero)
        }

    /** The field's layout if it is the one of the text shown now: right after the window moves it is the old one. */
    fun currentLayout(): TextLayoutResult? {
        val text = shown.text

        return layout()?.takeIf {
            it.layoutInput.text.text.trimEnd(MarkdownOutputTransformation.UNSEEN) == text
        }
    }

    /**
     * Puts the cursor in [block], drawn until now, at the [position] clicked in its text, which was drawn [drawnHeight]
     * tall; [isExtending] (Shift) selects from where the cursor was. The cursor goes to the block's start first, so
     * the text field shows it, and to the place clicked once the field has laid the block out ([place]).
     */
    fun click(block: Int, position: Offset, drawnHeight: Float, isExtending: Boolean) {
        val start = items.blocks.start(index = block)

        val text = items.textOf(text = buffer.text, block = block)

        wait(
            placement = Placement(
                reference = start,
                position = position,
                anchor = buffer.selection.start.takeIf { isExtending },
                drawnHeight = drawnHeight,
                textLength = text.trimEnd().length
            )
        )
    }

    /** Puts the cursor in the cell at [row] and [column] of the table that [block] is, [x] into the cell's text. */
    fun clickCell(block: Int, row: Int, column: Int, x: Float) {
        val table = TableText.of(
            text = items.textOf(text = buffer.text, block = block),
            offset = items.blocks.start(index = block)
        )

        val cell = table?.cell(row = row, column = column) ?: return

        wait(
            placement = Placement(
                reference = cell.start,
                position = Offset(x = x, y = 0f),
                anchor = null
            )
        )
    }

    /**
     * Where the cursor goes when it is alone in a [cell]'s row but outside its text (in the pipes or the spaces
     * around it, where an arrow, an undo or a click on the table's edge left it); null when it is in place.
     */
    fun strayCursor(): Int? {
        val cell = cell ?: return null
        val selection = buffer.selection

        return selection
            .start
            .coerceIn(minimumValue = cell.start, maximumValue = cell.end)
            .takeIf {
                selection.collapsed && it != selection.start
            }
    }

    /** The selection of the whole [card], when it is only part of it; null when it is in place. */
    fun strayCardSelection(): TextRange? {
        val card = card ?: return null
        val selection = buffer.selection
        val isWhole = selection.min == card.start && selection.max == card.end
        return TextRange(start = card.start, end = card.end).takeUnless { isWhole }
    }

    /** The card that the character at [offset] is of. */
    fun cardAt(offset: Int): NoteCard? {
        val hasCards = !isSource() && offset in buffer.text.indices
        if (!hasCards) return null
        val block = items.blocks.at(offset = offset)

        return cardOf(block = block)?.takeIf {
            offset in it.range
        }
    }

    private fun cardOf(block: Int): NoteCard? {
        val start = items.blocks.start(index = block)

        return NoteCard.of(
            text = items.textOf(text = buffer.text, block = block),
            start = start,
            isDeck = isDeck() && start != writtenAt
        )
    }

    /** The line the cursor is alone in, by its start; null while something is selected. */
    fun lineAtCursor(): IndexedValue<String>? {
        val selection = buffer.selection
        if (!selection.collapsed) return null
        val start = buffer.text.lineStartAt(index = selection.end)
        val end = buffer.text.lineEndAt(index = selection.end)

        return IndexedValue(
            index = start,
            value = buffer.text.substring(startIndex = start, endIndex = end)
        )
    }

    /** What Enter makes of the cursor's line, outside Source; null when it only breaks it. */
    fun lineCompletion(): LineCompletion? {
        val isWritten =
            !isSource() &&
                !isBlockDrawn &&
                buffer.selection.collapsed

        if (!isWritten) return null
        return LineCompletion.of(text = buffer.text, cursor = buffer.selection.end)
    }

    /** A click in the room below the note's last line puts the cursor at the note's end, on a line of its own. */
    fun clickAfterEnd() {
        val isAfterCard = cardAt(offset = buffer.text.length - 1) != null
        if (isAfterCard) buffer.edit { append(NEW_LINE_CHAR) }

        wait(
            placement = Placement(
                reference = buffer.text.length,
                position = Offset(x = Float.MAX_VALUE, y = 0f),
                anchor = null
            )
        )
    }

    private fun wait(placement: Placement) {
        buffer.edit {
            selection = TextRange(
                start = placement.anchor ?: placement.reference,
                end = placement.reference
            )
        }

        this.placement = placement
    }

    /**
     * How far below the top of its list [item] the character at [offset] is: only the text field knows, of its text.
     */
    fun topIn(item: Int, offset: Int): Float {
        val layout = currentLayout()?.takeIf {
            !isBlockDrawn && items.isWindow(item = item)
        } ?: return 0f

        return textInset.y + layout.getLineTop(
            lineIndex = layout.getLineForOffset(offset = shown.toShown(offset = offset))
        )
    }

    /** Ends the [placement] waiting, with the field's [layout] of the clicked block: the cursor goes where it was. */
    fun place(waiting: Placement, layout: TextLayoutResult) {
        val shown = shown
        val reference = shown.toShown(offset = waiting.reference)

        val last = shown
            .toShown(offset = waiting.reference + waiting.textLength - 1)
            .coerceAtLeast(minimumValue = reference)

        val top = layout.getLineTop(lineIndex = layout.getLineForOffset(offset = reference))
        val bottom = layout.getLineBottom(lineIndex = layout.getLineForOffset(offset = last))
        val inset = textInset

        val position = Offset(
            x = waiting.position.x - inset.x,
            y = top + waiting.yIn(
                fieldHeight = bottom - top,
                inset = inset.y
            )
        )

        val offset = shown.toNote(offset = layout.getOffsetForPosition(position = position))

        buffer.edit {
            selection = TextRange(
                start = waiting.anchor ?: offset,
                end = offset
            )
        }

        placement = null
    }

    /**
     * A click on a drawn block: [position] is where, from the line of [reference]; [anchor] is kept with Shift. The
     * block's text, [textLength] characters, was drawn [drawnHeight] tall (zero when nothing was drawn).
     */
    data class Placement(
        val reference: Int,
        val position: Offset,
        val anchor: Int?,
        val drawnHeight: Float = 0f,
        val textLength: Int = 0
    ) {
        /**
         * How far down the click is in the text field, which shows the same text [fieldHeight] tall: a list is drawn
         * looser than the field writes it, so the click keeps its share of the text's height, not its distance. Both
         * leave [inset] above and below their text.
         */
        fun yIn(fieldHeight: Float, inset: Float = 0f): Float {
            val y = position.y - inset
            val textHeight = drawnHeight - 2 * inset

            return when {
                textHeight <= 0f -> y
                y < textHeight -> y / textHeight * fieldHeight
                else -> fieldHeight + y - textHeight
            }
        }
    }

    companion object {
        /** The items the list has before the first block's: the toolbar and the header. */
        const val LEADING_ITEMS = 2

        /** The line break that ends a block's text and the blank line after it. */
        private const val UNDER_GAP = 2
        const val WINDOW_KEY = "window"
    }
}
