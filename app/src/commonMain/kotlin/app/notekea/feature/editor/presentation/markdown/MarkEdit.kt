package app.notekea.feature.editor.presentation.markdown

import app.notekea.core.notes.domain.text.TextEdit

/** Its offsets are those of the text before the edit. */
data class MarkEdit(
    val insertAt: Int,
    val deleted: List<IntRange> = emptyList(),
    val inserted: String = "",
    val cursorAfter: Int = insertAt
) {
    fun deletes(offset: Int): Boolean = deleted.any { offset in it }

    /** The only place where the edit becomes text and cursor: the field, the other edits and the tests use it. */
    fun on(text: CharSequence): TextEdit {
        val start = minOf(insertAt, deleted.firstOrNull()?.first ?: insertAt)
        val end = maxOf(insertAt, (deleted.lastOrNull()?.last ?: -1) + 1)
        val cursor = cursorAfter - (start until cursorAfter).count(::deletes) + inserted.length
        val replacement = kept(text, start until insertAt) + inserted + kept(text, insertAt until end)

        return TextEdit(
            start,
            end,
            replacement,
            cursor,
            cursor
        )
    }

    private fun kept(text: CharSequence, range: IntRange): String =
        range.filterNot(::deletes).joinToString("") { text[it].toString() }
}
