package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.RelativePath

/**
 * A note as the chat reads it to work from: its [text] with the text of the documents it attaches, the [attached]
 * documents read, and the files [unread] it attaches that hold no text Notekea can read (a scanned PDF, a picture).
 */
data class ReadNote(
    val text: String,
    val attached: List<String> = emptyList(),
    val unread: List<String> = emptyList()
) {
    /**
     * Whether the note at [path] holds text Notekea cannot read: a document (a scanned PDF), or a note of documents
     * none of which has text. A note with nothing written in it is no such note: it is empty, and holds nothing of
     * what is asked (today's daily note was said to be a scanned PDF, 2026-12-14).
     */
    fun isUnreadable(
        path: RelativePath
    ): Boolean = text.isBlank() && (unread.isNotEmpty() || !path.isMarkdown)
}
