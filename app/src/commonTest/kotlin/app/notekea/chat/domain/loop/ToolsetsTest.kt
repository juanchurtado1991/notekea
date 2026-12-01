package app.notekea.chat.domain.loop

import app.notekea.chat.domain.context.FakeStepMemory
import app.notekea.chat.domain.tool.ChatTool
import app.notekea.chat.domain.tool.ToolArgument
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
import app.notekea.chat.domain.tool.ToolEffect
import app.notekea.chat.domain.tool.ToolResult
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
        // Organizing's set in the app (`LoopTools`): 25 tools since change_line.
        const val LARGEST = 25
    }
}
