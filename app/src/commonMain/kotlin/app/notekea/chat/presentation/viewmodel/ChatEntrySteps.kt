package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.answer.AnswerCitations
import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatStep

/** The entry once its answer reached [step]: where it stands, the text so far, how it ended. */
internal fun ChatEntry.after(step: AnswerStep): ChatEntry = when (step) {
    is AnswerStep.Writing -> {
        copy(step = ChatStep.WRITING, answer = step.text, sources = step.read)
    }

    is AnswerStep.Cut -> {
        copy(cut = step.names)
    }

    is AnswerStep.Offered -> {
        copy(offered = step.request)
    }

    is AnswerStep.Done -> {
        ended(TurnOutcome.ANSWERED).copy(answer = step.answer.text, sources = step.answer.sources)
    }

    is AnswerStep.Failed -> {
        ended(TurnOutcome.FAILED).copy(error = step.error)
    }
}

/** The entry over, on [outcome]; what it said is set beside. */
internal fun ChatEntry.ended(outcome: TurnOutcome): ChatEntry = copy(progress = null, outcome = outcome)

/** This answer stopped where it was: its text so far stays, with the citations it already holds. */
internal fun ChatEntry.stopped(): ChatEntry {
    val kept = AnswerCitations.of(answer, sources)
    return ended(TurnOutcome.STOPPED).copy(answer = kept.text, sources = kept.sources)
}

/**
 * The entry after [change], remembering the step it left when it moved on to another or ended, so the chat lists what was done
 * with a check and what is going on under it.
 */
internal fun ChatEntry.changedBy(change: (ChatEntry) -> ChatEntry): ChatEntry {
    val changed = change(this)
    val hasLeft = isAnswering && (changed.step != step || !changed.isAnswering)
    return if (hasLeft) changed.copy(passed = changed.passed + step) else changed
}
