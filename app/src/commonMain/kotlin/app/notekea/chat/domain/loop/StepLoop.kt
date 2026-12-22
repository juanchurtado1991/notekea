package app.notekea.chat.domain.loop

import app.notekea.chat.domain.finish.TurnEnd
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
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.tools.work.AskUserTool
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
    private val rules: TurnRules
) {
    suspend fun FlowCollector<AgentStep>.run(state: TurnState) {
        val deadline = clock.now() + RunTurnUseCase.TIME_LIMIT

        for (number in 1..RunTurnUseCase.MAX_STEPS) {
            if (clock.now() > deadline) break
            val isEnding = state.mustEnd || number == RunTurnUseCase.MAX_STEPS

            read(number, MustRead.ahead(state), state)

            val call = callOf(
                state,
                RunTurnUseCase.MAX_STEPS - number + 1,
                isEnding
            ) ?: return unread(state)

            val tool = state.tools[call.name]
            val draft = call.text(AnswerTool.TEXT)
            val isDraft = call.name == AnswerTool.NAME && draft.isNotBlank()
            if (isDraft) state.drafts += draft

            // Looping still on a change after it may only end: the turn ends on what it has.
            val isStopped = state.mustStop && tool?.effect != ToolEffect.ENDS
            if (isStopped) return unread(state)

            val next = if (number + 1 >= RunTurnUseCase.MAX_STEPS) state.tools.ending() else state.tools
            val held = rules.heldOf(call, state, tool, next)

            when {
                held != null -> {
                    val made = readFitting(number, held.reads, state)
                    if (notMade(call, ToolResult(held.toldAfter(made)), state)) return unread(state)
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
                    return ended(call, tool, state)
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

        // Held on the last step for the question it must ask: one call more, which may only ask it.
        val asked = if (state.mustAsk) callOf(state, 1, true) else null

        val asking = asked?.let {
            state.tools[it.name]
        }

        val isAsked = asked?.name == AskUserTool.NAME && asking != null

        if (isAsked) {
            return ended(asked, asking, state)
        }

        emit(turnEnd.unread(state) { emit(it) })
    }

    // An end that shows no card keeps the changes the turn added: their card comes in its place ([TurnEnd.cardOr]).
    private suspend fun FlowCollector<AgentStep>.cardOr(step: AgentStep, state: TurnState) =
        emit(turnEnd.cardOr(step, state) { emit(it) })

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

    // Like [read], but only while the results stay shown together with the next one: how many of [calls] were made.
    private suspend fun FlowCollector<AgentStep>.readFitting(
        number: Int,
        calls: List<ToolCall>,
        state: TurnState
    ): Int {
        val before = state.found.size

        return calls
            .takeWhile { call ->
                val hasRoom = state.budget.hasRoomAfter(Found.textsOf(state.found.drop(before)))
                if (hasRoom) read(number, listOf(call), state)
                hasRoom
            }.size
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
        state: TurnState
    ) = emit(turnEnd.stepOf(call, tool, state) { emit(it) })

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

        val json = try {
            ReplyText.of(
                llmEngine,
                LoopPrompt.messages(
                    state.system,
                    state.task.text,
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
    }

    companion object {
        /** The room of a call asked again: kept in the turn's budget as well as the work's. */
        const val RETRY_TOKENS = 1_400
        private const val CALL_TOKENS = 700
    }
}
