package app.notekea.query.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty

/** A note on the board: its [path], its [properties] but the one the board groups by and the tags, and its [tags]. */
data class BoardCard(
    val path: RelativePath,
    val properties: List<NoteProperty> = emptyList(),
    val tags: List<String> = emptyList()
)
