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
import app.notekea.chat.domain.tool.change.MemoryTool
import app.notekea.chat.domain.tool.change.ProposeTool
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

    // Third web suite 5 and held-out web 4 (2026-12-12): a research asked only as a question was written into a new
    // note. Its turn is given no tool that writes; one asked to be kept, added or made a note keeps them.
    @Test
    fun `a research asked only as a question gets no tool that writes, one asked as a note does`() {
        val toolsets = Toolsets(
            byKind = mapOf(
                WorkKind.WEB to listOf(NamedTool(name = WebSearchTool.NAME), ChangeTools.writeNote)
            )
        )

        val named = listOf(
            "search the web for how to keep basil from flowering",
            "look it up online: how do you clean quartz countertops",
            "research pomodoro online and make me a note",
            "busca en internet cómo podar albahaca y guárdalo",
            "look up things to do in Sintra and add them to my trip",
            // Review: the topic's own verbs ask nothing kept; where the research goes does.
            "search online the best way to write a cover letter",
            "look up how to add a column in excel",
            "busca en internet cómo guardar semillas",
            "busca en internet cómo podar y actualiza mi plan de jardín",
            "look it up online and resume it en una nota",
            "busca en internet cuantas paginas tiene dune y ponlo en su nota",
            "look up when to plant tomatoes and add that to the garden plan",
            "busca en internet como podar tomates y escribeme un resumen corto",
            "look up tomato varieties and put them in a table"
        ).map { task ->
            toolsets
                .of(kind = WorkKind.WEB, task = task, isWeb = true)
                .tools
                .any { it.name == ChangeTools.writeNote.name }
        }

        assertEquals(
            expected = listOf(2, 3, 4, 8, 9, 10, 11),
            actual = named.indices.filter {
                named[it]
            }
        )
    }

    // Organizing's set is full: the web's tools take the places of those nothing read on the web asks for.
    @Test
    fun `a change asked with the web has its tools, the ends still there and no more than the limit`() {
        val web = listOf(WebSearchTool.NAME, FetchTool.NAME, ChangeTools.clip.name).map {
            NamedTool(name = it)
        }

        val own = toolsNamed(count = LARGEST - 4) +
            listOf(ChangeTools.trash, ChangeTools.bookmark, MemoryTool.forget, ProposeTool())

        val offered = Toolsets(byKind = mapOf(WorkKind.ORGANIZE to own, WorkKind.WEB to web))
            .of(kind = WorkKind.ORGANIZE, task = "look it up online and add it", isWeb = true)
            .tools
            .map { it.name }

        assertEquals(
            expected = listOf(LARGEST, true, ProposeTool.NAME, false),
            actual = listOf(
                offered.size,
                offered.containsAll(elements = web.map { it.name }),
                offered.last(),
                ChangeTools.trash.name in offered
            )
        )
    }

    // The review of 2026-12-17: an address alone took "trash" from a note to delete, and gave a search none asked.
    @Test
    fun `a change that only writes an address reads that page when asked to write it, and never searches`() {
        val web = listOf(WebSearchTool.NAME, FetchTool.NAME).map { NamedTool(name = it) }
        val own = toolsNamed(count = LARGEST - 1) + ChangeTools.trash
        val toolsets = Toolsets(byKind = mapOf(WorkKind.ORGANIZE to own, WorkKind.WEB to web))

        val offered = listOf(
            "delete the note that links to https://foo.com/a",
            "add what https://foo.com/a says to my garden note",
            "añade lo que dice https://foo.com/a al plan del jardín"
        ).map { task ->
            toolsets
                .of(kind = WorkKind.ORGANIZE, task = task, isWeb = false)
                .tools
                .map { it.name }
                .filterNot { it.startsWith(prefix = "tool_") }
        }

        assertEquals(
            expected = listOf(
                listOf(ChangeTools.trash.name),
                listOf(FetchTool.NAME),
                listOf(FetchTool.NAME)
            ),
            actual = offered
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
