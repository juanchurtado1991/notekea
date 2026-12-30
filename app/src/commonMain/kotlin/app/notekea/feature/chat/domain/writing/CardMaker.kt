package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.chat.domain.actions.ActionProblem

fun interface CardMaker {
    suspend fun cardsFor(
        vaultPath: String,
        note: RelativePath,
        studied: String?
    ): Outcome<String, ActionProblem>
}
