package app.notekea.query.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty

/** A note on the board: its [properties] exclude the grouped one and the tags, which are in [tags]. */
data class BoardCard(
    val path: RelativePath,
    val properties: List<NoteProperty> = emptyList(),
    val tags: List<String> = emptyList()
)
