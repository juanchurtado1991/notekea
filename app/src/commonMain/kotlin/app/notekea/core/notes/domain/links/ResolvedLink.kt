package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

data class ResolvedLink(val target: RelativePath, val isRelativeToSource: Boolean)
