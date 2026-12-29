package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.guards.Move
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolRegistry
import app.notekea.chat.domain.tools.lookup.FetchTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.ToldOnce
import app.notekea.chat.domain.understand.Asked
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.chat.domain.understand.Writes
import app.notekea.chat.domain.writing.AnswerCited
import app.notekea.chat.domain.writing.WebLinks
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.memory.domain.MemoryLine

/**
 * One turn of the loop as it goes, held only inside [RunTurnUseCase]'s flow: what its calls gave back ([found]), the
 * calls [made] and [repeated], and what the budget [dropped]; [turn] holds what its tools work on.
 */
internal class TurnState(
    val context: ActionContext,
    val system: String,
    val tools: ToolRegistry,
    val turn: ToolContext,
    val budget: ContextBudget,
    val memory: List<MemoryLine> = emptyList(),
    // The router said the request asks for the web; or for a private person's, which is neither searched nor offered.
    val isWeb: Boolean = false,
    val isPrivate: Boolean = false,
    // Whether the request is about a private person, when the router asked it.
    aboutPerson: Boolean? = null,
    // The task as the loop's prompt holds it, a long file cut in it; the checks and what is written read [task].
    val shown: String = turn.task.text,
    // [system] for a step that may search the web, with the memory a query needs alone ([TurnSetup.searchingOf]).
    val searching: String = system
) {
    val task: TurnTask get() = turn.task
    val frame: TaskFrame? get() = turn.frame
    val kind: WorkKind? get() = turn.routed
    val reading: Asked? get() = turn.reading
    val writes: Writes? = reading?.writes
    val short: String = reading?.short.orEmpty()

    // Whether the request is about a private person, once the model said it: asked once a turn at most.
    val person = listOfNotNull(aboutPerson).toMutableList()

    val found = mutableListOf<Found>()
    val made = mutableSetOf<String>()

    /**
     * What the web links the turn writes may lead to: the pages it read or an earlier answer links, what the person
     * and their notes write, and what only a search or a page showed. An address the model gave a tool is none of them.
     */
    val links: WebLinks
        get() {
            val looked = found.filter { entry ->
                entry.call != null &&
                    tools[entry.call.name]?.effect == ToolEffect.READS &&
                    !entry.isOf(WebSearchTool.NAME) &&
                    !entry.isOf(FetchTool.NAME)
            }

            return WebLinks(
                AnswerCited.pagesOf(replies.joinToString("\n")) + turn.web.pagesRead,
                turn.own + task.text + replies + Found.textsOf(looked),
                turn.web.found.map { "${it.result.title}\n${it.result.url}\n${it.result.snippet}" },
                Found.textsOf(found)
            )
        }

    private val replies: List<String> get() = context.history.map { it.reply }

    /** Whether the next call is the turn's first: nothing made or found yet. */
    val isFirst: Boolean get() = made.isEmpty() && found.isEmpty()

    /** Whether a call of [tool] was made this turn. */
    fun hasMade(tool: String): Boolean = found.any { it.isOf(tool) }

    // The calls made again, and what the budget dropped at each fit: lists, as the domain holds no `var`.
    val repeated = mutableListOf<String>()
    val drops = mutableListOf<Int>()

    // The results not shown whole at the last step (dropped or folded), and where each call's result is in [found].
    val hidden = mutableSetOf<Int>()
    val foundAt = mutableMapOf<String, Int>()

    // What the model failed with since it last replied, when a call could not be asked of it.
    val failures = mutableListOf<LlmError>()

    // What the model marked for each question of which note or line is meant (`MarkQuestion`).
    val marks = mutableMapOf<String, Map<String, String>>()

    // The changes refused, so one refused again as it was counts as made again.
    val refused = mutableListOf<String>()

    // The change each call put in the proposal, by the call's key, and the calls whose change another one replaced.
    val changeOf = mutableMapOf<String, PlannedStep>()
    val replaced = mutableSetOf<String>()

    // The tool of the last call made, when it was refused: not offered until another call is made.
    val withheld = mutableListOf<String>()

    val dropped: Int get() = drops.lastOrNull() ?: 0

    val told: ToldOnce get() = turn.work.told

    // The moves a ban refused (`TurnRules`).
    internal val banned = mutableSetOf<Move>()

    // The answers the model drafted, held or not: the last is the conclusion of a turn that ends on what it has.
    val drafts = mutableListOf<String>()

    /** A call made again three times is a loop: the next call may only end the turn, a grammar seeing to it. */
    val mustEnd: Boolean get() = repeated.size >= MOST_REPEATS

    /**
     * Twice that many: the turn may only end, with no change tool offered, as two refused changes could alternate
     * without end.
     */
    val mustStop: Boolean get() = repeated.size >= MOST_REPEATS * 2

    private companion object {
        const val MOST_REPEATS = 3
    }
}
