package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.ui.text.TextRange
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.lineEndAt
import app.notekea.feature.editor.domain.blocks.TitleHeading
import app.notekea.feature.editor.presentation.model.EditorEffect

internal class EditorFocus(private val host: EditorHost, private val textEdits: EditorTextEdits) {
    private val selections = mutableMapOf<RelativePath, TextRange>()

    private var pending: RelativePath? = null

    private var revealed: Pair<RelativePath, IntRange>? = null

    fun leave(path: RelativePath?) {
        if (path != pending) pending = null
        if (path != revealed?.first) revealed = null
        textEdits.releasePickerSelection(false)
        host.state.value.notePath
            ?.let { selections[it] = host.buffer.selection }
    }

    fun arrive(path: RelativePath) {
        val underTitle = TitleHeading
            .endOf(host.buffer.text, path.nameWithoutExtension)
            ?.let { TextRange(it) }

        (selections[path] ?: underTitle)?.let { kept ->
            val length = host.buffer.text.length

            host.buffer.edit {
                selection = TextRange(kept.start.coerceAtMost(length), kept.end.coerceAtMost(length))
            }
        }
    }

    fun onShown(path: RelativePath) {
        revealed?.takeIf { it.first == path }?.let { (_, range) -> select(range) }
        if (pending == path) focusText()
    }

    fun reveal(path: RelativePath, range: IntRange, isShownOnly: Boolean = false) {
        textEdits.releasePickerSelection(false)

        if (host.state.value.isOpen(path)) {
            select(range)
            if (!isShownOnly) focusText()
        } else {
            revealed = path to range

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

    fun request(path: RelativePath?) {
        textEdits.releasePickerSelection(false)
        val target = path ?: host.state.value.notePath ?: return
        if (host.state.value.isOpen(target)) focusText() else pending = target
    }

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
