package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.feature.cards.domain.format.CardFormat
import app.notekea.feature.cards.domain.making.CardsProblem
import app.notekea.feature.cards.domain.making.MakeCardsUseCase
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.writing.CardMaker

class CardsForChat(private val makeCards: MakeCardsUseCase) : CardMaker {
    override suspend fun cardsFor(
        vaultPath: String,
        note: RelativePath,
        studied: String?
    ): Outcome<String, ActionProblem> = when (val made = makeCards(vaultPath, note, studied)) {
        is Outcome.Success -> {
            Outcome.Success(CardFormat.blockOf(made.value))
        }

        is Outcome.Failure -> {
            Outcome.Failure(problemOf(made.error, note))
        }
    }

    private fun problemOf(problem: CardsProblem, note: RelativePath): ActionProblem = when (problem) {
        CardsProblem.NOTE_UNREADABLE -> ActionProblem.UnknownNote(note.nameWithoutExtension)
        CardsProblem.MODEL_FAILED, CardsProblem.NONE_BACKED -> ActionProblem.NoCards
    }
}
