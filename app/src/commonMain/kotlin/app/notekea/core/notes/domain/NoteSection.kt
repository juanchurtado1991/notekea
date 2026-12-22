package app.notekea.core.notes.domain

/**
 * A part of a note's body under one heading, down to the next of any level, or the text before the first heading.
 * [headingPath] is empty there; [range] includes the heading line.
 */
data class NoteSection(
    val headingPath: List<String>,
    val range: IntRange
)
