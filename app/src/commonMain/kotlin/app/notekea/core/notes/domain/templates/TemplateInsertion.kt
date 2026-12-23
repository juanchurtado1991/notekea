package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.TextEdit
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterMerge

/**
 * The filled template replaces the selection, or the whole body when the note is empty; the cursor ends after it. Its
 * body goes in with `\n` breaks, as a [NoteDocument]'s are; its frontmatter merges into the note's, or comes with the
 * note's own line breaks when the note has none.
 */
class TemplateInsertion {
    private val frontmatterMerge = FrontmatterMerge()

    fun insert(
        note: NoteDocument,
        selectionStart: Int,
        selectionEnd: Int,
        template: NoteDocument
    ): Result {
        val isEmpty = note.body.isBlank()

        val start = if (isEmpty) {
            0
        } else {
            minOf(
                selectionStart,
                selectionEnd
            ).coerceIn(0, note.body.length)
        }

        val end = if (isEmpty) {
            note.body.length
        } else {
            maxOf(
                selectionStart,
                selectionEnd
            ).coerceIn(start, note.body.length)
        }

        val inserted = withUnixBreaks(template.body)
        val cursor = start + inserted.length

        val merged = frontmatterMerge.merge(
            note.header,
            template.header
        )

        // A note with only a byte order mark has no frontmatter either, and the merged header takes its line breaks.
        val hasNoFrontmatter = FrontmatterBlocks.of(header = note.header) == null

        val header = if (hasNoFrontmatter) {
            withLineBreaksOf(note, merged)
        } else {
            merged
        }

        return Result(
            header,
            TextEdit(
                start,
                end,
                inserted,
                cursor,
                cursor
            )
        )
    }

    private fun withLineBreaksOf(note: NoteDocument, header: String): String {
        val unix = withUnixBreaks(header)

        return if (note.usesCrLf) {
            unix.replace(
                StringPatterns.NEW_LINE,
                StringPatterns.WINDOWS_NEW_LINE
            )
        } else {
            unix
        }
    }

    private fun withUnixBreaks(text: String): String = text.replace(
        StringPatterns.WINDOWS_NEW_LINE,
        StringPatterns.NEW_LINE
    )

    data class Result(
        val header: String,
        val edit: TextEdit
    )
}
