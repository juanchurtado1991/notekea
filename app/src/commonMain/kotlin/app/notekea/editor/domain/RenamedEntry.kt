package app.notekea.editor.domain

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkUpdateResult

data class RenamedEntry(val path: RelativePath, val links: LinkUpdateResult?)
