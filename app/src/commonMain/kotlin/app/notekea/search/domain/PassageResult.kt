package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteEntry

/**
 * A note found by meaning or keywords: its best body line ([range]), the closest [heading] above it, and a plain-text
 * [snippet] with the searched words at [ranges].
 */
data class PassageResult(
    val note: NoteEntry,
    val snippet: String,
    val ranges: List<IntRange>,
    val range: IntRange,
    val heading: String?
)
