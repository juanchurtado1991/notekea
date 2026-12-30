package app.notekea.feature.chat.domain.loop

import app.notekea.core.common.Outcome
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.llm.domain.LlmException
import app.notekea.core.llm.domain.ReplyText
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.finish.SearchedWords
import app.notekea.feature.chat.domain.finish.SearchedWords.Search
import app.notekea.feature.chat.domain.finish.TurnEnd
import app.notekea.feature.chat.domain.finish.WhichNamesake
import app.notekea.feature.chat.domain.guards.Hold
import app.notekea.feature.chat.domain.guards.MustRead
import app.notekea.feature.chat.domain.guards.SharedNames
import app.notekea.feature.chat.domain.guards.TurnRules
import app.notekea.feature.chat.domain.loop.MadeCalls.notMade
import app.notekea.feature.chat.domain.loop.web.WebAsked
import app.notekea.feature.chat.domain.model.ModelJson
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.app.ShowTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.tools.work.AnswerTool
import app.notekea.feature.chat.domain.tools.work.HandTool
import app.notekea.feature.chat.domain.turn.AgentStep
import app.notekea.feature.chat.domain.turn.Found
import app.notekea.feature.chat.domain.turn.FoundOrigin
import app.notekea.feature.chat.domain.turn.RunTurnUseCase
import app.notekea.feature.chat.domain.turn.TurnState
import kotlin.time.Clock
import kotlinx.coroutines.flow.FlowCollector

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

            val web = state.turn.web
            val isApproved = WebAsked.pagesOf(state.task).isNotEmpty()

            if (web.isWaiting && !isApproved) {
                return cardOr(AgentStep.SourcesFound(web.found, web.omitted), state)
            }
        }

        emit(turnEnd.unread(state) { emit(it) })
    }

    private suspend fun askedOf(call: ToolCall, state: TurnState, tool: ChatTool?, search: Search?): AgentStep.Asked? =
        (search as? Search.Shown)?.asked
            ?: turnEnd.question.countryAskedOf(call, state)
            ?: whichNamesake.askedOf(call, state, tool)

    private suspend fun FlowCollector<AgentStep>.cardOr(step: AgentStep, state: TurnState) =
        emit(turnEnd.cardOr(step, state) { emit(it) })

    private suspend fun FlowCollector<AgentStep>.withoutPages(reason: PageProblem, state: TurnState) {
        val problem = ActionProblem.PageFailed(reason)
        val end = turnEnd.cardOr(AgentStep.Stopped(problem), state) { emit(it) }
        emit(if (end is AgentStep.Proposed) end.copy(leftOut = end.leftOut + problem) else end)
    }

    private suspend fun FlowCollector<AgentStep>.unread(state: TurnState) = emit(turnEnd.unread(state) { emit(it) })

    // Notes are read by whole path, so a shared name is not asked about.
    private suspend fun FlowCollector<AgentStep>.read(
        number: Int,
        calls: List<ToolCall>,
        state: TurnState
    ) = calls.forEach { call ->
        state.tools[call.name]?.let { made(number, call, it, state, null) }
    }

    private suspend fun FlowCollector<AgentStep>.made(
        number: Int,
        call: ToolCall,
        tool: ChatTool,
        state: TurnState,
        shared: ToolResult?
    ) {
        val target = tool.targetOf(call, state.turn)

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

        state.failures.clear()

        return modelJson
            .fields(json)
            ?.let { ToolCall.of(it) }
    }

    companion object {
        const val RETRY_TOKENS = 1_400
        private const val CALL_TOKENS = 700
    }
}
