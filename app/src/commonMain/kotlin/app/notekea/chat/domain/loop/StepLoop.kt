package app.notekea.chat.domain.loop

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.finish.SearchedWords
import app.notekea.chat.domain.finish.SearchedWords.Search
import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.finish.WhichNamesake
import app.notekea.chat.domain.guards.Hold
import app.notekea.chat.domain.guards.MustRead
import app.notekea.chat.domain.guards.SharedNames
import app.notekea.chat.domain.guards.TurnRules
import app.notekea.chat.domain.loop.MadeCalls.notMade
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.tools.app.ShowTool
import app.notekea.chat.domain.tools.web.WebSearchTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.HandTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.RunTurnUseCase
import app.notekea.chat.domain.turn.TurnState
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.web.domain.PageProblem
import kotlinx.coroutines.flow.FlowCollector
import kotlin.time.Clock

/**
 * The steps of a turn: the model is given the task and its tools, calls one, sees what it really gave back, and goes
 * on until a call ends the turn, each call checked by the [rules] before it is made and the end written by [turnEnd].
 */
internal class StepLoop(
    private val llmEngine: LlmEngine,
    private val clock: Clock,
    private val modelJson: ModelJson,
    private val turnEnd: TurnEnd,
    private val rules: TurnRules,
    private val searchedWords: SearchedWords,
    private val whichNamesake: WhichNamesake
) {
    suspend fun FlowCollector<AgentStep>.run(state: TurnState) {
        val deadline = clock.now() + RunTurnUseCase.TIME_LIMIT

        for (number in 1..RunTurnUseCase.MAX_STEPS) {
            if (clock.now() > deadline) break
            val isEnding = state.mustEnd || number == RunTurnUseCase.MAX_STEPS

            read(number, MustRead.ahead(state), state)

            // The pages read just now, or by the call before.
            val unread = state.turn.web.endOf(state.task.newest.pages)
            if (unread != null) return withoutPages(unread, state)

            val written = callOf(
                state,
                RunTurnUseCase.MAX_STEPS - number + 1,
                isEnding
            ) ?: return unread(state)

            val tool = state.tools[written.name]
            val draft = written.text(AnswerTool.TEXT)
            val isDraft = written.name == AnswerTool.NAME && draft.isNotBlank()
            if (isDraft) state.drafts += draft

            // Looping still on a change after it may only end: the turn ends on what it has.
            val isStopped = state.mustStop && tool?.effect != ToolEffect.ENDS
            if (isStopped) return unread(state)

            val isSearch = tool != null && written.name == WebSearchTool.NAME
            val search = if (isSearch) searchedWords.of(written, state) else null
            val call = (search as? Search.Sent)?.call ?: written

            val held = rules.heldOf(call, state, tool) ?: (search as? Search.Refused)?.let { Hold(it.told) }

            val asking = if (held == null) askedOf(call, state, tool, search) else null
            if (asking != null) return emit(asking)

            when {
                held != null -> {
                    read(number, held.reads, state)
                    val mustStop = notMade(call, ToolResult(held.told), state)
                    if (mustStop) return unread(state)
                }

                tool == null -> {}

                tool is HandTool -> {
                    return cardOr(AgentStep.Replied(tool.kind), state)
                }

                tool is ShowTool -> {
                    when (val show = tool.shown(call, state.turn)) {
                        is Outcome.Success -> return cardOr(AgentStep.Shown(show.value), state)
                        is Outcome.Failure -> if (notMade(call, show.error, state)) return unread(state)
                    }
                }

                tool.effect == ToolEffect.ENDS -> {
                    return ended(call, tool, state, isEnding)
                }

                else -> {
                    made(number, call, tool, state, SharedNames.of(call, state))
                }
            }

            // New sources found on the web wait for the person, unless this turn already says which to read.
            val web = state.turn.web
            val isApproved = WebAsked.pagesOf(state.task).isNotEmpty()

            if (web.isWaiting && !isApproved) {
                return cardOr(
                    AgentStep.SourcesFound(web.found, web.omitted),
                    state
                )
            }
        }

        emit(turnEnd.unread(state) { emit(it) })
    }

    // What the person is asked in place of [call]: whether its query may be sent, the country, or which note.
    private suspend fun askedOf(call: ToolCall, state: TurnState, tool: ChatTool?, search: Search?): AgentStep.Asked? =
        (search as? Search.Shown)?.asked
            ?: turnEnd.question.countryAskedOf(call, state)
            ?: whichNamesake.askedOf(call, state, tool)

    // An end that shows no card keeps the changes the turn added: their card comes in its place ([TurnEnd.cardOr]).
    private suspend fun FlowCollector<AgentStep>.cardOr(step: AgentStep, state: TurnState) =
        emit(turnEnd.cardOr(step, state) { emit(it) })

    // The turn cannot read what it needs, for [reason]: it says so, beside the card of the changes it already added.
    private suspend fun FlowCollector<AgentStep>.withoutPages(reason: PageProblem, state: TurnState) {
        val problem = ActionProblem.PageFailed(reason)
        val end = turnEnd.cardOr(AgentStep.Stopped(problem), state) { emit(it) }
        emit(if (end is AgentStep.Proposed) end.copy(leftOut = end.leftOut + problem) else end)
    }

    // The turn ended on what it has: the changes it added on their card, else an answer from what it found.
    private suspend fun FlowCollector<AgentStep>.unread(state: TurnState) = emit(turnEnd.unread(state) { emit(it) })

    // The reads the loop makes itself, each as the model's own call. Each names its note by its whole path, so a name
    // that notes share is not asked about.
    private suspend fun FlowCollector<AgentStep>.read(
        number: Int,
        calls: List<ToolCall>,
        state: TurnState
    ) = calls.forEach { call ->
        state.tools[call.name]?.let { made(number, call, it, state, null) }
    }

    // A call that reads or works: shown as a step, run once, and told when it is made again.
    private suspend fun FlowCollector<AgentStep>.made(
        number: Int,
        call: ToolCall,
        tool: ChatTool,
        state: TurnState,
        shared: ToolResult?
    ) {
        val target = tool.targetOf(call, state.turn)

        // Another call is made: a tool withheld for its refusal is offered again.
        state.withheld.clear()

        emit(
            AgentStep.Moving(
                number,
                call.name,
                target,
                tool.effect == ToolEffect.PROPOSES
            )
        )

        MadeCalls.record(call, tool, target, shared = shared, state = state)
    }

    private suspend fun FlowCollector<AgentStep>.ended(
        call: ToolCall,
        tool: ChatTool,
        state: TurnState,
        isCut: Boolean
    ) = emit(turnEnd.stepOf(call, tool, state, isCut) { emit(it) })

    // The next call, asked again once with more room when it cannot be read or the model failed; null when it
    // cannot twice. The model is told its call could not be read only when it replied.
    private suspend fun callOf(state: TurnState, left: Int, isEnding: Boolean): ToolCall? {
        val first = asked(state, left, isEnding, CALL_TOKENS)
        if (first != null) return first
        val unread = Found(LoopPrompt.UNREAD, FoundOrigin.UNREAD)
        if (state.failures.isEmpty()) state.found += unread
        return asked(state, left, isEnding, RETRY_TOKENS)
    }

    private suspend fun asked(
        state: TurnState,
        left: Int,
        isEnding: Boolean,
        tokens: Int
    ): ToolCall? {
        val fitted = StepRecall.shownOf(state)

        val tools = OfferedTools.of(state, isEnding)
        val system = if (tools[WebSearchTool.NAME] != null) state.searching else state.system

        val json = try {
            ReplyText.of(
                llmEngine,
                LoopPrompt.messages(
                    system,
                    state.shown,
                    state.context,
                    fitted.entries,
                    left,
                    isEnding
                ),
                GenerationOptions(
                    tokens,
                    0f,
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
            .fields(json)
            ?.let { ToolCall.of(it) }
            ?.let { tools.given(it, state.turn) }
    }

    companion object {
        /** The room of a call asked again: kept in the turn's budget as well as the work's. */
        const val RETRY_TOKENS = 1_400
        private const val CALL_TOKENS = 700
    }
}
