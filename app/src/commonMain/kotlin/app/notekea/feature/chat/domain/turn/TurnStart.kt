package app.notekea.feature.chat.domain.turn

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.feature.chat.domain.actions.ActionContext
import app.notekea.feature.chat.domain.context.ContextBudget
import app.notekea.feature.chat.domain.context.ModelProfile
import app.notekea.feature.chat.domain.context.ShownFile
import app.notekea.feature.chat.domain.context.StepMemory
import app.notekea.feature.chat.domain.finish.CountryQuestion
import app.notekea.feature.chat.domain.frame.FrameSource
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.language.ReplyLines
import app.notekea.feature.chat.domain.loop.LoopPrompt
import app.notekea.feature.chat.domain.loop.StepLoop
import app.notekea.feature.chat.domain.loop.Toolsets
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.model.ModelWordsReader
import app.notekea.feature.chat.domain.skill.VaultGuide
import app.notekea.feature.chat.domain.sources.CountryReader
import app.notekea.feature.chat.domain.sources.SearchCountry
import app.notekea.feature.chat.domain.sources.SourceSites
import app.notekea.feature.chat.domain.sources.SourceTrust
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.understand.TurnRoute
import kotlin.random.Random
import kotlinx.coroutines.flow.FlowCollector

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

    suspend fun frameOf(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        route: TurnRoute,
        remembered: List<MemoryLine>,
        openNote: RelativePath?,
        scope: Set<RelativePath>?
    ): TaskFrame? {
        val looked = TurnSetup.lookedOf(TurnSetup.ownOf(notes), scope)

        val meant = if (route.isOnlyAsked && scope == null) {
            val near = TurnSetup.nearOf(context, looked, openNote)
            TurnSetup.askedAmong(looked, task, templatesOf(vaultPath), near, remembered)
        } else {
            looked
        }

        return TurnSetup.frameOf(
            task,
            vaultPath,
            meant,
            remembered,
            route.kind,
            context,
            frames,
            scope != null,
            openNote
        )
    }

    private suspend fun templatesOf(vaultPath: String): String =
        vaultSettings?.templates(vaultPath)?.folder ?: TemplateSettings.DEFAULT_FOLDER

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
        val answered = countryQuestion?.answeredIn(task)
        val country = SearchCountry(countryReader, task.words, TurnSetup.homeOf(remembered), answered)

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
            remembered = remembered,
            routed = route.kind,
            lastAnswer = context.history.lastOrNull()?.reply,
            said = context.history.map { it.question },
            waiting = context.waiting,
            reading = route.asked?.after(context.done, context.waiting),
            words = words,
            templates = templatesOf(vaultPath)
        )

        val tools = TurnSetup.toolsOf(toolsets, route, turn, stepMemory)

        val named = TurnSetup.namedOf(context, tools)

        val memory = TurnSetup.memoryOf(remembered, frame)

        TurnSetup.usedOf(task.text, remembered, frame).forEach {
            val line = AgentStep.Moving(0, MemoryLines.MOVE, it.text)
            emit(line)
        }

        val instructions = vaultGuide.instructionsOf(vaultPath, notes)

        fun systemOf(lines: List<MemoryLine>): String =
            LoopPrompt.system(tools, instructions, route.skill, lines, frame)

        val system = systemOf(memory)

        val shown = shownOf(task, system, named)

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
            shown,
            systemOf(TurnSetup.searchingOf(task.words, memory))
        )
    }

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

        // The retry's room is kept too: less overflows a small context.
        const val REPLY_TOKENS = StepLoop.RETRY_TOKENS + WORK_TOKENS
    }
}
