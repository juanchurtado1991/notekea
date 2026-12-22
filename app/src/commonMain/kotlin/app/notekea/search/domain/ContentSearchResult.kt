package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteEntry

/**
 * A note found by content search. [snippet] is the first body line with a searched word or tag (shortened around the
 * match) and [ranges] its matches; a note matched only by a frontmatter tag has neither. [line] is that line's place in
 * the body.
 */
data class ContentSearchResult(
    val note: NoteEntry,
    val ranges: List<IntRange>,
    val matchCount: Int,
    val snippet: String?,
    val line: IntRange? = null
)
