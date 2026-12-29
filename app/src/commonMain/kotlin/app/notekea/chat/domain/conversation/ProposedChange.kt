package app.notekea.chat.domain.conversation

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.core.notes.domain.RelativePath

/**
 * One change of a proposal as the conversation keeps it: its [kind], the note's [title] or the [notes] it acts on,
 * where the plan left them once done, the [start] of the text it writes, the [property] it sets, and the files it
 * [made], where they are too; a history written before 2026-12-29 has none.
 */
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
        /** How much of a written text is kept: enough to know later what it was. */
        const val START_CHARS = 280
    }
}
