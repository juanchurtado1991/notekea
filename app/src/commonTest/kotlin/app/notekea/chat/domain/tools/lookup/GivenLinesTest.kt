package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.actions.ActionContext
import app.notekea.chat.domain.context.StepChunks
import app.notekea.chat.domain.guards.AnswerFigures
import app.notekea.chat.domain.guards.RulesOfApp
import app.notekea.chat.domain.guards.UnreadConclusion
import app.notekea.chat.domain.loop.Toolsets
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.change.ChangeTools
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.AgentStep
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.RouteReply
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.loopTurn
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LOOP_PROMPT
import app.notekea.core.llm.domain.ROUTER_PROMPT
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The lines a note read gives of the notes on its topic: which they are, and that they are no reading of them. */
class GivenLinesTest {
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val read = ReadTool(cache)

    // Notes of one tag, by their path, with their text.
    private fun entriesOf(notes: Array<out Pair<String, String>>): List<NoteEntry> = notes.map { (path, text) ->
        store.texts[RelativePath("$path.md")] = text
        entry("$path.md", metadata = tags("shop"))
    }

    private fun stateOf(task: String, vararg notes: Pair<String, String>): TurnState = RulesOfApp.stateOf(
        task,
        listOf(read, AnswerTool(), ChangeTools.append),
        entriesOf(notes)
    )

    // What the model is shown of the note [path], read this turn.
    private suspend fun readOf(state: TurnState, path: String): String {
        val call = ToolCall(ReadTool.NAME, mapOf(ReadTool.NOTE to path))
        val result = read.run(call, state.turn)
        state.found += Found(result, FoundOrigin.RESULT, call)
        return result.forModel
    }

    @Test
    fun `a figure of lines given of another note, or their sum, backs no text added until that note is read`() =
        runTest {
            val state = stateOf(
                "add the pending total to Acme",
                ACME to "Acme makes chairs.",
                BOLT to "- Pending: 4,500 and 1,200"
            )

            fun isHeld(text: String): Boolean {
                val call = ToolCall(ChangeTools.append.name, mapOf("note" to ACME, "text" to text))
                return AnswerFigures.heldOf(call, state) != null
            }

            readOf(state, ACME)
            val before = listOf("Pending total: 5,700", "Pending: 4,500").map { isHeld(it) }

            readOf(state, BOLT)

            assertEquals(
                listOf(true, true, false),
                before + isHeld("Pending total: 5,700")
            )
        }

    @Test
    fun `an answer from lines given is not held, one that names their note has it read, one quoted from a read not`() =
        runTest {
            fun answer(text: String) = ToolCall(AnswerTool.NAME, mapOf(AnswerTool.TEXT to text))

            val given = stateOf("what is pending?", ACME to "Acme makes chairs.", BOLT to "- Bolt pending: 1,350")
            readOf(given, ACME)

            val quoted = stateOf(
                "what is pending?",
                "Old/Acme" to "- Bolt pending: 1,350",
                "Old/Bolt" to "Bolt makes tables."
            )

            readOf(quoted, "Old/Acme")

            assertEquals(
                listOf(null, BOLT, null),
                listOf(
                    RulesOfApp.rules.heldOf(answer("One order."), given, AnswerTool())?.told,
                    UnreadConclusion.noteOf(answer("Bolt: 1,350 is pending."), given)?.bare(),
                    UnreadConclusion.noteOf(answer("Bolt: 1,350 is pending."), quoted)?.bare()
                )
            )
        }

    // A name under four letters asks no read, so the answer rests on the lines given.
    @Test
    fun `a note the answer names from its lines alone is one of its sources`() = runTest {
        val engine = FakeLlmEngine()
        val calls = ArrayDeque(listOf("""{"tool":"read","note":"$ACME"}"""))

        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith(ROUTER_PROMPT) -> RouteReply.of("ask")
                asked.startsWith(LOOP_PROMPT) -> calls.removeFirstOrNull() ?: """{"tool":"answer","text":"$SAID"}"""
                else -> SAID
            }
        }

        val notes = entriesOf(arrayOf(ACME to "Acme makes chairs.", "People/Dad" to "- Allergies: penicillin"))

        val end = loopTurn(engine, cache, Toolsets(mapOf(WorkKind.ASK to listOf(read, AnswerTool()))))(
            TurnTask("what allergies are there?"),
            VAULT,
            notes,
            ActionContext("2026-12-26", notes = listOf(ACME, "People/Dad")),
            null
        ).toList().last()

        assertEquals(
            listOf("People/Dad"),
            (end as AgentStep.Finished).sources.map { it.note.bare() }
        )
    }

    @Test
    fun `no part the context keeps of a read has a related note's lines without its name`() = runTest {
        val state = stateOf(
            "which orders are pending?",
            ACME to "Acme makes chairs. ".repeat(30),
            BOLT to (1..40).joinToString("\n") { "- Pending BL-$it: the order waits for more wood" },
            CAST to (1..40).joinToString("\n") { "- Pending CA-$it: the order waits for more iron" }
        )

        val parts = StepChunks.of(readOf(state, ACME))

        val named = listOf("BL-" to BOLT, "CA-" to CAST).map { (code, note) ->
            parts.filter { code in it }.map { note in it }.distinct()
        }

        assertEquals(listOf(listOf(true), listOf(true)), named)
    }

    @Test
    fun `a line that does not fit leaves its place to the next that does`() = runTest {
        val state = stateOf(
            "pending garden invoice",
            ACME to "Acme makes chairs.",
            BOLT to "- Pending garden invoice ${"wood ".repeat(70)}\n- Garden invoice ${"iron ".repeat(90)}\n" +
                "- Pending: call Ana"
        )

        val shown = readOf(state, ACME)

        assertEquals(
            listOf(true, false, true),
            listOf("wood", "iron", "call Ana").map { it in shown }
        )
    }

    @Test
    fun `a word the other notes write all over is not rare for being once in one`() = runTest {
        val state = stateOf(
            "allergies visit",
            ACME to "Acme makes chairs.",
            BOLT to (1..40).joinToString("\n") { "- Allergies to item number $it" } +
                "\n- The visit went well, with everybody there and nothing else written that day at all",
            CAST to (1..100).joinToString("\n") { "- Visit number $it" }
        )

        val shown = readOf(state, ACME)

        assertEquals(
            listOf(true, false),
            listOf("Allergies to item", "everybody there").map { it in shown }
        )
    }

    @Test
    fun `the notes given already leave their places to the others`() = runTest {
        val codes = listOf("BL-1", "CA-1", "DO-1", "ER-1")

        val state = stateOf(
            "what is pending?",
            ACME to "Acme makes chairs.",
            "Clients/Zed" to "Zed makes lamps.",
            *codes.map { "Clients/Order $it" to "- Pending: $it waits" }.toTypedArray()
        )

        val shown = listOf(ACME, "Clients/Zed").map { readOf(state, it) }

        assertEquals(
            listOf(3, 1),
            shown.map { text -> codes.count { "$it waits" in text } }
        )
    }

    // A row given as "Weekly menu: Tuesday | …" was copied into the note's table with its heading.
    @Test
    fun `each line is given as its note writes it, its heading apart and once`() = runTest {
        val state = stateOf(
            "what is for dinner on tuesday?",
            ACME to "Tomato soup.",
            BOLT to "# Menu\n\n| Monday | Rice |\n| Tuesday | Beans |\n\n- [ ] Buy the Tuesday dinner\n\n" +
                "# Later\n\n> Tuesday off"
        )

        val given = "\n  Under \"Menu\":\n  \"| Tuesday | Beans |\"\n  \"- [ ] Buy the Tuesday dinner\"" +
            "\n  Under \"Later\":\n  \"> Tuesday off\""

        assertEquals(true, readOf(state, ACME).endsWith("- Of $BOLT, not read:$given"))
    }

    @Test
    fun `a comment in a code block is no heading of the lines under it`() = runTest {
        val state = stateOf(
            "what is pending?",
            ACME to "Acme makes chairs.",
            BOLT to "## Setup\n\n```\n# install\n```\n\n- Pending: two chairs"
        )

        assertEquals(true, readOf(state, ACME).endsWith("\n  Under \"Setup\":\n  \"- Pending: two chairs\""))
    }

    @Test
    fun `a paragraph on one line gives its sentence that writes the task's words, wherever it is`() = runTest {
        val filler = "The visit went well and nothing else came of it. ".repeat(20)

        val state = stateOf(
            "allergies",
            ACME to "Acme makes chairs.",
            BOLT to "${filler}The allergies are to penicillin. $filler"
        )

        assertEquals(true, readOf(state, ACME).endsWith("\n  \"The allergies are to penicillin.\""))
    }

    private companion object {
        const val ACME = "Clients/Acme"
        const val BOLT = "Clients/Bolt"
        const val CAST = "Clients/Cast"
        const val SAID = "Dad is allergic to penicillin."
    }
}
