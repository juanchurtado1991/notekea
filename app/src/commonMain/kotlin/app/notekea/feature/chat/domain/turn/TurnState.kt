package app.notekea.feature.chat.domain.turn

import app.notekea.core.llm.domain.LlmError
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.notes.domain.files.TextFolder
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.actions.PlannedStep
import app.notekea.feature.chat.domain.context.ContextBudget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.guards.Move
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolRegistry
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.ToldOnce
import app.notekea.feature.chat.domain.understand.Asked
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.understand.Writes
import app.notekea.feature.chat.domain.writing.AnswerCited
import app.notekea.feature.chat.domain.writing.WebLinks

internal class TurnState(
    val context: ActionContext,
    val system: String,
    val tools: ToolRegistry,
    val turn: ToolContext,
    val budget: ContextBudget,
    val memory: List<MemoryLine> = emptyList(),
    val isWeb: Boolean = false,
    val isPrivate: Boolean = false,
    aboutPerson: Boolean? = null,
    val shown: String = turn.task.text,
    val searching: String = system
) {
    val task: TurnTask get() = turn.task
    val frame: TaskFrame? get() = turn.frame
    val kind: WorkKind? get() = turn.routed
    val reading: Asked? get() = turn.reading
    val writes: Writes? = reading?.writes

    // How short to be is said of something: words that are the whole request are what it asks for.
    val short: String = reading
        ?.short
        ?.takeUnless { task.earlier == null && TextFolder.words(it) == TextFolder.words(task.withoutAnswers.words) }
        .orEmpty()

    val person = listOfNotNull(aboutPerson).toMutableList()

    val found = mutableListOf<Found>()
    val made = mutableSetOf<String>()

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
                turn.web.found.map { "${it.result.title}\n${it.result.url}\n${it.result.snippet}" }
            )
        }

    private val replies: List<String> get() = context.history.map { it.reply }

    val isFirst: Boolean get() = made.isEmpty() && found.isEmpty()

    fun hasMade(tool: String): Boolean = found.any { it.isOf(tool) }

    val repeated = mutableListOf<String>()
    val drops = mutableListOf<Int>()

    val hidden = mutableSetOf<Int>()
    val foundAt = mutableMapOf<String, Int>()

    val failures = mutableListOf<LlmError>()

    val marks = mutableMapOf<String, Map<String, String>>()

    val refused = mutableListOf<String>()

    val changeOf = mutableMapOf<String, PlannedStep>()
    val replaced = mutableSetOf<String>()

    val withheld = mutableListOf<String>()

    val dropped: Int get() = drops.lastOrNull() ?: 0

    val told: ToldOnce get() = turn.work.told

    internal val banned = mutableSetOf<Move>()

    val drafts = mutableListOf<String>()

    val mustEnd: Boolean get() = repeated.size >= MOST_REPEATS

    val mustStop: Boolean get() = repeated.size >= MOST_REPEATS * 2

    private companion object {
        const val MOST_REPEATS = 3
    }
}
