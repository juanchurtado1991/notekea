package app.notekea.feature.chat.domain.guards

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.actions.FoundNotes
import app.notekea.feature.chat.domain.actions.FoundRow
import app.notekea.feature.chat.domain.frame.FrameCount
import app.notekea.feature.chat.domain.frame.FrameEntry
import app.notekea.feature.chat.domain.frame.FrameTarget
import app.notekea.feature.chat.domain.frame.TaskFrame
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.change.ChangeLineTool
import app.notekea.feature.chat.domain.tools.change.ChangeTools
import app.notekea.feature.chat.domain.tools.change.CompleteTaskTool
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.turn.TurnState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class MustReadTest {
    private val cache = NoteTextCache(FakeNoteContentStore())
    private val tools = listOf(ReadTool(cache), ChangeLineTool(cache), CompleteTaskTool(cache), ChangeTools.append)

    private val changed = callOf(ChangeTools.changeLine.name)
    private val ticked = callOf(ChangeTools.completeTask.name)

    private fun callOf(tool: String) = ToolCall(tool, mapOf("note" to MENU.bare(), "line" to "Salad", "text" to "Soup"))

    private fun stateOf(settled: String? = null, others: List<String> = emptyList()): TurnState {
        val frame = settled?.let {
            TaskFrame(listOf(FrameTarget(MENU, listOf(FrameEntry(it)))), FrameCount.ONE, listOf(MENU))
        }

        val notes = (listOf(MENU.value) + others).map { entry(it) }
        return RulesOfApp.stateOf("put soup instead of salad", tools, notes, frame)
    }

    private suspend fun readsOf(call: ToolCall, state: TurnState): List<String> = RulesOfApp
        .rules
        .heldOf(call, state, state.tools[call.name])
        ?.reads
        .orEmpty()
        .map { it.text(ReadTool.NOTE) }

    @Test
    fun `a line changed or a task ticked in a note not read has it read first, once, a text added does not`() =
        runTest {
            val state = stateOf()
            val reads = listOf(changed, changed).map { readsOf(it, state) }

            assertEquals(
                listOf(listOf(MENU.bare()), emptyList(), listOf(MENU.bare()), emptyList()),
                reads + listOf(ticked, callOf(ChangeTools.append.name)).map { readsOf(it, stateOf()) }
            )
        }

    @Test
    fun `a change to a note read is not held`() = runTest {
        val state = stateOf()
        state.turn.reads.add(MENU)

        assertEquals(emptyList(), readsOf(changed, state))
    }

    @Test
    fun `a change to the line the frame settled is not held, unless it is a table's row`() = runTest {
        assertEquals(
            listOf(emptyList(), listOf(MENU.bare())),
            listOf("- Salad", "| Tuesday | Beans | Salad |").map { readsOf(changed, stateOf(it)) }
        )
    }

    @Test
    fun `a task ticked in a note whose tasks were listed is not held, a line changed there is`() = runTest {
        val reads = listOf(ticked, changed).map { call ->
            val state = stateOf()
            state.turn.tables += FoundNotes(rows = listOf(FoundRow(MENU, listOf("Salad"))), isTasks = true)
            readsOf(call, state)
        }

        assertEquals(listOf(emptyList(), listOf(MENU.bare())), reads)
    }

    @Test
    fun `a name two notes share has neither read`() = runTest {
        val state = stateOf(others = listOf("Old/Menu.md"))
        val call = changed.copy(arguments = changed.arguments + ("note" to "Menu"))

        assertEquals(emptyList(), readsOf(call, state))
    }

    private companion object {
        val MENU = RelativePath("Recipes/Menu.md")
    }
}
