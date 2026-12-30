package app.notekea.chat.domain.writing

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

fun interface CardMaker {
    suspend fun cardsFor(
        vaultPath: String,
        note: RelativePath,
        studied: String?
    ): Outcome<String, ActionProblem>
}
