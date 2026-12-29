package app.notekea.chat.presentation.viewmodel

import app.notekea.chat.domain.TurnOutcome
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.presentation.model.ActionStatus
import app.notekea.chat.presentation.model.AgentMoveLine
import app.notekea.chat.presentation.model.ChatAction
import app.notekea.chat.presentation.model.ChatEntry
import app.notekea.chat.presentation.model.ChatGoal
import app.notekea.chat.presentation.model.ChatStep

/** The entry once the loop's turn reached [step]: its moves listed, its notes or answer being written, how it ended. */
internal fun ChatEntry.after(step: AgentStep): ChatEntry = when (step) {
    is AgentStep.Moving -> {
        copy(
            moves = moves + AgentMoveLine(
                step.move,
                step.target,
                step.isChange
            )
        )
    }

    is AgentStep.Routed -> {
        copy(goal = ChatGoal.of(step.kind, step.tools))
    }

    // Its notes being written, a clip's pages counted as they come; or its answer so far.
    is AgentStep.Writing -> {
        copy(
            step = if (step.answer == null) ChatStep.COMPOSING else ChatStep.WRITING,
            progress = step.progress ?: progress,
            answer = step.answer ?: answer
        )
    }

    is AgentStep.Proposed -> {
        ended(outcome = TurnOutcome.ACTED).copy(
            answer = step.summary,
            action = ChatAction(
                ActionStatus.PROPOSED,
                steps = step.steps,
                leftOut = step.leftOut
            ),
            unbacked = step.unbacked,
            isAnswered = step.isAnswer,
            webProblem = step.webProblem
        )
    }

    is AgentStep.Finished -> {
        finished(step)
    }

    is AgentStep.Asked -> {
        ended(outcome = TurnOutcome.ANSWERED).copy(
            answer = listOf(step.beside, step.question).filter { it.isNotEmpty() }.joinToString("\n\n"),
            unbacked = step.unbacked,
            options = step.options,
            choices = step.choices,
            remembering = step.remembering,
            askedBack = step.question
        )
    }

    is AgentStep.Shown -> {
        ended(outcome = TurnOutcome.ACTED).copy(
            action = ChatAction(ActionStatus.FINISHED, shown = step.steps)
        )
    }

    is AgentStep.SourcesFound -> {
        ended(outcome = TurnOutcome.ANSWERED).copy(
            foundSources = step.sources,
            omittedSources = step.omitted,
            pickedSources = step
                .sources
                .filter { it.trust == SourceTrust.Trust.TRUSTED }
                .map { it.result.url }
                .toSet()
        )
    }

    is AgentStep.Stopped -> {
        stopped(step)
    }

    // The chat's own reply is written next; a failing model is shown as a failing answer's, before the entry changes.
    is AgentStep.Replied, is AgentStep.Failed -> {
        this
    }
}

// Whether what was found answers the task is asked of the model before the answer is written, which is then empty:
// an answer that says what the notes lack beside what they hold is shown. The notes or tasks found show as tables
// under the answer, each row opening its note.
private fun ChatEntry.finished(step: AgentStep.Finished): ChatEntry {
    if (AnswerPrompt.isNotFoundReply(step.summary)) {
        return ended(outcome = TurnOutcome.NOT_FOUND).copy(
            answer = step.beside,
            isAnswered = step.beside.isNotEmpty(),
            unbacked = step.unbacked,
            canSearchWeb = step.isWebOffered,
            webTopic = step.webTopic,
            isPersonWithheld = step.isPersonWithheld,
            webProblem = step.webProblem
        )
    }

    val found = step
        .tables
        .takeIf { it.isNotEmpty() }
        ?.let { ChatAction(ActionStatus.FINISHED, it) }

    return ended(outcome = TurnOutcome.ANSWERED).copy(
        answer = step.summary,
        sources = step.sources,
        pages = step.pages,
        canSearchWeb = step.isWebOffered,
        webTopic = step.webTopic,
        isPersonWithheld = step.isPersonWithheld,
        webProblem = step.webProblem,
        unbacked = step.unbacked,
        assumed = step.assumed,
        action = found,
        isSaveOffered = step.pages.isNotEmpty()
    )
}

// A clip of a page that links pages under it asks how much to clip, in the turn's place.
private fun ChatEntry.stopped(step: AgentStep.Stopped): ChatEntry {
    val section = (step.problem as? ActionProblem.SectionAsked)?.section
    val told = copy(answer = step.beside, isAnswered = step.beside.isNotEmpty(), unbacked = step.unbacked)

    if (section != null) {
        return told.ended(outcome = TurnOutcome.ANSWERED).copy(action = null, sectionAsked = section)
    }

    val reason = (step.problem as? ActionProblem.PageFailed)?.reason
    val isOfPages = reason != null && !reason.isOfComputer

    return told.ended(outcome = TurnOutcome.ACTED).copy(
        foundSources = if (isOfPages) untickedSources else emptyList(),
        action = ChatAction(
            ActionStatus.FAILED,
            problem = step.problem ?: ActionProblem.AgentStopped
        )
    )
}
