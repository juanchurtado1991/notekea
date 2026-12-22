package app.notekea.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.domain.lineEndAt
import app.notekea.core.notes.domain.RelativePath
import app.notekea.editor.domain.TitleHeading
import app.notekea.editor.presentation.model.EditorEffect

/**
 * Where the keyboard and the cursor go in the editor: a focus request gives the keyboard to the text once its note is
 * open, each note left in this pane gets its cursor back when it opens again, an outline heading chosen is scrolled to,
 * and a mention or passage chosen elsewhere is selected once its note opens.
 */
internal class EditorFocus(
    private val host: EditorHost,
    private val textEdits: EditorTextEdits
) {
    // Where the cursor was in each note left in this pane, so going back to its tab puts it there again.
    private val selections = mutableMapOf<RelativePath, TextRange>()

    // A note whose text takes the keyboard as soon as it finishes opening; dropped if another note opens instead.
    private var pending: RelativePath? = null

    // A place of a note to select once it opens: a mention chosen in Connections, dropped if another note opens
    // instead.
    private var revealed: Pair<RelativePath, IntRange>? = null

    /** Another note ([path]) is about to open: the open one's cursor is kept, and a request for a third one dropped. */
    fun leave(path: RelativePath?) {
        if (path != pending) pending = null
        if (path != revealed?.first) revealed = null
        textEdits.releasePickerSelection(false)
        host.state.value.notePath
            ?.let { selections[it] = host.buffer.selection }
    }

    /**
     * [path] is open: its cursor comes back, or the first time goes under the heading that repeats its name, which then
     * stays hidden under the title ([TitleHeading]).
     */
    fun arrive(path: RelativePath) {
        val underTitle = TitleHeading
            .endOf(host.buffer.text, path.nameWithoutExtension)
            ?.let { TextRange(it) }

        (selections[path] ?: underTitle)?.let { kept ->
            val length = host.buffer.text.length

            host.buffer.edit {
                selection = TextRange(
                    kept.start.coerceAtMost(length),
                    kept.end.coerceAtMost(length)
                )
            }
        }
    }

    /** Called once the open note is shown: the text takes the keyboard when a request waited for it. */
    fun onShown(path: RelativePath) {
        revealed?.takeIf { it.first == path }?.let { (_, range) -> select(range) }
        if (pending == path) focusText()
    }

    /** [range] of [path]'s body is selected, so the text scrolls to it, now if the note is open or once it opens. */
    fun reveal(path: RelativePath, range: IntRange, isShownOnly: Boolean = false) {
        textEdits.releasePickerSelection(false)

        if (host.state.value.isOpen(path)) {
            select(range)
            if (!isShownOnly) focusText()
        } else {
            revealed = path to range

            // A passage only shown leaves the keyboard where it is: in the chat, to go on asking.
            pending = path.takeIf { !isShownOnly }
        }
    }

    private fun select(range: IntRange) {
        revealed = null
        val length = host.buffer.text.length
        val start = range.first.coerceAtMost(length)
        val end = (range.last + 1).coerceAtMost(length)
        host.reduce { it.copy(isRevealing = true) }
        host.buffer.edit { selection = TextRange(start, end) }
    }

    /** The text of [path] (the open note when null) takes the keyboard now if it is open, or once it opens. */
    fun request(path: RelativePath?) {
        textEdits.releasePickerSelection(false)
        val target = path ?: host.state.value.notePath ?: return
        if (host.state.value.isOpen(target)) focusText() else pending = target
    }

    /**
     * An outline heading was chosen: the editor scrolls to it and puts the cursor at the end of its line
     * and takes the keyboard, so typing goes on there.
     */
    fun revealHeading(index: Int) {
        val heading = host.state.value.outline
            .getOrNull(index) ?: return

        val text = host.buffer.text
        if (heading.offset > text.length) return
        val isEditable = host.state.value.isEditable

        if (isEditable) {
            val lineEnd = text.lineEndAt(heading.offset)
            host.buffer.edit { selection = TextRange(lineEnd) }
        }

        host.emit(EditorEffect.RevealHeading(heading))
        if (isEditable) focusText()
    }

    private fun focusText() {
        pending = null
        host.emit(EditorEffect.FocusText)
    }
}
