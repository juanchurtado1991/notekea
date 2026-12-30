package app.notekea.chat.eval

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.ChatMessage
import app.notekea.core.llm.domain.ChatRole
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.GenerationOptions
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FramePrompts
import app.notekea.feature.chat.domain.frame.FrameReason
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.turn.AgentStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.test.runTest

class EvalTraceReportTest {
    private val route = TracedCall(
        TracedCall.Role.ROUTE,
        "Request: rent in the second year?",
        "{\"work\":\"ask\",\"skill\":\"none\"}"
    )

    private fun step(results: String, written: String) = TracedCall(
        TracedCall.Role.STEP,
        "Task: rent in the second year?\n\nResults so far:\n$results\n\nSteps left: 9. Your next call:",
        written
    )

    private val end = AgentStep.Finished("650 USD")

    @Test
    fun `a value the tools gave back and the answer left out is found, then not said`() {
        val calls = listOf(
            route,
            step("Nothing yet.", "{\"tool\":\"read\"}"),
            step(
                "rent rises to 676 in the second year",
                "{\"tool\":\"answer\"}"
            )
        )

        assertEquals(
            "found it, then did not say it",
            EvalTraceReport.categoryOf("does not hold [676]", end, calls)
        )
    }

    @Test
    fun `a value no tool gave back was never found`() {
        val calls = listOf(
            route,
            step("the rent is 650 USD", "{\"tool\":\"answer\"}")
        )

        assertEquals(
            "never found it",
            EvalTraceReport.categoryOf("does not hold [676]", end, calls)
        )
    }

    @Test
    fun `a change routed to ask is counted as routed wrong`() {
        assertEquals(
            "routed to ask, which cannot end that way",
            EvalTraceReport.categoryOf(
                "ended as Finished, not as PROPOSE",
                end,
                listOf(route)
            )
        )
    }

    @Test
    fun `each call is shown once after what it was newly given`() {
        val traced = EvalTraceReport.traced(
            listOf(
                route,
                step("Nothing yet.", "{\"tool\":\"read\"}"),
                step("the rent is 650 USD", "{\"tool\":\"answer\"}")
            )
        )

        assertTrue("- 1. route: {\"work\":\"ask\"" in traced)
        val answered = "  - gave: the rent is 650 USD\n- 3. step: {\"tool\":\"answer\"}"

        assertTrue(answered in traced)

        assertEquals(
            "ask",
            EvalTraceReport.routeOf(listOf(route))
        )
    }

    @Test
    fun `a call that stops before its JSON closes is counted as cut off`() {
        val calls = listOf(
            route,
            step("Nothing yet.", "{\"tool\":\"write_note\",\"text\":\"A long")
        )

        assertEquals(
            "wrote a call too long to end within its tokens",
            EvalTraceReport.categoryOf("no note Summary written: nothing", end, calls)
        )
    }

    // The frame's questions write the request after the notes, and went unrecorded.
    @Test
    fun `a frame question is kept under its task, as a frame call`() = runTest {
        val trace = EvalTrace(FakeLlmEngine())

        trace
            .recorded
            .generate(
                listOf(
                    ChatMessage(ChatRole.SYSTEM, FramePrompts.PICK),
                    ChatMessage(
                        ChatRole.USER,
                        "Notes:\nN1 Home/Budget\n\nRequest: the budget's total"
                    )
                ),
                GenerationOptions()
            ).collect()

        assertEquals(
            listOf(TracedCall.Role.FRAME),
            trace.of(task = "the budget's total").map { it.role }
        )
    }

    @Test
    fun `the frame line says what settled it or what is open`() {
        val home = RelativePath("Home/Budget.md")
        val work = RelativePath("Work/Budget.md")

        val settled = TaskFrame(
            listOf(FrameTarget(work)),
            FrameCount.ONE,
            listOf(home, work),
            reason = FrameReason.MEMORY
        )

        val open = settled.copy(
            listOf(FrameTarget(home), FrameTarget(work)),
            reason = FrameReason.NONE
        )

        assertEquals(
            listOf(
                "one, settled by memory: Work/Budget",
                "one, open between: Home/Budget; Work/Budget (by none)"
            ),
            listOf(settled, open).map { EvalTraceReport.frameOf(it) }
        )
    }
}
