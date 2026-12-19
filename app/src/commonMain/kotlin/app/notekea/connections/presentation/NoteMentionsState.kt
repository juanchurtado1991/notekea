package app.notekea.connections.presentation

import app.notekea.connections.domain.NoteMentions
import app.notekea.core.notes.domain.RelativePath

/**
 * The note's foot, Linked from and Mentioned without a link: the open [note]'s [mentions], whether
 * they are being found ([isLoading]), whether the last search failed ([searchFailed], which offers to try again; what
 * it found before stays), and the note a Link click could not change ([linkFailed]), which it says so.
 */
data class NoteMentionsState(
    val note: RelativePath? = null,
    val mentions: NoteMentions = NoteMentions.NONE,
    val isLoading: Boolean = false,
    val searchFailed: Boolean = false,
    val linkFailed: RelativePath? = null
) {
    /** Whether Linked from has something to show or say. */
    val showsLinked: Boolean
        get() = mentions.linked.isNotEmpty() || searchFailed

    /** Whether Mentioned without a link has something to show or say. */
    val showsUnlinked: Boolean
        get() = mentions.unlinked.isNotEmpty() || linkFailed != null
}
