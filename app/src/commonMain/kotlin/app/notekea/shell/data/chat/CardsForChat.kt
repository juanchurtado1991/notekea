package app.notekea.shell.data.chat

import app.notekea.cards.domain.CardFormat
import app.notekea.cards.domain.CardsProblem
import app.notekea.cards.domain.MakeCardsUseCase
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.writing.CardMaker
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath

/** The chat's [CardMaker], made of the cards feature (4.6): the cards the note backs, as the block added to it. */
class CardsForChat(private val makeCards: MakeCardsUseCase) : CardMaker {
    override suspend fun cardsFor(
        vaultPath: String,
        note: RelativePath,
        studied: String?
    ): Outcome<String, ActionProblem> = when (val made = makeCards(vaultPath, note, studied)) {
        is Outcome.Success -> {
            Outcome.Success(
                CardFormat.blockOf(made.value)
            )
        }

        is Outcome.Failure -> {
            Outcome.Failure(
                problemOf(made.error, note)
            )
        }
    }

    private fun problemOf(
        problem: CardsProblem,
        note: RelativePath
    ): ActionProblem = when (problem) {
        CardsProblem.NOTE_UNREADABLE -> ActionProblem.UnknownNote(note.nameWithoutExtension)
        CardsProblem.MODEL_FAILED, CardsProblem.NONE_BACKED -> ActionProblem.NoCards
    }
}
