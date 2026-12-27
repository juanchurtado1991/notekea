package app.notekea.chat.domain.turn

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.change.ProposeTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.understand.AskedChange
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.llm.domain.isLoopCall
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Bugs of the loop's code, not the model's: two refused changes taking turns until the step limit, and a figure the
 * task writes settling which note it meant.
 */
class LoopBugsTest {
    private val engine = FakeLlmEngine()

    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val notes = listOf("Recipes/Arepas.md", "Recipes/Black beans.md").map {
        entry(it)
    }

    private val runTurn = loopTurn(
        engine,
        cache,
        Toolsets(
            mapOf(
                WorkKind.ORGANIZE to listOf(
                    ChangeTools.addTag,
                    ChangeTools.addTask,
                    ProposeTool(),
                    AnswerTool()
                )
            )
        )
    )

    private suspend fun steps(task: String, calls: (Int) -> String): List<AgentStep> {
        var made = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                asked.startsWith(LOOP_PROMPT) -> calls(made++)
                else -> "Nothing was changed."
            }
        }

        return runTurn(
            TurnTask(task),
            VAULT,
            notes,
            ActionContext(
                "2026-11-17",
                notes = notes.map { it.file.path.nameWithoutExtension }
            ),
            null
        ).toList()
    }

    @Test
    fun `two changes refused over and over end the turn long before its last step`() = runTest {
        val task = """{"tool":"add_task","note":"Recipes/Arepas","text":"Tag it"}"""
        val untagged = """{"tool":"add_tag","notes":"Recipes/Nowhere","tag":"latin"}"""
        val answer = """{"tool":"answer","text":"Nothing was changed."}"""

        val calls = steps("tag the arepas with latin") { made ->
            if (made > MOST_CALLS) answer else listOf(task, untagged)[made % 2]
        }

        assertEquals(
            true,
            calls.count {
                it is AgentStep.Moving
            } <= MOST_CALLS
        )
    }

    // The code review of 2026-11-22: a change put in an earlier one's place left the proposal's size as it was, so
    // it was taken as refused and its tool was not offered next.
    @Test
    fun `a change that replaces an earlier one is not refused, and its tool is offered next`() = runTest {
        val one = """{"tool":"add_tag","notes":["Recipes/Arepas"],"tag":"latin"}"""

        val both = """{"tool":"add_tag","notes":["Recipes/Arepas","Recipes/Black beans"],"tag":"latin"}"""

        val propose = """{"tool":"propose","summary":"Tag both with latin."}"""
        val script = listOf(one, both, propose)

        steps("tag the arepas and the black beans with latin") {
            script[it.coerceAtMost(script.lastIndex)]
        }

        val offered = engine
            .generated
            .indices
            .filter { engine.generated[it].isLoopCall() }
            .map { engine.options[it].jsonSchema.orEmpty() }

        assertEquals(
            true,
            "add_tag" in offered[2]
        )
    }

    // How the turn on [task], read as one that asks for [change], ends when its first [adds] calls add the task the
    // note has still to do; and whether the call after the first may add a task.
    private suspend fun added(task: String, change: AskedChange, adds: Int): Pair<List<ActionKind>?, Boolean> {
        val family = entry(
            FAMILY.value,
            metadata = NoteMetadata.NONE.copy(
                tasks = listOf(NoteTask(0, 0, CALL, false, date = CalendarDate.ofIso("2026-11-23")))
            )
        )

        store.texts[FAMILY] = "- [ ] $CALL 📅 2026-11-23"
        engine.generated.clear()
        engine.options.clear()
        var made = 0

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                ReadingReply.ASKED in asked -> ReadingReply.of(change)
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("organize")
                !asked.startsWith(LOOP_PROMPT) -> "Fatto."
                made++ < adds -> """{"tool":"add_task","note":"Famiglia","text":"$CALL"}"""
                else -> """{"tool":"propose","summary":"Fatto."}"""
            }
        }

        val end = runTurn(
            TurnTask(task),
            VAULT,
            listOf(family),
            ActionContext("2026-11-17", notes = listOf("Famiglia")),
            null
        ).toList().last()

        val second = engine.generated.indices.filter { engine.generated[it].isLoopCall() }[1]
        val isOffered = "add_task" in engine.options[second].jsonSchema.orEmpty()
        return (end as? AgentStep.Proposed)?.steps?.map { it.kind } to isOffered
    }

    // The review of 2026-12-27: one more call to grandma was refused, and the tool to add it was not offered next.
    @Test
    fun `a task asked to be added is, and one told to be there already may be added right after`() = runTest {
        val oneMore = added("aggiungi a Famiglia: telefonare alla nonna, venerdì", AskedChange.ADD_TASK, 1)
        val insisted = added("in Famiglia sposta telefonare alla nonna a venerdì", AskedChange.EDIT_TEXT, 2)
        assertEquals(List(2) { listOf(ActionKind.ADD_TASK) to true }, listOf(oneMore, insisted))
    }

    private companion object {
        const val MOST_CALLS = 12
        const val CALL = "Telefonare alla nonna"
        val FAMILY = RelativePath("Famiglia.md")
    }
}
