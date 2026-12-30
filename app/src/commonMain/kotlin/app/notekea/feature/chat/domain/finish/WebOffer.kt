package app.notekea.feature.chat.domain.finish

import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.TurnState
import app.notekea.feature.chat.domain.understand.WorkKind

internal class WebOffer(
    private val isAboutPerson: suspend (task: String) -> Boolean,
    private val webQueryOf: suspend (words: String) -> String?
) {
    class Offer(val isMade: Boolean, val topic: String?)

    suspend fun under(state: TurnState, isLacking: Boolean): Offer {
        val kind = state.kind ?: WorkKind.ASK

        val isOpen = isLacking && state.turn.web.problem == null

        val isFactLacked =
            isOpen &&
                kind == WorkKind.ORGANIZE &&
                state.frame
                    ?.notes
                    .orEmpty()
                    .isNotEmpty() &&
                state.writes?.isInNote == true

        val isOffered = isOpen && (kind in OFFERED || isFactLacked)

        val isPrivate = state.isPrivate || (isOffered && !state.isWeb && isOfPerson(state))
        val isMade = isOffered && !isPrivate
        return Offer(isMade, if (isMade) topicOf(state) else null)
    }

    suspend fun onEmpty(step: AgentStep.Finished, state: TurnState): AgentStep.Finished {
        val isPrivate = step.isWebOffered && (state.isPrivate || isOfPerson(state))
        val webProblem = state.turn.web.problem

        return when {
            webProblem != null -> step.copy(isWebOffered = false, webProblem = webProblem)
            !step.isWebOffered -> step
            isPrivate -> step.copy(isWebOffered = false)
            else -> step.copy(webTopic = topicOf(state))
        }
    }

    private suspend fun topicOf(state: TurnState): String? = webQueryOf(state.task.words)

    private suspend fun isOfPerson(state: TurnState): Boolean =
        state.person.firstOrNull() ?: isAboutPerson(state.task.text).also { state.person += it }

    private companion object {
        val OFFERED = setOf(WorkKind.ASK, WorkKind.WRITE)
    }
}
