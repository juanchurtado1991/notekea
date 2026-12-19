package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.Move
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.understand.Writes
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.RelativePath

/**
 * One turn of the loop as it goes, held inside [RunTurnUseCase]'s flow and nowhere else: what its calls gave back
 * ([found]), the calls [made], the ones made again ([repeated]) and what the budget [dropped], and what the task
 * means ([frame], `docs/agent-frame.md`): null when no frame was made, and nothing is then held back for one.
 */
internal class TurnState(
    val task: String,
    val context: ActionContext,
    val system: String,
    val tools: ToolRegistry,
    val turn: ToolContext,
    val budget: ContextBudget,
    val memory: List<MemoryLine> = emptyList(),
    val frame: TaskFrame? = null,
    val kind: WorkKind? = null,
    // The router said the request asks for the web; or for a private person's, which is neither searched nor offered.
    val isWeb: Boolean = false,
    val isPrivate: Boolean = false,
    // Whether the request is about a private person, when the router asked it.
    aboutPerson: Boolean? = null,
    // What the request asks for, when it could be read (`TurnRoute.asked`).
    val reading: Asked? = null
) {
    val writes: Writes? = reading?.writes
    val short: String = reading?.short.orEmpty()

    // Whether the request is about a private person, once the model said it: asked once a turn at most.
    val person = listOfNotNull(aboutPerson).toMutableList()

    val found = mutableListOf<Found>()
    val made = mutableSetOf<String>()

    // The calls made again, and what the budget dropped at each fit: lists, as the domain holds no `var`.
    val repeated = mutableListOf<String>()
    val drops = mutableListOf<Int>()

    // The results not shown whole at the last step (dropped or folded), and where each call's result is in [found].
    val hidden = mutableSetOf<Int>()
    val foundAt = mutableMapOf<String, Int>()

    // What the model failed with since it last replied, when a call could not be asked of it.
    val failures = mutableListOf<LlmError>()

    // The changes refused, so one refused again as it was counts as made again.
    val refused = mutableListOf<String>()

    // The change each call put in the proposal, by the call's key, and the calls whose change another one replaced.
    val changeOf = mutableMapOf<String, PlannedStep>()
    val replaced = mutableSetOf<String>()

    // The tool of the last call made, when it was refused: not offered until another call is made.
    val withheld = mutableListOf<String>()

    val dropped: Int get() = drops.lastOrNull() ?: 0

    // How each note shown to choose is offered, by its path: with its title when that tells it apart.
    val labels = mutableMapOf<RelativePath, String>()

    // What the turn was told once, so it is not told again: that it proposed with nothing added.
    val told = mutableSetOf<String>()

    // The moves a rule asked for, and those a ban refused (`TurnRules`).
    internal val asked = mutableSetOf<Move>()
    internal val banned = mutableSetOf<Move>()

    // The notes marked as meeting the condition an answer is about, so one still left out is named again.
    val members = mutableSetOf<RelativePath>()

    // The answers the model drafted, held or not: the last is the conclusion of a turn that ends on what it has.
    val drafts = mutableListOf<String>()

    /** A call made again three times is a loop: the next call may only end the turn, a grammar seeing to it. */
    val mustEnd: Boolean get() = repeated.size >= MOST_REPEATS

    /**
     * Twice that many: the turn may only end, no change tool offered. Two refused changes can take turns without
     * end, as a change tool is still an ending call.
     */
    val mustStop: Boolean get() = repeated.size >= MOST_REPEATS * 2

    private companion object {
        const val MOST_REPEATS = 3
    }
}
