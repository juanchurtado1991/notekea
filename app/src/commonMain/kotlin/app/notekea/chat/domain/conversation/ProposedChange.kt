package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.core.notes.domain.RelativePath

data class ProposedChange(
    val kind: ActionKind,
    val notes: List<RelativePath>,
    val start: String,
    val title: String?,
    val property: String? = null,
    val pages: List<String> = emptyList(),
    val isGiven: Boolean = false,
    val made: List<RelativePath> = emptyList()
) {
    companion object {
        const val START_CHARS = 280
    }
}
