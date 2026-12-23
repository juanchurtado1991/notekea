package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.lineEndAt
import app.notekea.core.notes.domain.TextEdit
import app.notekea.core.notes.domain.tasks.TaskFinder
import app.notekea.core.notes.domain.tasks.TaskMarker
import app.notekea.editor.domain.FormatAction
import app.notekea.editor.domain.MarkdownBlocks
import app.notekea.editor.domain.MarkdownFormatter
import app.notekea.editor.domain.NoteBlocks
import app.notekea.editor.domain.NoteCard
import app.notekea.editor.domain.TableAction
import app.notekea.editor.domain.TableEditing
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.PickerPurpose

/**
 * Edits the editor makes to the text itself, each one undoable edit saved like typing: tasks, toolbar formats, list
 * keys, table changes, and the places kept while a picker has the keyboard or a file is on its way.
 */
internal class EditorTextEdits(private val host: EditorHost) {
    private val taskFinder = TaskFinder()
    private val markdownFormatter = MarkdownFormatter()
    private val tableEditing = TableEditing()

    private val blocks = MarkdownBlocks()

    // The selection when a picker took the keyboard, which clears it in the text field: what is chosen formats it,
    // and closing the picker puts it back.
    private var pickerPlace: KeptPlace? = null

    // The places slow work was asked for, moved along with the text while it runs.
    private val workPlaces = mutableListOf<KeptPlace>()

    /** The text is now [text]: every kept place moves with it. */
    fun follow(text: String) {
        pickerPlace?.follow(text)
        workPlaces.forEach { it.follow(text) }
    }

    /** Runs [work], which may take a while, with the place of [selection], kept up with the text until it ends. */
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

    /** [place] in the text as it is now; the cursor when the note was left meanwhile and opened again. */
    fun current(place: KeptPlace): KeptPlace = kept(place) ?: placeOf(TextRange(host.buffer.selection.max))

    /** [place] in the text as it is now; null when the note was left meanwhile and opened again. */
    fun kept(place: KeptPlace): KeptPlace? {
        if (place.visit != host.state.value.visit) return null
        place.follow(host.buffer.text.toString())
        return place
    }

    private fun placeOf(selection: TextRange): KeptPlace =
        KeptPlace(host.buffer.text.toString(), selection, host.state.value.visit)

    /**
     * Writes the file embed [markdown] at [place], and gives where its text ends. Where the person wrote since, it goes
     * under that block instead of inside a word, and an edit anywhere since keeps the cursor and the keyboard where
     * they are.
     */
    fun embed(markdown: String, place: KeptPlace): Int {
        val now = current(place)
        val isUntouched = now.isTextAsAsked
        val action = FormatAction.Embed(markdown)

        val edit = if (now.areLinesAsAsked) {
            val selection = outsideCard(now.selection)
            markdownFormatter.format(host.buffer.text.toString(), selection.start, selection.end, action)
        } else {
            underBlock(now.selection.end, action)
        }

        if (isUntouched) {
            apply(edit)
            host.emit(EditorEffect.FocusText)
        } else {
            applyAside(edit)
        }

        return edit.selectionEnd
    }

    private fun underBlock(offset: Int, action: FormatAction.Embed): TextEdit {
        val text = host.buffer.text.toString()
        val blocksOfText = NoteBlocks.of(text, host.state.value.isDeck)
        val block = blocksOfText.at(offset)
        val start = blocksOfText.start(block)
        val end = start + text.substring(start, blocksOfText.end(block)).trimEnd().length
        return blocks.edit(text, end, end, true, blocks.of(action))
    }

    /** Makes [edit] as one undoable edit that leaves the cursor in the text it was in. */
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

    /**
     * Checks or unchecks the task whose state is at [stateIndex] like a keystroke would, so it saves and undoes as any
     * edit; nothing when that character is no longer a task's state.
     */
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
            .taskAt(
                host.buffer.text.toString(),
                host.buffer.selection.start
            )?.let { toggle(it) }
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

    /**
     * Applies a toolbar [action] to the selection as one edit, selects what it says, and gives the keyboard back to the
     * text.
     */
    fun format(action: FormatAction) {
        if (!host.state.value.isEditable) return
        val selection = takePickerSelection()

        val edit = markdownFormatter.format(
            host.buffer.text.toString(),
            selection.start,
            selection.end,
            action
        )

        apply(edit)
        host.emit(EditorEffect.FocusText)
    }

    fun editList(edit: TextEdit) {
        if (host.state.value.isEditable) apply(edit)
    }

    /** A table changed from the cursor's cell: a row or column added or deleted, a column aligned. */
    fun editTable(action: TableAction) {
        if (!host.state.value.isEditable) return

        val edit = tableEditing.edit(
            host.buffer.text.toString(),
            host.buffer.selection.end,
            action
        ) ?: return

        apply(edit)
    }

    /** Makes [edit] as one undoable edit and selects what it says. */
    fun apply(edit: TextEdit) {
        host.buffer.edit {
            replace(edit.start, edit.end, edit.replacement)
            selection = TextRange(edit.selectionStart, edit.selectionEnd)
        }
    }

    /** The text at [range], or null when the range is empty or no longer inside the text. */
    fun textAt(range: IntRange): String? {
        val text = host.buffer.text

        val isInside =
            range.first >= 0 &&
                range.last < text.length &&
                !range.isEmpty()

        if (!isInside) return null

        return text.substring(
            range.first,
            range.last + 1
        )
    }

    /**
     * Writes [replacement] at [range] unless the text there is no longer [written]; nothing when they are equal.
     * Returns whether it was written.
     */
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

    fun selectedText(): String {
        val selection = host.buffer.selection
        return host.buffer.text.substring(selection.min, selection.max)
    }

    /**
     * A picker is opened ([effect]) and will take the keyboard: the selection is kept for its choice, and a note the
     * quick switcher picks goes where [purpose] says.
     */
    fun requestPicker(effect: EditorEffect, purpose: PickerPurpose? = null) {
        if (!host.state.value.isEditable) return
        keepSelectionForPicker()
        host.reduce { it.copy(pickerPurpose = purpose) }
        host.emit(effect)
    }

    /** Keeps the selection for a picker that takes the keyboard (the system's file picker). */
    fun keepSelectionForPicker() {
        pickerPlace = placeOf(host.buffer.selection)
    }

    /** The selection a picker found, where it is in the text now, or the current one; the picker's is used once. */
    fun takePickerSelection(): TextRange {
        val selection = pickerPlace?.let { current(it).selection } ?: host.buffer.selection
        forgetPicker()

        return outsideCard(selection)
    }

    /** What is inserted with a card selected goes on a line of its own under it, never in its place. */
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

    /** A picker closed: without a choice ([isCancelled]) the text gets its selection back; else it is dropped. */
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

    /** The selected text as the tag picker's first search, when it is a short phrase on one line. */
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
