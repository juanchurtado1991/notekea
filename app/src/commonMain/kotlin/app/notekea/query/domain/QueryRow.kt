package app.notekea.query.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty

data class QueryRow(val path: RelativePath, val cells: List<NoteProperty?>)
