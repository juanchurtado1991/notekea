package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/**
 * Makes study cards from a note for the chat: the block to add to it, made from [studied] when the note's text is more
 * than its own (a pasted PDF).
 */
fun interface CardMaker {
    suspend fun cardsFor(
        vaultPath: String,
        note: RelativePath,
        studied: String?
    ): Outcome<String, ActionProblem>
}
