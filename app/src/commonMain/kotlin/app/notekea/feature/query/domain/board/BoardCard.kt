package app.notekea.feature.query.domain.board

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty

data class BoardCard(
    val path: RelativePath,
    val properties: List<NoteProperty> = emptyList(),
    val tags: List<String> = emptyList()
)
