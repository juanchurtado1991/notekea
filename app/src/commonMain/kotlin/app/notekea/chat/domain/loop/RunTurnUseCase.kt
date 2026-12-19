package app.notekea.chat.domain.loop

import app.notekea.chat.domain.agent.AgentFinalAnswer
import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.agent.ProposalCheck
import app.notekea.chat.domain.agent.ProposalVault
import app.notekea.chat.domain.agent.Remembering
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.help.HelpGuideSource
import app.notekea.chat.domain.loop.checks.ConditionMembers
import app.notekea.chat.domain.loop.checks.OtherTargets
import app.notekea.chat.domain.loop.checks.SharedNames
import app.notekea.chat.domain.loop.checks.UnreadConclusion
import app.notekea.chat.domain.loop.checks.UnsettledEnd
import app.notekea.chat.domain.loop.end.ProposalReview
import app.notekea.chat.domain.loop.end.TurnEnd
import app.notekea.chat.domain.loop.frame.FrameSource
import app.notekea.chat.domain.loop.route.DictatedText
import app.notekea.chat.domain.loop.route.NamedInTalk
import app.notekea.chat.domain.loop.route.TurnRoute
import app.notekea.chat.domain.loop.route.TurnRouter
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.loop.rules.ChatRules
import app.notekea.chat.domain.loop.steps.LoopPrompt
import app.notekea.chat.domain.loop.steps.MadeCalls
import app.notekea.chat.domain.loop.steps.MadeCalls.notMade
import app.notekea.chat.domain.loop.steps.OfferedTools
import app.notekea.chat.domain.loop.steps.StepRecall
import app.notekea.chat.domain.loop.steps.Toolsets
import app.notekea.chat.domain.loop.web.ReadAhead
import app.notekea.chat.domain.loop.web.UnansweredPages
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.loop.web.WebQuery
import app.notekea.chat.domain.plan.ActionContext
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ModelJson
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolRegistry
import app.notekea.chat.domain.tool.app.ShowTool
import app.notekea.chat.domain.tool.change.ProposeTool
import app.notekea.chat.domain.tool.words.ModelWordsReader
import app.notekea.chat.domain.tool.work.AnswerTool
import app.notekea.chat.domain.tool.work.AskUserTool
import app.notekea.chat.domain.tool.work.HandTool
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.memory.domain.MemoryLine
import app.notekea.core.memory.domain.MemoryLines
import app.notekea.core.memory.domain.MemorySection
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.web.domain.Countries
import app.notekea.core.web.domain.SourceTrust
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * The one loop (`docs/agent-loop.md`, step 5): the model is given the task and a small set of tools, calls one, sees
 * what it really gave back, and goes on until it answers, proposes or asks, [MAX_STEPS] calls in [TIME_LIMIT] at
 * most. A call that cannot be read or names no tool is a result it can correct, twice at most.
 */
class RunTurnUseCase(
    private val llmEngine: LlmEngine,
    private val toolsets: Toolsets,
    private val vaultGuide: VaultGuide,
    private val proposal: ProposalCheck,
    private val clock: Clock,
    private val modelJson: ModelJson,
    private val stepMemory: StepMemory? = null,
    private val wholeLast: Int? = null,
    private val sourceSites: SourceSites? = null,
    private val vaultSettings: VaultSettingsReader? = null,
    private val frames: FrameSource? = null,
    private val helpGuide: HelpGuideSource? = null
) {
    private val turnEnd = TurnEnd(
        finalAnswer = AgentFinalAnswer(llmEngine = llmEngine),
        proposal = proposal,
        review = ProposalReview(llmEngine = llmEngine, modelJson = modelJson),
        isAboutPerson = { router.isAboutPerson(task = it) },
        webQueryOf = { webQuery.of(task = it) }
    )

    private val webQuery = WebQuery(llmEngine = llmEngine, modelJson = modelJson)

    private val unanswered = UnansweredPages(turnEnd = turnEnd)

    private val rules = ChatRules.of(
        otherTargets = OtherTargets(llmEngine, modelJson, vaultGuide),
        members = ConditionMembers(llmEngine, modelJson, vaultGuide)
    )

    /** What a message asks, said before its turn starts: whether it goes on with the one before, keeps or searches. */
    val router = TurnRouter(llmEngine = llmEngine, modelJson = modelJson)

    operator fun invoke(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        openNote: RelativePath?,
        scope: Set<RelativePath>? = null
    ): Flow<AgentStep> = flow {
        val said = DictatedText(words = ModelWordsReader(llmEngine, modelJson)).of(task = task)
        val remembered = vaultGuide.memoryOf(vaultPath, notes)

        // The route: the kind of work, the skill that fits it, and whether it needs the web.
        val routed = router.route(
            task = said,
            skills = vaultGuide.skillsOf(vaultPath, notes)
        )

        val isAsk = isOffGuide(route = routed, task = said)

        val guided = if (isAsk) routed.copy(kind = WorkKind.ASK) else routed

        val route = NamedInTalk.routed(
            route = guided,
            task = said,
            notes = notes,
            isFirst = context.history.isEmpty()
        )

        if (route.kind.isReply) return@flow emit(value = AgentStep.Replied(kind = route.kind))

        emit(
            value = AgentStep.Routed(
                kind = route.kind,
                tools = route.skill?.tools.orEmpty()
            )
        )

        // The frame, the tools and the prompt: what the task is about, and what the model is given.
        val state = started(said, vaultPath, notes, context, route, remembered, openNote, scope)

        // The steps, each call checked before it is made, until one ends the turn.
        try {
            run(state = state)
        } finally {
            withContext(context = NonCancellable) {
                state.budget.forget()
                state.turn.web.end()
            }
        }
    }

    private suspend fun FlowCollector<AgentStep>.started(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        route: TurnRoute,
        remembered: List<MemoryLine>,
        openNote: RelativePath?,
        scope: Set<RelativePath>?
    ): TurnState {
        val relevant = TurnSetup.relevantOf(task, remembered, route.isWeb)

        val own = TurnSetup.ownOf(notes = notes)

        // Asked of a note or a folder, the task means only notes there.
        val looked = scope?.let { only ->
            own.filter {
                it.file.path in only
            }
        } ?: own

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
            words = ModelWordsReader(llmEngine, modelJson),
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
        replyTokens = RETRY_TOKENS + WORK_TOKENS,
        memory = stepMemory,
        need = task,
        wholeLast = wholeLast
    )

    private suspend fun FlowCollector<AgentStep>.run(state: TurnState) {
        val deadline = clock.now() + TIME_LIMIT

        for (number in 1..MAX_STEPS) {
            if (clock.now() > deadline) break
            val isEnding = state.mustEnd || number == MAX_STEPS

            // What the loop reads itself before the model's next call ([ReadAhead]), each made as the model's own.
            ReadAhead.callsOf(state = state).forEach { call ->
                state.tools[call.name]?.let { made(number, call, it, state) }
            }

            val call = callOf(
                state = state,
                left = MAX_STEPS - number + 1,
                isEnding = isEnding
            ) ?: return unread(state)

            val tool = state.tools[call.name]
            val draft = call.text(name = AnswerTool.TEXT)
            val isDraft = call.name == AnswerTool.NAME && draft.isNotBlank()
            if (isDraft) state.drafts += draft

            // Looping still on a change after it may only end: the turn ends on what it has.
            val isStopped = state.mustStop && tool?.effect != ToolEffect.ENDS
            if (isStopped) return unread(state)

            // A conclusion from search results alone: the loop reads the note first, and the model works it out again.
            val held = heldOf(number = number, call = call, state = state, tool = tool)

            when {
                held != null -> if (notMade(call, held, state)) return unread(state)

                tool == null -> Unit

                tool is HandTool -> return cardOr(AgentStep.Replied(kind = tool.kind), state)

                tool is ShowTool -> when (val show = tool.shown(call, state.turn)) {
                    is Outcome.Success -> return cardOr(AgentStep.Shown(steps = show.value), state)
                    is Outcome.Failure -> if (notMade(call, show.error, state)) return unread(state)
                }

                tool.effect == ToolEffect.ENDS -> return ended(call, tool, state)

                else -> made(number = number, call = call, tool = tool, state = state)
            }

            // New sources found on the web wait for the person, unless this turn already says which to read.
            val web = state.turn.web
            val isApproved = WebAsked.pagesOf(task = state.task).isNotEmpty()

            if (web.isWaiting && !isApproved) {
                return cardOr(
                    step = AgentStep.SourcesFound(sources = web.found, omitted = web.omitted),
                    state = state
                )
            }
        }

        // Held on the last step for the question it must ask: one call more, which may only ask it.
        val mustAsk = UnsettledEnd.mustAsk(state = state)
        val asked = if (mustAsk) callOf(state, left = 1, isEnding = true) else null

        val asking = asked?.let {
            state.tools[it.name]
        }

        val isAsked = asked?.name == AskUserTool.NAME && asking != null

        if (isAsked) {
            return ended(call = asked, tool = asking, state = state)
        }

        emit(value = turnEnd.unread(state) { emit(value = it) })
    }

    // An end that shows no card keeps the changes the turn added: their card comes in its place ([TurnEnd.cardOr]).
    private suspend fun FlowCollector<AgentStep>.cardOr(step: AgentStep, state: TurnState) =
        emit(value = turnEnd.cardOr(step = step, state = state) { emit(value = it) })

    // The turn ended on what it has: the changes it added on their card, else an answer from what it found.
    private suspend fun FlowCollector<AgentStep>.unread(state: TurnState) =
        emit(value = turnEnd.unread(state) { emit(value = it) })

    // What the model is told instead of its call being made, else null: a conclusion from search results alone has
    // the note read first, by the loop.
    private suspend fun FlowCollector<AgentStep>.heldOf(
        number: Int,
        call: ToolCall,
        state: TurnState,
        tool: ChatTool?
    ): String? {
        val first = UnreadConclusion.readOf(call = call, state = state)
            ?: unanswered.readOf(call = call, state = state)

        if (first != null) {
            made(number, first.call, first.tool, state)
            return first.told
        }

        val next = if (number + 1 >= MAX_STEPS) state.tools.ending() else state.tools
        return rules.heldOf(call = call, state = state, tool = tool, next = next)
    }

    // A call that reads or works: shown as a step, run once, and told when it is made again.
    private suspend fun FlowCollector<AgentStep>.made(
        number: Int,
        call: ToolCall,
        tool: ChatTool,
        state: TurnState
    ) {
        val target = tool.targetOf(call, state.turn)

        // Another call is made: a tool withheld for its refusal is offered again.
        state.withheld.clear()

        val shared = SharedNames.of(call = call, state = state)

        emit(
            value = AgentStep.Moving(
                number = number,
                move = call.name,
                target = target,
                isChange = tool.effect == ToolEffect.PROPOSES
            )
        )

        MadeCalls.record(call = call, tool = tool, target = target, shared = shared, state = state)
    }

    private suspend fun FlowCollector<AgentStep>.ended(
        call: ToolCall,
        tool: ChatTool,
        state: TurnState
    ) = emit(value = turnEnd.stepOf(call, tool, state) { emit(value = it) })

    // The next call, asked again once with more room when it cannot be read or the model failed; null when it
    // cannot twice. The model is told its call could not be read only when it replied.
    private suspend fun callOf(state: TurnState, left: Int, isEnding: Boolean): ToolCall? {
        val first = asked(state = state, left = left, isEnding = isEnding, tokens = CALL_TOKENS)
        if (first != null) return first
        if (state.failures.isEmpty()) state.found += LoopPrompt.UNREAD
        return asked(state = state, left = left, isEnding = isEnding, tokens = RETRY_TOKENS)
    }

    private suspend fun asked(
        state: TurnState,
        left: Int,
        isEnding: Boolean,
        tokens: Int
    ): ToolCall? {
        val fitted = StepRecall.shownOf(state = state)

        val tools = OfferedTools.of(state = state, isEnding = isEnding)

        val json = try {
            ReplyText.of(
                llmEngine = llmEngine,
                messages = LoopPrompt.messages(
                    system = state.system,
                    task = state.task,
                    context = state.context,
                    found = fitted.entries,
                    left = left,
                    isEnding = isEnding
                ),
                options = GenerationOptions(
                    maxTokens = tokens,
                    temperature = 0f,
                    jsonSchema = tools.schema()
                )
            )
        } catch (failed: LlmException) {
            state.failures += failed.error
            return null
        }

        // A reply came: an earlier failure no longer says why the turn ends.
        state.failures.clear()

        return modelJson
            .fields(json = json)
            ?.let { ToolCall.of(fields = it) }
    }

    // "How do I make a click listener in Android?" asks how, but of no topic of Notekea's guide: it is no help with
    // the app, which would only say Notekea cannot do it (2026-12-14), and the notes answer it or the web is offered.
    private suspend fun isOffGuide(route: TurnRoute, task: String): Boolean {
        val guide = helpGuide ?: return false
        return route.kind == WorkKind.HELP && guide.load().about(question = task).isEmpty()
    }

    companion object {
        const val MAX_STEPS = 30
        val TIME_LIMIT = 10.minutes
        private const val CALL_TOKENS = 700
        private const val RETRY_TOKENS = 1_400
        private const val WORK_TOKENS = 300
    }
}
