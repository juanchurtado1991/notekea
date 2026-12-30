package app.notekea.feature.editor.domain.editing

import app.notekea.core.notes.domain.text.TextEdit

object CarriedEdit {
    fun of(base: String, theirs: String, mine: String): TextEdit? {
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

        // Changes that only touch clash too: a word typed right after a rewritten link would join it.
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

    fun offsetAfter(offset: Int, before: String, after: String): Int {
        val change = changeOf(before, after)

        return when {
            offset <= change.start -> offset
            offset >= change.end -> offset + after.length - before.length
            else -> change.start + change.replacement.length
        }
    }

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
            after.substring(prefix, after.length - suffix)
        )
    }
}
