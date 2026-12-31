package app.notekea.feature.chat.presentation.viewmodel

import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.prompt.AnswerPrompt
import app.notekea.feature.chat.domain.sources.SourceTrust
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.presentation.model.ActionStatus
import app.notekea.feature.chat.presentation.model.AgentMoveLine
import app.notekea.feature.chat.presentation.model.ChatAction
import app.notekea.feature.chat.presentation.model.ChatEntry
import app.notekea.feature.chat.presentation.model.ChatGoal
import app.notekea.feature.chat.presentation.model.ChatStep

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
            isCut = step.isCut,
            readInPart = step.readInPart,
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
            isCut = step.isCut,
            readInPart = step.readInPart,
            options = step.options,
            choices = step.choices,
            remembering = step.remembering,
            askedBack = step.question
        )
    }

    is AgentStep.Shown -> {
        ended(outcome = TurnOutcome.ACTED).copy(action = ChatAction(ActionStatus.FINISHED, shown = step.steps))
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

    is AgentStep.Replied, is AgentStep.Failed -> {
        this
    }
}

private fun ChatEntry.finished(step: AgentStep.Finished): ChatEntry {
    if (AnswerPrompt.isNotFoundReply(step.summary)) {
        return ended(outcome = TurnOutcome.NOT_FOUND).copy(
            answer = step.beside,
            isAnswered = step.beside.isNotEmpty(),
            unbacked = step.unbacked,
            isCut = step.isCut,
            readInPart = step.readInPart,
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
        isCut = step.isCut,
        readInPart = step.readInPart,
        action = found,
        isSaveOffered = step.pages.isNotEmpty()
    )
}

private fun ChatEntry.stopped(step: AgentStep.Stopped): ChatEntry {
    val section = (step.problem as? ActionProblem.SectionAsked)?.section

    val told = copy(
        answer = step.beside,
        isAnswered = step.beside.isNotEmpty(),
        unbacked = step.unbacked,
        isCut = step.isCut,
        readInPart = step.readInPart
    )

    if (section != null) {
        return told.ended(outcome = TurnOutcome.ANSWERED).copy(action = null, sectionAsked = section)
    }

    val reason = (step.problem as? ActionProblem.PageFailed)?.reason
    val isOfPages = reason != null && !reason.isOfComputer

    return told.ended(outcome = TurnOutcome.ACTED).copy(
        foundSources = if (isOfPages) untickedSources else emptyList(),
        action = ChatAction(ActionStatus.FAILED, problem = step.problem ?: ActionProblem.AgentStopped)
    )
}
