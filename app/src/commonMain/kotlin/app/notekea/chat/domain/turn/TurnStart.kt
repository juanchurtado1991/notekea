package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.context.ModelProfile
import app.notekea.chat.domain.context.ShownFile
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.finish.CountryQuestion
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.frame.TaskFrame
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.loop.LoopPrompt
import app.notekea.chat.domain.loop.StepLoop
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.ModelWordsReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.CountryReader
import app.notekea.chat.domain.sources.SearchCountry
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.sources.SourceTrust
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.TurnRoute
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.TemplateSettings
import kotlinx.coroutines.flow.FlowCollector
import kotlin.random.Random

/**
 * The start of a turn, once its route is known: the frame of what the task means, then the tools and the prompt the
 * model is given and the budget of what it is shown ([TurnState]).
 */
internal class TurnStart(
    private val llmEngine: LlmEngine,
    modelJson: ModelJson,
    private val toolsets: Toolsets,
    private val vaultGuide: VaultGuide,
    private val frames: FrameSource,
    private val stepMemory: StepMemory?,
    private val sourceSites: SourceSites?,
    private val vaultSettings: VaultSettingsReader?,
    replyLines: ReplyLines? = null
) {
    private val countryQuestion = replyLines?.let { CountryQuestion(it) }
    private val countryReader = CountryReader(llmEngine, modelJson)

    /** What [task] means, of the notes it may look in: asked of a note or a folder, only those there. */
    suspend fun frameOf(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        route: TurnRoute,
        remembered: List<MemoryLine>,
        openNote: RelativePath?,
        scope: Set<RelativePath>?
    ): TaskFrame? = TurnSetup.frameOf(
        task,
        vaultPath,
        TurnSetup.lookedOf(TurnSetup.ownOf(notes), scope),
        TurnSetup.relevantOf(task, remembered, route.isWeb),
        route.kind,
        context,
        frames,
        scope != null,
        openNote
    )

    suspend fun FlowCollector<AgentStep>.started(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        route: TurnRoute,
        remembered: List<MemoryLine>,
        words: ModelWordsReader,
        openNote: RelativePath?,
        scope: Set<RelativePath>?,
        frame: TaskFrame?
    ): TurnState {
        val relevant = TurnSetup.relevantOf(task.text, remembered, route.isWeb)

        // Only what is typed to that question: a country typed for another says nothing of where to search.
        val answered = countryQuestion?.answeredIn(task)
        val country = SearchCountry(countryReader, answered, task.words, TurnSetup.homeOf(remembered))

        // The vault's own web sources are trusted by definition (`docs/agent-web.md`), so the turn is given them.
        val turn = ToolContext(
            vaultPath,
            TurnSetup.ownOf(notes),
            task,
            openNote,
            today = CalendarDate.ofIso(context.today),
            country = country::place,
            trust = SourceTrust(sourceSites?.sitesOf(vaultPath).orEmpty(), remembered),
            frame = frame,
            scope = scope,
            asksFirst = context.asksBeforePages,
            charts = TurnSetup.chartsOf(context),
            skill = route.skill,
            lastNotes = context.lastNotes,
            lastProperties = context.lastProperties,
            newNotes = TurnSetup.newNotesOf(remembered),
            remembered = remembered.map { it.text },
            routed = route.kind,
            lastAnswer = context.history.lastOrNull()?.reply,
            waiting = context.waiting.map { it.kind }.toSet(),
            reading = route.asked?.after(context.done, context.waiting),
            words = words,
            templates = vaultSettings?.templates(vaultPath)?.folder ?: TemplateSettings.DEFAULT_FOLDER
        )

        val tools = TurnSetup.toolsOf(toolsets, route, turn, stepMemory)

        val named = TurnSetup.namedOf(context, tools).withLastReply { turn.web.withNumbers(it) }

        val memory = TurnSetup.memoryOf(relevant, frame)

        // A line the task matched is said as a step, so a wrong memory is seen the first time it matters.
        MemoryLines.matched(lines = memory).forEach {
            val line = AgentStep.Moving(0, MemoryLines.MOVE, it.text)
            emit(line)
        }

        val system = LoopPrompt.system(
            tools,
            vaultGuide.instructionsOf(vaultPath, notes),
            route.skill,
            memory,
            frame
        )

        val shown = shownOf(task, system, named)

        // What every step's prompt holds: the person's messages, memory and instructions, and the chat so far.
        turn.web.see(LoopPrompt.fixedOf(system, task.text, named))

        return TurnState(
            named,
            system,
            tools,
            turn,
            budgetOf(system, shown, task.text, named),
            memory,
            route.isWeb,
            route.isPrivate,
            route.aboutPerson,
            shown
        )
    }

    // The task as each step's prompt holds it, its file cut to the room it leaves ([ShownFile]).
    private suspend fun shownOf(task: TurnTask, system: String, context: ActionContext): String {
        val file = task.file ?: return task.text
        val fixed = LoopPrompt.fixedOf(system, task.copy(file = null).text, context)
        val tokens = ModelProfile.of(llmEngine).loopTokens
        return task.copy(file = ShownFile.of(file, fixed, REPLY_TOKENS, tokens, llmEngine)).text
    }

    private suspend fun budgetOf(
        system: String,
        shown: String,
        need: String,
        context: ActionContext
    ) = ContextBudget(
        llmEngine,
        ModelProfile.of(llmEngine).loopTokens,
        LoopPrompt.fixedOf(system, shown, context),
        REPLY_TOKENS,
        stepMemory,
        need,
        Random.nextLong().toString()
    )

    private companion object {
        const val WORK_TOKENS = 300

        // The retry's room is kept as well as the work's: less overflows a small context.
        const val REPLY_TOKENS = StepLoop.RETRY_TOKENS + WORK_TOKENS
    }
}
