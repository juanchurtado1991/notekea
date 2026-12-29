package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.RelativePath

/**
 * A note as the chat reads it: its [text] with that of its [attached] documents, and the files it attaches that hold no
 * readable text ([unread]).
 */
data class ReadNote(
    val text: String,
    val attached: List<RelativePath> = emptyList(),
    val unread: List<String> = emptyList()
) {
    /**
     * Whether the note at [path] holds text Notekea cannot read: a document such as a scanned PDF, or a note of
     * documents none of which has text. A note with nothing written is empty, not unreadable.
     */
    fun isUnreadable(
        path: RelativePath
    ): Boolean = text.isBlank() && (unread.isNotEmpty() || !path.isMarkdown)
}
