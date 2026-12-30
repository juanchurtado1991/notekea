package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath

data class FollowedLink(val path: RelativePath, val isNew: Boolean)
