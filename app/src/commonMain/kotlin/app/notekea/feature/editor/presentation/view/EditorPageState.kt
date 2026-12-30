package app.notekea.feature.editor.presentation.view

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
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.lineAt
import app.notekea.feature.editor.domain.blocks.NoteBlocks
import app.notekea.feature.editor.domain.blocks.NoteCard
import app.notekea.feature.editor.domain.editing.LineCompletion
import app.notekea.feature.editor.domain.editing.TableCell
import app.notekea.feature.editor.domain.editing.TableText
import app.notekea.feature.editor.presentation.markdown.MarkdownOutputTransformation
import app.notekea.feature.editor.presentation.markdown.ShownMarks
import app.notekea.feature.editor.presentation.markdown.ShownText
import app.notekea.feature.editor.presentation.markdown.ShownTextBuilder
import app.notekea.feature.editor.presentation.toolbar.ActiveFormats
import app.notekea.feature.editor.presentation.toolbar.ToolbarFormat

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

    var typedLine: IndexedValue<String>? by mutableStateOf(null)

    val writtenAt: Int? by derivedStateOf {
        typedLine?.index?.takeIf {
            typedLine == lineAtCursor()
        }
    }

    private val blocks by derivedStateOf {
        NoteBlocks.of(buffer.text, isDeck(), writtenAt)
    }

    val items: BlockItems by derivedStateOf {
        val selection = buffer.selection

        val window = when {
            isSource() -> 0 until blocks.size
            else -> blocks.window(selection.min, selection.max)
        }

        BlockItems(blocks, window)
    }

    private val blockTable: TableText? by derivedStateOf {
        val window = items.window
        val block = window.first

        if (isSource() || block != window.last) return@derivedStateOf null

        TableText.of(items.textOf(buffer.text, block), items.blocks.start(block))
    }

    private val blockCard: NoteCard? by derivedStateOf {
        val window = items.window
        val block = window.first
        if (isSource() || block != window.last) return@derivedStateOf null
        cardOf(block)
    }

    val mode: FieldMode by derivedStateOf {
        val shown = items.shown
        val under = underStart()
        val card = blockCard
        val cell = cellAtCursor()
        val table = blockTable

        when {
            under != null -> {
                FieldMode.Under(under, TextRange(under, shown.max))
            }

            table != null && cell != null -> {
                FieldMode.InCell(table, cell)
            }

            card != null -> {
                FieldMode.OnCard(card)
            }

            else -> {
                FieldMode.Blocks(shown)
            }
        }
    }

    val isBlockDrawn: Boolean get() = mode !is FieldMode.Blocks

    private fun underStart(): Int? {
        val window = items.window
        val shown = items.shown
        val text = buffer.text
        val blanks = (shown.min until shown.max).reversed().takeWhile { text[it].isWhitespace() }
        val textEnd = shown.max - blanks.size
        val gap = if (blockCard == null) UNDER_GAP else 1
        val under = textEnd + gap

        val isUnder =
            !isSource() &&
                window.first == window.last &&
                textEnd > shown.min &&
                under <= shown.max &&
                (textEnd until under).all { text[it] == NEW_LINE_CHAR } &&
                buffer.selection.min >= under

        return under.takeIf { isUnder }
    }

    private fun cellAtCursor(): TableCell? {
        val selection = buffer.selection

        return blockTable
            ?.cellAt(selection.start)
            ?.takeIf {
                selection.collapsed || (selection.min >= it.start && selection.max <= it.end)
            }
    }

    var hasFocus: Boolean by mutableStateOf(false)

    val activeFormats: Set<ToolbarFormat> by derivedStateOf {
        if (hasFocus) {
            formats.at(buffer.text, buffer.selection.start)
        } else {
            emptySet()
        }
    }

    val shown: ShownText by derivedStateOf {
        val mode = mode

        val marks = when {
            isSource() || mode is FieldMode.OnCard -> ShownMarks.WRITTEN
            mode is FieldMode.InCell -> ShownMarks.HIDDEN_IN_CELL
            else -> ShownMarks.HIDDEN
        }

        shownTexts.of(buffer.text, mode.range, marks)
    }

    var layout: () -> TextLayoutResult? by mutableStateOf({ null })

    var placement: Placement? by mutableStateOf(null)
        private set

    var toolbarHeight: Float = 0f

    var fieldPlace: LayoutCoordinates? = null
    var listPlace: LayoutCoordinates? = null

    var textPlace: LayoutCoordinates? = null

    val textInset: Offset
        get() {
            val field = fieldPlace?.takeIf { it.isAttached } ?: return Offset.Zero
            val text = textPlace?.takeIf { it.isAttached } ?: return Offset.Zero
            return field.localPositionOf(text, Offset.Zero)
        }

    /** Right after the window moves, the field's layout is still the old one. */
    fun currentLayout(): TextLayoutResult? {
        val text = shown.text

        return layout()?.takeIf {
            it.layoutInput.text.text
                .trimEnd(MarkdownOutputTransformation.UNSEEN) == text
        }
    }

    fun click(block: Int, position: Offset, drawnHeight: Float, isExtending: Boolean) {
        val start = items.blocks.start(block)

        val text = items.textOf(buffer.text, block)

        wait(
            Placement(
                start,
                position,
                buffer.selection.start.takeIf { isExtending },
                drawnHeight,
                text.trimEnd().length
            )
        )
    }

    fun clickCell(block: Int, row: Int, column: Int, x: Float) {
        val table = TableText.of(items.textOf(buffer.text, block), items.blocks.start(block))

        val cell = table?.cell(row, column) ?: return

        wait(
            Placement(
                cell.start,
                Offset(x, 0f),
                null
            )
        )
    }

    fun strayCursor(): Int? {
        val cell = (mode as? FieldMode.InCell)?.cell ?: return null
        val selection = buffer.selection

        return selection
            .start
            .coerceIn(minimumValue = cell.start, maximumValue = cell.end)
            .takeIf {
                selection.collapsed && it != selection.start
            }
    }

    fun strayCardSelection(): TextRange? {
        val card = (mode as? FieldMode.OnCard)?.card ?: return null
        val selection = buffer.selection
        val isWhole = selection.min == card.start && selection.max == card.end
        return TextRange(start = card.start, end = card.end).takeUnless { isWhole }
    }

    fun cardAt(offset: Int): NoteCard? {
        val hasCards = !isSource() && offset in buffer.text.indices
        if (!hasCards) return null
        val block = items.blocks.at(offset)

        return cardOf(block)?.takeIf {
            offset in it.range
        }
    }

    private fun cardOf(block: Int): NoteCard? {
        val start = items.blocks.start(block)

        return NoteCard.of(
            items.textOf(buffer.text, block),
            start,
            isDeck() && start != writtenAt
        )
    }

    fun lineAtCursor(): IndexedValue<String>? {
        val selection = buffer.selection
        return if (selection.collapsed) buffer.text.lineAt(selection.end) else null
    }

    fun lineCompletion(): LineCompletion? {
        val isWritten =
            !isSource() &&
                !isBlockDrawn &&
                buffer.selection.collapsed

        if (!isWritten) return null
        return LineCompletion.of(buffer.text, buffer.selection.end)
    }

    fun clickAfterEnd() {
        val isAfterCard = cardAt(offset = buffer.text.length - 1) != null
        if (isAfterCard) buffer.edit { append(NEW_LINE_CHAR) }

        wait(
            Placement(
                buffer.text.length,
                Offset(Float.MAX_VALUE, 0f),
                null
            )
        )
    }

    private fun wait(placement: Placement) {
        buffer.edit {
            selection = TextRange(placement.anchor ?: placement.reference, placement.reference)
        }

        this.placement = placement
    }

    fun topIn(item: Int, offset: Int): Float {
        val layout = currentLayout()?.takeIf {
            !isBlockDrawn && items.isWindow(item)
        } ?: return 0f

        return textInset.y + layout.getLineTop(layout.getLineForOffset(shown.toShown(offset)))
    }

    /** False while the field still draws an older text: its places are not this text's. */
    fun place(waiting: Placement): Boolean {
        val layout = currentLayout() ?: return false
        val shown = shown
        val reference = shown.toShown(waiting.reference)

        val last = shown
            .toShown(offset = waiting.reference + waiting.textLength - 1)
            .coerceAtLeast(reference)

        val top = layout.getLineTop(layout.getLineForOffset(reference))
        val bottom = layout.getLineBottom(layout.getLineForOffset(last))
        val inset = textInset

        val position = Offset(waiting.position.x - inset.x, top + waiting.yIn(bottom - top, inset.y))

        val offset = shown.toNote(layout.getOffsetForPosition(position))

        buffer.edit {
            selection = TextRange(waiting.anchor ?: offset, offset)
        }

        placement = null
        return true
    }

    data class Placement(
        val reference: Int,
        val position: Offset,
        val anchor: Int?,
        val drawnHeight: Float = 0f,
        val textLength: Int = 0
    ) {
        /** Drawn lists are looser than the field's text, so a click keeps its share of the height, not its distance. */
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
        const val LEADING_ITEMS = 2

        private const val UNDER_GAP = 2
        const val WINDOW_KEY = "window"
    }
}
