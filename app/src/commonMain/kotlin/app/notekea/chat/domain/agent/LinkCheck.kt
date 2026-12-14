package app.notekea.chat.domain.agent

import app.notekea.core.notes.domain.RelativePath

/** Whether a link the chat proposes from [note] to [target] joins notes related enough to link; never a note to itself. */
fun interface LinkCheck {
    suspend fun isRelated(vault: ProposalVault, note: RelativePath, target: RelativePath): Boolean

    companion object {
        /** Only a note linked to itself is refused: the check where the notes' meaning is not read (tests, evals). */
        val NOT_ITSELF = LinkCheck { _, note, target -> note != target }
    }
}
