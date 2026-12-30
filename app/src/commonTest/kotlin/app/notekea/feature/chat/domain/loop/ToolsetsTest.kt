package app.notekea.feature.chat.domain.loop

import app.notekea.feature.chat.domain.context.FakeStepMemory
import app.notekea.feature.chat.domain.tools.ChatTool
import app.notekea.feature.chat.domain.tools.ToolArgument
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.ToolEffect
import app.notekea.feature.chat.domain.tools.ToolResult
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.MemoryTool
import app.notekea.feature.chat.domain.tools.change.ProposeTool
import app.notekea.feature.chat.domain.tools.lookup.FetchTool
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.turn.TurnTask
import app.notekea.feature.chat.domain.understand.WorkKind
import app.notekea.feature.chat.domain.understand.Writes
import kotlin.test.Test
import kotlin.test.assertEquals

class ToolsetsTest {
    @Test
    fun `the largest work's set and the recall of the turn's steps are offered within the limit`() {
        val largest = Toolsets(mapOf(WorkKind.ORGANIZE to toolsNamed(LARGEST)))

        val offered = StepRecall.toolsOf(
            largest.of(WorkKind.ORGANIZE, TurnTask("tag my books"), false),
            FakeStepMemory()
        )

        val isRefused = runCatching {
            Toolsets(mapOf(WorkKind.ORGANIZE to toolsNamed(LARGEST + 1)))
        }.isFailure

        assertEquals(listOf(true, true), listOf(offered.tools.size <= Toolsets.MOST_TOOLS, isRefused))
    }

    @Test
    fun `a question that asks for the web searches and reads pages beside the notes, and clips none`() {
        val web = listOf(WebSearchTool.NAME, FetchTool.NAME, ChangeTools.clip.name).map {
            NamedTool(it)
        }

        val toolsets = Toolsets(mapOf(WorkKind.ASK to toolsNamed(2), WorkKind.WEB to web))

        val asked = toolsets.of(WorkKind.ASK, TurnTask("who won the final?"), true)
        val notes = toolsets.of(WorkKind.ASK, TurnTask("what did I pay?"), false)

        assertEquals(
            listOf(listOf("tool_1", "tool_2", WebSearchTool.NAME, FetchTool.NAME), listOf("tool_1", "tool_2")),
            listOf(asked.tools.map { it.name }, notes.tools.map { it.name })
        )
    }

    @Test
    fun `a research asked only as a question gets no tool that writes, one asked as a note does`() {
        val toolsets = Toolsets(mapOf(WorkKind.WEB to listOf(NamedTool(WebSearchTool.NAME), ChangeTools.writeNote)))

        val named = listOf(Writes.NOTHING, Writes.NEW_NOTE, Writes.IN_A_NOTE, null).map { writes ->
            toolsets
                .of(kind = WorkKind.WEB, task = TurnTask("look it up online"), isWeb = true, writes = writes)
                .tools
                .any { it.name == ChangeTools.writeNote.name }
        }

        val tagged = toolsets
            .of(
                kind = WorkKind.WEB,
                task = TurnTask("look it up online"),
                isWeb = true,
                writes = Writes.NOTHING,
                isChange = true
            ).tools
            .any { it.name == ChangeTools.writeNote.name }

        assertEquals(listOf(false, true, true, true, true), named + tagged)
    }

    @Test
    fun `a change asked with the web has its tools, the ends still there and no more than the limit`() {
        val web = listOf(WebSearchTool.NAME, FetchTool.NAME, ChangeTools.clip.name).map {
            NamedTool(it)
        }

        val own = toolsNamed(count = LARGEST - 4) +
            listOf(ChangeTools.trash, ChangeTools.bookmark, MemoryTool.forget, ProposeTool())

        val offered = Toolsets(byKind = mapOf(WorkKind.ORGANIZE to own, WorkKind.WEB to web))
            .of(kind = WorkKind.ORGANIZE, task = TurnTask("look up https://foo.com/a online and add it"), isWeb = true)
            .tools
            .map { it.name }

        assertEquals(
            listOf(LARGEST, true, ProposeTool.NAME, false),
            listOf(
                offered.size,
                offered.containsAll(web.map { it.name }),
                offered.last(),
                ChangeTools.trash.name in offered
            )
        )
    }

    @Test
    fun `an answer to keep is offered create_note and never write_note, a file attached both`() {
        val tasks = listOf(
            TurnTask("ok save that", kept = "Your vault holds 40 notes:\n- Books: Dune, Sapiens"),
            TurnTask("write a note summing up this file", "Chapter 1. The desert planet.")
        )

        val offered = tasks.map { task ->
            listOf(WorkKind.WRITE, WorkKind.ORGANIZE).map { kind ->
                loopToolsets()
                    .of(kind = kind, task = task, isWeb = false)
                    .tools
                    .map { it.name }
                    .filter { it == ChangeTools.createNote.name || it == ChangeTools.writeNote.name }
            }
        }

        val onWeb = loopToolsets()
            .of(kind = WorkKind.WEB, task = tasks.first(), isWeb = true)
            .tools
            .map { it.name }

        assertEquals(
            listOf<Any>(
                List(2) { listOf(ChangeTools.createNote.name) },
                List(2) { listOf(ChangeTools.writeNote.name, ChangeTools.createNote.name) },
                listOf(true, false)
            ),
            listOf<Any>(
                offered.first(),
                offered.last(),
                listOf(ChangeTools.createNote.name in onWeb, ChangeTools.writeNote.name in onWeb)
            )
        )
    }

    @Test
    fun `a page is clipped only in a turn whose task writes its address`() {
        val asked = listOf("research compost and write me a note", "research https://foo.com/a and write me a note")

        val clipping = listOf(WorkKind.WEB, WorkKind.WRITE, WorkKind.ORGANIZE).map { kind ->
            asked.map { task ->
                loopToolsets()
                    .of(kind = kind, task = TurnTask(task), isWeb = true, writes = Writes.NEW_NOTE)
                    .tools
                    .any { it.name == ChangeTools.clip.name }
            }
        }

        assertEquals(List(3) { listOf(false, true) }, clipping)
    }

    @Test
    fun `a change that only writes an address reads that page when asked to write it, and never searches`() {
        val web = listOf(WebSearchTool.NAME, FetchTool.NAME).map { NamedTool(it) }
        val own = toolsNamed(count = LARGEST - 1) + ChangeTools.trash
        val toolsets = Toolsets(mapOf(WorkKind.ORGANIZE to own, WorkKind.WEB to web))

        val offered = listOf(
            "delete the note that links to https://foo.com/a" to Writes.NOTHING,
            "add what https://foo.com/a says to my garden note" to Writes.IN_A_NOTE,
            "añade lo que dice https://foo.com/a al plan del jardín" to Writes.IN_A_NOTE
        ).map { (task, writes) ->
            toolsets
                .of(kind = WorkKind.ORGANIZE, task = TurnTask(task), isWeb = false, writes = writes)
                .tools
                .map { it.name }
                .filterNot { it.startsWith("tool_") }
        }

        assertEquals(
            listOf(
                listOf(ChangeTools.trash.name),
                listOf(FetchTool.NAME),
                listOf(FetchTool.NAME)
            ),
            offered
        )
    }

    private fun toolsNamed(count: Int): List<ChatTool> = (1..count).map {
        NamedTool("tool_$it")
    }

    private class NamedTool(override val name: String) : ChatTool {
        override val description = "A tool."
        override val arguments = emptyList<ToolArgument>()
        override val effect = ToolEffect.READS

        override suspend fun targetOf(call: ToolCall, context: ToolContext): String = ""

        override suspend fun run(call: ToolCall, context: ToolContext): ToolResult = ToolResult("")
    }

    private companion object {
        const val LARGEST = 27
    }
}
