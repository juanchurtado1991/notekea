package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.lineEndAt
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.tasks.TaskMarker
import app.notekea.core.notes.domain.text.TextEdit
import app.notekea.feature.editor.domain.blocks.MarkdownBlocks
import app.notekea.feature.editor.domain.blocks.NoteBlocks
import app.notekea.feature.editor.domain.blocks.NoteCard
import app.notekea.feature.editor.domain.editing.FormatAction
import app.notekea.feature.editor.domain.editing.MarkdownFormatter
import app.notekea.feature.editor.domain.editing.TableAction
import app.notekea.feature.editor.domain.editing.TableEditing
import app.notekea.feature.editor.presentation.markdown.MarkedText
import app.notekea.feature.editor.presentation.model.EditorEffect
import app.notekea.feature.editor.presentation.model.PickerPurpose

internal class EditorTextEdits(private val host: EditorHost) {
    private val taskFinder = TaskFinder()
    private val markdownFormatter = MarkdownFormatter()
    private val tableEditing = TableEditing()

    private val blocks = MarkdownBlocks()

    private var pickerPlace: KeptPlace? = null

    private val workPlaces = mutableListOf<KeptPlace>()

    fun follow(text: String) {
        pickerPlace?.follow(text)
        workPlaces.forEach { it.follow(text) }
    }

    fun launchAt(selection: TextRange, work: suspend (KeptPlace) -> Unit) {
        val place = placeOf(selection)
        workPlaces += place

        host.launch {
            try {
                work(place)
            } finally {
                workPlaces -= place
            }
        }
    }

    fun hold(range: IntRange): KeptPlace = placeOf(TextRange(range.first, range.last + 1)).also { workPlaces += it }

    fun release(place: KeptPlace?) {
        workPlaces -= place ?: return
    }

    /** Where what was held is now, or null when it changed or is no longer in the note. */
    fun rangeOf(place: KeptPlace?): IntRange? = place
        ?.let(::kept)
        ?.selection
        ?.takeUnless { it.collapsed }
        ?.let { it.min until it.max }

    fun current(place: KeptPlace): KeptPlace = kept(place) ?: placeOf(TextRange(host.buffer.selection.max))

    fun kept(place: KeptPlace): KeptPlace? {
        if (place.visit != host.state.value.visit) return null
        place.follow(host.buffer.text.toString())
        return place
    }

    private fun placeOf(selection: TextRange): KeptPlace =
        KeptPlace(host.buffer.text.toString(), selection, host.state.value.visit)

    fun embed(markdown: String, place: KeptPlace): Int {
        val now = current(place)
        val isUntouched = now.isTextAsAsked
        val action = FormatAction.Embed(markdown)

        val edits = if (now.areLinesAsAsked) {
            formatted(outsideCard(now.selection), action)
        } else {
            listOf(underBlock(now.selection.end, action))
        }

        if (isUntouched) {
            apply(edits)
            host.emit(EditorEffect.FocusText)
        } else {
            edits.forEach { applyAside(it) }
        }

        return edits.last().selectionEnd
    }

    private fun underBlock(offset: Int, action: FormatAction.Embed): TextEdit {
        val text = host.buffer.text.toString()
        val blocksOfText = NoteBlocks.of(text, host.state.value.isDeck)
        val block = blocksOfText.at(offset)
        val start = blocksOfText.start(block)
        val end = start + text.substring(start, blocksOfText.end(block)).trimEnd().length
        return blocks.edit(text, end, end, true, blocks.of(action))
    }

    fun applyAside(edit: TextEdit) {
        val cursor = host.buffer.selection
        val grown = edit.replacement.length - (edit.end - edit.start)

        val moved = { offset: Int ->
            when {
                offset <= edit.start -> offset
                offset >= edit.end -> offset + grown
                else -> edit.start + edit.replacement.length
            }
        }

        host.buffer.edit {
            replace(edit.start, edit.end, edit.replacement)
            selection = TextRange(moved(cursor.start), moved(cursor.end))
        }
    }

    fun toggleTask(stateIndex: Int) {
        val text = host.buffer.text.toString()
        if (stateIndex !in text.indices) return

        taskFinder
            .taskAt(text, stateIndex)
            ?.takeIf { it.stateIndex == stateIndex }
            ?.let { toggle(it) }
    }

    fun toggleTaskAtCursor() {
        if (host.state.value.notePath == null) return

        taskFinder
            .taskAt(host.buffer.text.toString(), host.buffer.selection.start)
            ?.let { toggle(it) }
    }

    private fun toggle(task: TaskMarker) {
        host.buffer.edit {
            replace(
                task.stateIndex,
                task.stateIndex + 1,
                task.toggledState.toString()
            )
        }
    }

    fun format(action: FormatAction) {
        if (!host.state.value.isEditable) return
        val selection = takePickerSelection()

        apply(formatted(selection, action))
        host.emit(EditorEffect.FocusText)
    }

    private fun formatted(selection: TextRange, action: FormatAction): List<TextEdit> {
        if (replacesSelection(action)) {
            val removal = removal(selection)
            val cursor = removal.selectionEnd
            val left = removal.on(host.buffer.text.toString())
            return listOf(removal, markdownFormatter.format(left, cursor, cursor, action))
        }

        val chosen = marked().whole(selection)
        return listOf(markdownFormatter.format(host.buffer.text.toString(), chosen.min, chosen.max, action))
    }

    private fun replacesSelection(action: FormatAction): Boolean =
        action is FormatAction.Embed || action is FormatAction.WebLink || action is FormatAction.Tag

    /** Taken out before what replaces it goes in, so no format or link is left cut. */
    fun removal(selection: TextRange): TextEdit {
        val cursor = selection.min
        val nothing = TextEdit(cursor, cursor, "", cursor, cursor)
        return if (selection.collapsed) nothing else marked().replaced(selection, "")
    }

    fun pasted(selection: TextRange, text: String): TextEdit = marked().replaced(selection, text)

    private fun marked() = MarkedText(host.buffer.text.toString(), host.state.value.isSourceMode)

    fun editList(edit: TextEdit) {
        if (host.state.value.isEditable) apply(edit)
    }

    fun editTable(action: TableAction) {
        if (!host.state.value.isEditable) return

        val edit = tableEditing.edit(
            host.buffer.text.toString(),
            host.buffer.selection.end,
            action
        ) ?: return

        apply(edit)
    }

    fun apply(edit: TextEdit) = apply(listOf(edit))

    /** Each one is made on the text the one before leaves, and one undo takes them all back. */
    fun apply(edits: List<TextEdit>) {
        host.buffer.edit {
            edits.forEach { replace(it.start, it.end, it.replacement) }
            selection = edits.last().let { TextRange(it.selectionStart, it.selectionEnd) }
        }
    }

    fun textAt(range: IntRange): String? {
        val text = host.buffer.text

        val isInside =
            range.first >= 0 &&
                range.last < text.length &&
                !range.isEmpty()

        if (!isInside) return null

        return text.substring(range.first, range.last + 1)
    }

    fun replaceIfStill(range: IntRange, written: String, replacement: String): Boolean {
        val isWritten = textAt(range = range) == written && written != replacement
        if (!isWritten) return false

        host.buffer.edit {
            replace(
                range.first,
                range.last + 1,
                replacement
            )
        }

        return true
    }

    fun selectedText(): String = marked().read(host.buffer.selection)

    fun requestPicker(effect: EditorEffect, purpose: PickerPurpose? = null) {
        if (!host.state.value.isEditable) return
        keepSelectionForPicker()
        host.reduce { it.copy(pickerPurpose = purpose) }
        host.emit(effect)
    }

    fun keepSelectionForPicker() {
        pickerPlace = placeOf(host.buffer.selection)
    }

    fun takePickerSelection(): TextRange {
        val selection = pickerPlace?.let { current(it).selection } ?: host.buffer.selection
        forgetPicker()

        return outsideCard(selection)
    }

    fun outsideCard(selection: TextRange): TextRange {
        val text = host.buffer.text
        val hasCards = !host.state.value.isSourceMode && text.isNotEmpty()
        if (!hasCards) return selection
        val blocks = NoteBlocks.of(text, host.state.value.isDeck)
        val block = blocks.at(selection.min)
        val start = blocks.start(block)
        val end = blocks.end(block)

        val card = NoteCard
            .of(
                text.substring(start, end),
                start,
                host.state.value.isDeck
            )?.takeIf { selection.max <= it.end }
            ?: return selection

        val under = card.end + 1

        val hasEmptyLine = under <= text.length && text.lineEndAt(index = under) == under

        if (!hasEmptyLine) {
            host.buffer.edit { replace(card.end, card.end, NEW_LINE) }
        }

        return TextRange(under)
    }

    fun releasePickerSelection(isCancelled: Boolean) {
        pickerPlace?.takeIf { isCancelled }?.let {
            val kept = current(it).selection
            host.buffer.edit { selection = kept }
        }

        forgetPicker()
    }

    private fun forgetPicker() {
        pickerPlace = null
        host.reduce { it.copy(pickerPurpose = null) }
    }

    fun selectedForTag(): String {
        val selected = selectedText().trim()

        return selected
            .takeIf {
                NEW_LINE_CHAR !in it && it.length <= MAX_TAG_QUERY
            }.orEmpty()
    }

    companion object {
        private const val MAX_TAG_QUERY = 40
    }
}
