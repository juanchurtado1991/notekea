package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.answer.AnswerCitations
import app.notekea.feature.chat.domain.answer.AnswerStep
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatStep

internal fun ChatEntry.after(step: AnswerStep): ChatEntry = when (step) {
    is AnswerStep.Writing -> {
        copy(step = ChatStep.WRITING, answer = step.text, sources = step.read)
    }

    is AnswerStep.ReadInPart -> {
        copy(readInPart = step.names)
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

internal fun ChatEntry.ended(outcome: TurnOutcome): ChatEntry = copy(progress = null, outcome = outcome)

internal fun ChatEntry.stopped(): ChatEntry {
    val kept = AnswerCitations.of(answer, sources)
    return ended(TurnOutcome.STOPPED).copy(answer = kept.text, sources = kept.sources)
}

internal fun ChatEntry.changedBy(change: (ChatEntry) -> ChatEntry): ChatEntry {
    val changed = change(this)
    val hasLeft = isAnswering && (changed.step != step || !changed.isAnswering)
    return if (hasLeft) changed.copy(passed = changed.passed + step) else changed
}
