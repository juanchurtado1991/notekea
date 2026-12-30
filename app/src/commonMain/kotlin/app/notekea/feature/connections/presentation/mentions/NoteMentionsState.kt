package app.notekea.feature.connections.presentation.mentions

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.connections.domain.NoteMentions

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
