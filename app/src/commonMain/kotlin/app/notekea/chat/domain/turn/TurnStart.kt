package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.loop.LoopPrompt
import app.notekea.chat.domain.loop.StepLoop
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.loop.TurnBudget
import app.notekea.chat.domain.model.ModelWordsReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.understand.TurnRoute
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import kotlinx.coroutines.flow.FlowCollector

/**
 * The start of a turn, once its route is known: the frame of what the task means, the tools and the prompt the model
 * is given, and the budget of what it is shown ([TurnState]).
 */
internal class TurnStart(
    private val llmEngine: LlmEngine,
    private val toolsets: Toolsets,
    private val vaultGuide: VaultGuide,
    private val stepMemory: StepMemory?,
    private val wholeLast: Int?,
    private val sourceSites: SourceSites?,
    private val vaultSettings: VaultSettingsReader?,
    private val frames: FrameSource?
) {
    suspend fun FlowCollector<AgentStep>.started(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        route: TurnRoute,
        remembered: List<MemoryLine>,
        words: ModelWordsReader,
        openNote: RelativePath?,
        scope: Set<RelativePath>?
    ): TurnState {
        val relevant = TurnSetup.relevantOf(task, remembered, route.isWeb)

        val own = TurnSetup.ownOf(notes = notes)

        // Asked of a note or a folder, the task means only notes there.
        val looked = TurnSetup.lookedOf(own = own, scope = scope)

        val frame = TurnSetup
            .frameOf(task, vaultPath, looked, relevant, route.kind, context, frames, openNote)

        // The vault's own web sources are trusted by definition (`docs/agent-web.md`), so the turn is given them.
        val turn = TurnSetup.contextOf(
            task = task,
            vaultPath = vaultPath,
            notes = own,
            today = context.today,
            remembered = remembered,
            openNote = openNote,
            frame = frame,
            sources = sourceSites?.sitesOf(vaultPath = vaultPath).orEmpty(),
            scope = scope,
            asksFirst = context.asksBeforePages,
            charts = TurnSetup.chartsOf(context = context),
            skill = route.skill,
            lastNotes = context.lastNotes,
            lastProperties = context.lastProperties,
            routed = route.kind,
            lastAnswer = context.history.lastOrNull()?.reply,
            waiting = context.waiting,
            reading = route.asked?.after(done = context.done),
            words = words,
            templates = vaultSettings?.templates(vaultPath = vaultPath)?.folder
        )

        val tools = TurnSetup.toolsOf(toolsets, route, turn, stepMemory)

        val named = TurnSetup.namedOf(context = context, tools = tools)

        val memory = TurnSetup.memoryOf(relevant, frame)

        // A line the task matched is said as a step, so a wrong memory is seen the first time it matters.
        MemoryLines.matched(lines = memory).forEach {
            val line = AgentStep.Moving(number = 0, move = MemoryLines.MOVE, target = it.text)
            emit(value = line)
        }

        val system = LoopPrompt.system(
            tools = tools,
            instructions = vaultGuide.instructionsOf(vaultPath, notes),
            skill = route.skill,
            memory = memory,
            frame = frame
        )

        return TurnState(
            task = task,
            context = named,
            system = system,
            tools = tools,
            turn = turn,
            memory = memory,
            frame = frame,
            kind = route.kind,
            isWeb = route.isWeb,
            isPrivate = route.isPrivate,
            aboutPerson = route.aboutPerson,
            reading = route.asked,
            budget = budgetOf(system, task, named)
        )
    }

    // The retry's room is kept as well as the work's: less overflows a small context.
    private suspend fun budgetOf(
        system: String,
        task: String,
        context: ActionContext
    ) = TurnBudget.of(
        llmEngine = llmEngine,
        fixed = LoopPrompt.fixedOf(system, task, context),
        replyTokens = StepLoop.RETRY_TOKENS + WORK_TOKENS,
        memory = stepMemory,
        need = task,
        wholeLast = wholeLast
    )

    private companion object {
        const val WORK_TOKENS = 300
    }
}
