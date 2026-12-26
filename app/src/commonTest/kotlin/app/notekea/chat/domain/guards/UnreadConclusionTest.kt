package app.notekea.chat.domain.guards

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.work.AnswerTool
import app.notekea.chat.domain.turn.TurnState
import app.notekea.chat.domain.turn.foundRead
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTimedValue

/** What an unread conclusion costs: only the notes a call names are checked line by line against those read. */
class UnreadConclusionTest {
    private val cache = NoteTextCache(FakeNoteContentStore())

    @Test
    fun `an answer naming no note of a large vault is checked without a regex a line for every note`() {
        val notes = (1..NOTES).map { entry("Clients/Client number $it.md") }

        val state = stateOf(notes)
        state.turn.reads.add(RelativePath("Studio/Suppliers.md"))
        state.found += foundRead("Suppliers", (1..LINES).joinToString("\n") { "- BL-$it: 1,350 pending" })

        val call = ToolCall(
            AnswerTool.NAME,
            mapOf(AnswerTool.TEXT to "1,350 is pending.")
        )

        val (read, took) = measureTimedValue { UnreadConclusion.noteOf(call, state) }

        assertEquals(
            listOf(null, true),
            listOf(read, took < 1.seconds)
        )
    }

    @Test
    fun `a template named unread asks no read, another note named in lower case does`() {
        val notes = listOf(
            entry("Templates/Meeting.md"),
            entry("Projects/Garden.md")
        )

        val state = stateOf(notes)

        val reads = listOf(
            "The 2026-10-24 Budget meeting note says the kitchen waits.",
            "The garden plan waits."
        ).map { readOf(state, it) }

        assertEquals(
            listOf(null, "Projects/Garden"),
            reads
        )
    }

    // Quoted from a note read, a name asks no read; from the few lines given of the note itself, it does.
    @Test
    fun `a note named with a figure of its lines given beside another is read, one quoted from a note read is not`() {
        val given = "\n- Studio/Suppliers:\n  \"Suppliers: 1,350 pending\""

        val reads = listOf(emptySet(), setOf(RelativePath("Studio/Suppliers.md"))).map { related ->
            val state = stateOf(listOf(entry("Studio/Suppliers.md")))
            state.turn.reads.add(RelativePath("Studio/Orders.md"))
            state.found += foundRead("Orders", "- The kitchen$given")
            if (related.isNotEmpty()) state.turn.reads.relate(related, given)
            readOf(state, "Suppliers: 1,350 is pending.")
        }

        assertEquals(listOf(null, "Studio/Suppliers"), reads)
    }

    // The note the loop reads before [answer], if any.
    private fun readOf(state: TurnState, answer: String): String? {
        val call = ToolCall(
            AnswerTool.NAME,
            mapOf(AnswerTool.TEXT to answer)
        )

        return UnreadConclusion
            .noteOf(call, state)
            ?.bare()
    }

    private fun stateOf(notes: List<NoteEntry>): TurnState = RulesOfApp.stateOf(
        TASK,
        listOf(ReadTool(cache), AnswerTool()),
        notes,
        today = "2026-12-01",
        tokens = 8_000
    )

    private companion object {
        const val TASK = "how much is pending with suppliers?"
        const val NOTES = 2_000
        const val LINES = 1_000
    }
}
