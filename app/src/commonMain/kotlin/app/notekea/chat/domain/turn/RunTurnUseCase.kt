package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.finish.ProposalReview
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.finish.WebQuery
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.guards.ChatRules
import app.notekea.chat.domain.guards.ConditionMembers
import app.notekea.chat.domain.guards.OtherTargets
import app.notekea.chat.domain.guards.UnansweredPages
import app.notekea.chat.domain.loop.StepLoop
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.ModelWordsReader
import app.notekea.chat.domain.replies.HelpGuideSource
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.understand.DictatedText
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.understand.TurnUnderstanding
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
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
        isAboutPerson = { understanding.isAboutPerson(task = it) },
        webQueryOf = { webQuery.of(task = it) }
    )

    private val webQuery = WebQuery(llmEngine = llmEngine, modelJson = modelJson)

    private val rules = ChatRules.of(
        otherTargets = OtherTargets(llmEngine, modelJson, vaultGuide),
        members = ConditionMembers(llmEngine, modelJson, vaultGuide),
        unanswered = UnansweredPages(isAnswered = turnEnd::isAnswered)
    )

    private val router = TurnRouter(llmEngine = llmEngine, modelJson = modelJson)

    private val understanding = TurnUnderstanding(router = router, helpGuide = helpGuide)

    private val start = TurnStart(
        llmEngine = llmEngine,
        toolsets = toolsets,
        vaultGuide = vaultGuide,
        stepMemory = stepMemory,
        wholeLast = wholeLast,
        sourceSites = sourceSites,
        vaultSettings = vaultSettings,
        frames = frames
    )

    private val steps = StepLoop(
        llmEngine = llmEngine,
        clock = clock,
        modelJson = modelJson,
        turnEnd = turnEnd,
        rules = rules
    )

    operator fun invoke(
        task: String,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        openNote: RelativePath?,
        scope: Set<RelativePath>? = null
    ): Flow<AgentStep> = flow {
        // One reader a turn: what it was asked once is remembered.
        val words = ModelWordsReader(llmEngine, modelJson)
        val said = DictatedText(words = words).of(task = task)
        val remembered = vaultGuide.memoryOf(vaultPath, notes)

        // The route: the kind of work, the skill that fits it, and whether it needs the web.
        val route = understanding.routeOf(
            task = said,
            skills = vaultGuide.skillsOf(vaultPath, notes),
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
        val state = with(start) {
            started(said, vaultPath, notes, context, route, remembered, words, openNote, scope)
        }

        // The steps, each call checked before it is made, until one ends the turn.
        try {
            with(steps) { run(state = state) }
        } finally {
            withContext(context = NonCancellable) {
                state.budget.forget()
                state.turn.web.end()
            }
        }
    }

    companion object {
        const val MAX_STEPS = 30
        val TIME_LIMIT = 10.minutes
    }
}
