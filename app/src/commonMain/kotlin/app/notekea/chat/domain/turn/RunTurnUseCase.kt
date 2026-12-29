package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.StepMemory
import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.finish.ProposalCheck
import app.notekea.chat.domain.finish.ProposalReview
import app.notekea.chat.domain.finish.SearchedWords
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.finish.WebQuery
import app.notekea.chat.domain.finish.WhichNamesake
import app.notekea.chat.domain.frame.FrameQuestions
import app.notekea.chat.domain.frame.FrameSource
import app.notekea.chat.domain.guards.ChangeMarks
import app.notekea.chat.domain.guards.ChatRules
import app.notekea.chat.domain.guards.ConditionMembers
import app.notekea.chat.domain.guards.MarkQuestion
import app.notekea.chat.domain.guards.OneOrMore
import app.notekea.chat.domain.guards.DailyNoteCheck
import app.notekea.chat.domain.language.ReplyLines
import app.notekea.chat.domain.loop.StepLoop
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.model.ModelWordsReader
import app.notekea.chat.domain.replies.HelpGuideSource
import app.notekea.chat.domain.replies.HelpTopicReader
import app.notekea.chat.domain.skill.VaultGuide
import app.notekea.chat.domain.sources.SourceSites
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.DictatedText
import app.notekea.chat.domain.understand.TurnRouter
import app.notekea.chat.domain.understand.TurnUnderstanding
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LongText
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.web.domain.PageBrowser
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes

/**
 * The agent loop: the model is given the task and a few tools, calls one, sees its result, and goes on until it
 * answers, proposes or asks, at most [MAX_STEPS] calls in [TIME_LIMIT]. An unreadable call is a result it can correct,
 * twice at most. It goes through the vault's notes and their text, so it all runs in [workContext], off the UI's thread
 * in the app, and its steps are collected where they are shown.
 */
class RunTurnUseCase(
    private val llmEngine: LlmEngine,
    private val toolsets: Toolsets,
    private val vaultGuide: VaultGuide,
    private val proposal: ProposalCheck,
    private val clock: Clock,
    private val modelJson: ModelJson,
    private val pageBrowser: PageBrowser,
    private val stepMemory: StepMemory? = null,
    private val sourceSites: SourceSites? = null,
    private val vaultSettings: VaultSettingsReader? = null,
    private val frames: FrameSource = FrameSource.NONE,
    private val helpGuide: HelpGuideSource? = null,
    private val workContext: CoroutineContext = EmptyCoroutineContext,
    private val replyLines: ReplyLines? = null
) {
    private val oneOrMore = OneOrMore(llmEngine, modelJson)

    private val turnEnd = TurnEnd(
        AgentFinalAnswer(llmEngine),
        proposal,
        ProposalReview(llmEngine, modelJson),
        { understanding.isAboutPerson(it) },
        { webQuery.of(it) },
        replyLines,
        ChangeMarks(
            MarkQuestion(llmEngine, modelJson),
            DailyNoteCheck(vaultSettings),
            oneOrMore,
            FrameQuestions(llmEngine, modelJson),
            vaultGuide::textsOf
        )::of
    )

    private val webQuery = WebQuery(llmEngine, modelJson)

    private val rules = ChatRules.of(
        ConditionMembers(llmEngine, modelJson, vaultGuide, oneOrMore)
    )

    private val router = TurnRouter(llmEngine, modelJson)

    private val understanding = TurnUnderstanding(router, HelpTopicReader(llmEngine), helpGuide)

    private val start = TurnStart(
        llmEngine,
        modelJson,
        toolsets,
        vaultGuide,
        frames,
        stepMemory,
        sourceSites,
        vaultSettings,
        replyLines
    )

    private val steps = StepLoop(
        llmEngine,
        clock,
        modelJson,
        turnEnd,
        rules,
        SearchedWords(webQuery::of, replyLines),
        WhichNamesake(turnEnd, vaultGuide::textsOf)
    )

    operator fun invoke(
        task: TurnTask,
        vaultPath: String,
        notes: Collection<NoteEntry>,
        context: ActionContext,
        openNote: RelativePath?,
        scope: Set<RelativePath>? = null
    ): Flow<AgentStep> = flow {
        // One reader a turn: what it was asked once is remembered.
        val words = ModelWordsReader(llmEngine, modelJson)
        val said = DictatedText(words = words).of(task)
        val remembered = vaultGuide.memoryOf(vaultPath, notes)

        // The route: the kind of work, the skill that fits it, and whether it needs the web.
        val route = understanding.routeOf(
            said,
            vaultGuide.skillsOf(vaultPath, notes),
            notes,
            context.history.isEmpty()
        )

        if (route.kind.isReply) return@flow emit(AgentStep.Replied(route.kind, route.topics))

        emit(
            AgentStep.Routed(
                route.kind,
                route.skill?.tools.orEmpty()
            )
        )

        // The frame: what the task is about. When its words fit several notes, the person chooses before any step,
        // once; a question that changes none reads them all, and work on the web that touches no note there is, is
        // about none of them. A task to mark done is one of those still to do.
        val isToTick = route.asked?.changes == setOf(AskedChange.FINISH_TASK)
        val isChange = route.asked?.touchesNotes == true

        val frame = start
            .frameOf(said, vaultPath, notes, context, route, remembered, openNote, scope)
            ?.let { if (isToTick) it.ofOpenTasks(context.today) else it }
            ?.let { if (route.kind == WorkKind.ASK && !isChange) it.ofReading() else it }
            ?.let { it.copy(isAsked = said.wasAsked(it.options)) }

        val isOfWeb = route.kind == WorkKind.WEB && route.asked?.touchesNotes == false
        val isChoice = frame?.openNotes.orEmpty().isNotEmpty() && !isOfWeb

        if (frame != null && isChoice && !frame.isAsked) {
            return@flow emit(turnEnd.question.askedOf(frame, said, context.language))
        }

        // The tools and the prompt: what the model is given.
        val state = with(start) {
            started(said, vaultPath, notes, context, route, remembered, words, openNote, scope, frame)
        }

        // The steps, each call checked before it is made, until one ends the turn.
        try {
            // One browser for every page the turn reads.
            pageBrowser.kept { with(steps) { run(state) } }
        } finally {
            withContext(NonCancellable) {
                state.budget.forget()
                state.turn.web.end()
            }
        }
    }.flowOn(workContext + LongText.of(task.file))

    companion object {
        const val MAX_STEPS = 30
        val TIME_LIMIT = 10.minutes
    }
}
