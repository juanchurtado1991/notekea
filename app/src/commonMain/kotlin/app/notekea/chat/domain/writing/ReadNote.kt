package app.notekea.chat.domain.writing

import app.notekea.core.notes.domain.RelativePath

data class ReadNote(
    val text: String,
    val attached: List<RelativePath> = emptyList(),
    val unread: List<String> = emptyList()
) {
    fun isUnreadable(path: RelativePath): Boolean = text.isBlank() && (unread.isNotEmpty() || !path.isMarkdown)
}
