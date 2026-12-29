package app.notekea.chat.domain.finish

import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.understand.WorkKind

/** Whether the web is offered for what the notes lack, never for a private person's details. */
internal class WebOffer(
    private val isAboutPerson: suspend (task: String) -> Boolean,
    private val webQueryOf: suspend (words: String) -> String?
) {
    /** The web offered or not ([isMade]), and what it would be searched for ([topic]). */
    class Offer(val isMade: Boolean, val topic: String?)

    /**
     * The offer under an answer, [isLacking] when the notes lack some of it and no page of the web is under it: a
     * question's, or a note's to write ("crea notas sobre gemma 4").
     */
    suspend fun under(state: TurnState, isLacking: Boolean): Offer {
        // What is asked to be written, and the notes lack, is offered it too: "averigua cuántas páginas tiene dune y
        // ponlo en su nota". Never a note to delete or tag that is not there.
        val kind = state.kind ?: WorkKind.ASK

        // A web that gave nothing a moment ago is told of, never offered again.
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

        // The router knows when the web was asked; else asked of such an answer alone, as it costs a call.
        val isPrivate = state.isPrivate || (isOffered && !state.isWeb && isOfPerson(state))
        val isMade = isOffered && !isPrivate
        return Offer(isMade, if (isMade) topicOf(state) else null)
    }

    /** [step], the end of a note to write that the notes hold nothing for, with the web offered as an answer does. */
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

    // Whether the task is about a private person: the router's answer when it asked, else asked once and kept.
    private suspend fun isOfPerson(state: TurnState): Boolean =
        state.person.firstOrNull() ?: isAboutPerson(state.task.text).also { state.person += it }

    private companion object {
        // The works whose answer may say the notes lack it: the web can answer them, or write the note.
        val OFFERED = setOf(WorkKind.ASK, WorkKind.WRITE)
    }
}
