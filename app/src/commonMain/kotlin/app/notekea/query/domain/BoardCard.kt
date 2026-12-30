package app.notekea.query.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty

data class BoardCard(
    val path: RelativePath,
    val properties: List<NoteProperty> = emptyList(),
    val tags: List<String> = emptyList()
)
