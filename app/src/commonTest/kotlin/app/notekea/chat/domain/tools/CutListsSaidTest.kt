package app.notekea.chat.domain.tools

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.tools.reading.DigestTool
import app.notekea.chat.domain.tools.reading.LinksTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A tool that gives the model only the first of a list says how many it leaves out. */
class CutListsSaidTest {
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    @Test
    fun `a note linked from more notes than are listed says how many are left out`() = runTest {
        val index = RelativePath("Index.md")
        val linking = List(size = 45) { RelativePath("Note ${it + 10}.md") }
        linking.forEach { store.texts[it] = "[[Index]]" }
        store.texts[index] = linking.take(40).joinToString(" ") { "[[${it.nameWithoutExtension}]]" }

        val said = replyOf(
            LinksTool(cache, JetBrainsMarkdownLinkFinder(), FakeActionRunner()),
            contextOf(linking + index),
            LinksTool.NOTE to "Index"
        ).lines()

        assertEquals(
            listOf("It links to: ${namesOf(40)}", "Linked from: ${namesOf(40)}, and 5 more"),
            said.drop(1)
        )
    }

    @Test
    fun `the notes a digest does not read are named`() = runTest {
        val notes = List(size = 8) { RelativePath("Day ${it + 1}.md") }
        notes.forEach { store.texts[it] = "It rained." }
        val engine = FakeLlmEngine().apply { reply = { "Rain." } }

        val said = replyOf(
            DigestTool(engine, cache),
            contextOf(notes),
            DigestTool.NOTES to notes.joinToString("\n") { it.nameWithoutExtension },
            DigestTool.QUESTION to "did it rain?"
        )

        assertTrue("(Not read, 6 at a time: Day 7, Day 8." in said, said)
    }

    private fun namesOf(count: Int) = List(count) { "Note ${it + 10}" }.joinToString()

    private fun contextOf(notes: List<RelativePath>) = ToolContext(
        VAULT,
        notes.map { entry(it.value) },
        TurnTask("what is linked?"),
        null
    )
}
