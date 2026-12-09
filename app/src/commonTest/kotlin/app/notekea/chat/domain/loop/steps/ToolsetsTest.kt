package app.notekea.chat.domain.loop.steps

import app.notekea.chat.domain.context.FakeStepMemory
import app.notekea.chat.domain.loop.route.WorkKind
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult
import app.notekea.chat.domain.tool.change.ChangeTools
import app.notekea.chat.domain.tool.lookup.FetchTool
import app.notekea.chat.domain.tool.web.WebSearchTool
import kotlin.test.Test
import kotlin.test.assertEquals

/** How many tools a turn is offered: its work's own, and the recall of its steps, within [Toolsets.MOST_TOOLS]. */
class ToolsetsTest {
    @Test
    fun `the largest work's set and the recall of the turn's steps are offered within the limit`() {
        val largest = Toolsets(byKind = mapOf(WorkKind.ORGANIZE to toolsNamed(count = LARGEST)))

        val offered = StepRecall.toolsOf(
            tools = largest.of(kind = WorkKind.ORGANIZE, task = "tag my books", isWeb = false),
            memory = FakeStepMemory()
        )

        val isRefused = runCatching {
            Toolsets(byKind = mapOf(WorkKind.ORGANIZE to toolsNamed(count = LARGEST + 1)))
        }.isFailure

        assertEquals(
            expected = listOf(true, true),
            actual = listOf(offered.tools.size <= Toolsets.MOST_TOOLS, isRefused)
        )
    }

    // The web exams of 2026-12-01: 33 questions that needed the web never reached it, answered from a note alone.
    @Test
    fun `a question that asks for the web searches and reads pages beside the notes, and clips none`() {
        val web = listOf(WebSearchTool.NAME, FetchTool.NAME, ChangeTools.clip.name).map {
            NamedTool(name = it)
        }

        val toolsets = Toolsets(
            byKind = mapOf(WorkKind.ASK to toolsNamed(count = 2), WorkKind.WEB to web)
        )

        val asked = toolsets.of(kind = WorkKind.ASK, task = "who won the final?", isWeb = true)
        val notes = toolsets.of(kind = WorkKind.ASK, task = "what did I pay?", isWeb = false)

        assertEquals(
            expected = listOf(
                listOf("tool_1", "tool_2", WebSearchTool.NAME, FetchTool.NAME),
                listOf("tool_1", "tool_2")
            ),
            actual = listOf(asked.tools.map { it.name }, notes.tools.map { it.name })
        )
    }

    private fun toolsNamed(count: Int): List<ChatTool> = (1..count).map {
        NamedTool(name = "tool_$it")
    }

    private class NamedTool(override val name: String) : ChatTool {
        override val description = "A tool."
        override val arguments = emptyList<ToolArgument>()
        override val effect = ToolEffect.READS

        override fun targetOf(call: ToolCall, context: ToolContext): String = ""

        override suspend fun run(
            call: ToolCall,
            context: ToolContext
        ): ToolResult = ToolResult(forModel = "")
    }

    private companion object {
        // Organizing's set in the app (`LoopTools`): 27 tools since rewrite_note and answer.
        const val LARGEST = 27
    }
}
