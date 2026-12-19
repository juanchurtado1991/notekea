package app.notekea.chat.domain.loop

import app.notekea.chat.domain.finish.TurnEnd
import app.notekea.chat.domain.guards.SharedNames
import app.notekea.chat.domain.guards.TurnRules
import app.notekea.chat.domain.guards.UnsettledEnd
import app.notekea.chat.domain.loop.MadeCalls.notMade
import app.notekea.chat.domain.loop.web.ReadAhead
import app.notekea.chat.domain.loop.web.WebAsked
import app.notekea.chat.domain.model.ModelJson
import app.notekea.chat.domain.tools.ChatTool
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolEffect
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

            // What the loop reads itself before the model's next call ([ReadAhead]), each made as the model's own.
            ReadAhead.callsOf(state = state).forEach { call ->
                state.tools[call.name]?.let { made(number, call, it, state) }
            }

            val call = callOf(
                state = state,
                left = RunTurnUseCase.MAX_STEPS - number + 1,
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

    // What the model is told instead of its call being made, else null: a hold the loop answers by reading first
    // has that read made, as the model's own call.
    private suspend fun FlowCollector<AgentStep>.heldOf(
        number: Int,
        call: ToolCall,
        state: TurnState,
        tool: ChatTool?
    ): String? {
        val first = rules.readFirstOf(call = call, state = state)

        if (first != null) {
            made(number, first.call, first.tool, state)
            return first.told
        }

        val next = if (number + 1 >= RunTurnUseCase.MAX_STEPS) state.tools.ending() else state.tools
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
        val unread = Found(text = LoopPrompt.UNREAD, origin = FoundOrigin.UNREAD)
        if (state.failures.isEmpty()) state.found += unread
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

    companion object {
        /** The room of a call asked again: kept in the turn's budget as well as the work's. */
        const val RETRY_TOKENS = 1_400
        private const val CALL_TOKENS = 700
    }
}
