package app.notekea.tree.domain

import app.notekea.core.notes.domain.RelativePath

/** The note or file a clicked link leads to; [isNew] when it is a note created by the click. */
data class FollowedLink(
    val path: RelativePath,
    val isNew: Boolean
)
