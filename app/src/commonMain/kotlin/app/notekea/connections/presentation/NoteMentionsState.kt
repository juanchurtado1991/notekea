package app.notekea.connections.presentation

import app.notekea.connections.domain.NoteMentions
import app.notekea.core.notes.domain.RelativePath

data class NoteMentionsState(
    val note: RelativePath? = null,
    val mentions: NoteMentions = NoteMentions.NONE,
    val searchFailed: Boolean = false,
    val linkFailed: RelativePath? = null
) {
    val showsLinked: Boolean
        get() = mentions.linked.isNotEmpty() || searchFailed

    val showsUnlinked: Boolean
        get() = mentions.unlinked.isNotEmpty() || linkFailed != null
}
