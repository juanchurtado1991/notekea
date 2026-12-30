package app.notekea.feature.query.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty

data class QueryRow(val path: RelativePath, val cells: List<NoteProperty?>)
