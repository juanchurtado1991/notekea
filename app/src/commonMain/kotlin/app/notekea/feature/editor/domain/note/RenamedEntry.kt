package app.notekea.feature.editor.domain.note

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkUpdateResult

data class RenamedEntry(val path: RelativePath, val links: LinkUpdateResult?)
