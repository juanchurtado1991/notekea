package app.notekea.editor.domain

import app.notekea.core.notes.domain.TextEdit

/** What a rewrite of a note made outside the editor becomes on the unsaved text, when it can be carried. */
object CarriedEdit {
    /**
     * The change from [base] to [theirs], made again on [mine] ([base] with the person's own edits): the edit to
     * apply to [mine], or null when both reach the same part of [base], which only the person can settle.
     */
    fun of(base: String, theirs: String, mine: String): TextEdit? {
        // A rewrite of the properties alone leaves nothing to carry, however the text was edited.
        if (base == theirs) {
            return TextEdit(
                0,
                0,
                "",
                0,
                0
            )
        }

        val change = changeOf(base, theirs)

        val edit = changeOf(base, mine)

        // Changes that only touch are a clash too: a word typed right after a rewritten link would join the new link.
        val shift = when {
            change.end < edit.start -> 0
            edit.end < change.start -> mine.length - base.length
            else -> return null
        }

        val start = change.start + shift
        val end = change.end + shift

        return TextEdit(
            start,
            end,
            change.replacement,
            start + change.replacement.length,
            start + change.replacement.length
        )
    }

    /**
     * Where [offset] of [before] is in [after], carried through the one part that changed: before it, it stays; after
     * it, it moves with the text; inside it, it goes to the end of the new part.
     */
    fun offsetAfter(offset: Int, before: String, after: String): Int {
        val change = changeOf(before, after)

        return when {
            offset <= change.start -> offset
            offset >= change.end -> offset + after.length - before.length
            else -> change.start + change.replacement.length
        }
    }

    /** [before] became [after] by replacing its text from [start] until [end] with [replacement]. */
    private data class Change(
        val start: Int,
        val end: Int,
        val replacement: String
    )

    private fun changeOf(before: String, after: String): Change {
        val prefix = before.commonPrefixWith(after).length

        val suffix = before
            .substring(startIndex = prefix)
            .commonSuffixWith(after.substring(prefix))
            .length

        return Change(
            prefix,
            before.length - suffix,
            after.substring(
                prefix,
                after.length - suffix
            )
        )
    }
}
