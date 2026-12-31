package app.notekea.feature.chat.domain.tools

import app.notekea.core.common.files.RelativePath
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.core.notes.domain.text.NoteTextCache
import app.notekea.feature.chat.domain.tools.lookup.ReadTool
import app.notekea.feature.chat.domain.tools.reading.DigestTool
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GivenInPartTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)
    private val read = ReadTool(cache)
    private val digest = DigestTool(engine, cache)

    private val context = ToolContext(
        VAULT,
        listOf(entry(LEASE.value)),
        TurnTask("who pays for the garden?"),
        null
    )

    private suspend fun leftAfter(text: String, vararg calls: Pair<ChatTool, Map<String, String>>): List<List<String>> {
        store.texts[LEASE] = text

        return calls.map { (tool, arguments) ->
            replyOf(tool, context, *arguments.toList().toTypedArray())
            context.reads.inPart.map { it.nameWithoutExtension }
        }
    }

    private fun sectionOf(heading: String) = read to mapOf("note" to "Lease", "section" to heading)

    @Test
    fun `a long note read part by part is in part until all of it was given`() = runTest {
        val left = leftAfter(
            "# Lease\n\n## Rent\n\n$FACTS\n\n## Garden\n\n$FACTS\n\n## End\n\n$FACTS",
            read to mapOf("note" to "Lease"),
            sectionOf("Garden"),
            sectionOf("End")
        )

        assertEquals(listOf(listOf("Lease"), listOf("Lease"), emptyList()), left)
    }

    @Test
    fun `the paragraphs given for the task's words count, so a note they complete is whole`() = runTest {
        val left = leftAfter("${START}The garden is paid by the owner.", read to mapOf("note" to "Lease"))
        assertEquals(listOf(emptyList()), left)
    }

    @Test
    fun `a section longer than what is given of one leaves the note in part`() = runTest {
        val left = leftAfter("# Lease\n\n$FACTS\n\n$FACTS\n\n$FACTS", sectionOf("Lease"))
        assertEquals(listOf(listOf("Lease")), left)
    }

    @Test
    fun `a short note read is whole`() = runTest {
        assertEquals(listOf(emptyList()), leftAfter("Nobody pays.", read to mapOf("note" to "Lease")))
    }

    @Test
    fun `a section that the note lacks gives nothing of it`() = runTest {
        assertEquals(listOf(listOf("Lease")), leftAfter("# Lease\n\n$FACTS\n\n$FACTS", sectionOf("Garden")))
    }

    @Test
    fun `a digest that reads all the parts covers the note, and one that leaves some does not`() = runTest {
        engine.reply = { "The owner pays." }
        val text = List(size = 5) { FACTS }.joinToString("\n\n")
        val asked = mapOf("question" to "who pays?")
        val crowded = "Lease\n" + (1..5).joinToString("\n") { "Gone $it" }

        val left = leftAfter(
            text,
            digest to asked + ("notes" to crowded),
            digest to asked + ("notes" to "Lease")
        )

        assertEquals(listOf(listOf("Lease"), emptyList()), left)
    }

    private companion object {
        val LEASE = RelativePath("Home/Lease.md")
        val FACTS = "A fact about the lease. ".repeat(100).trim()
        val START = "A fact about the lease.\n\n".repeat(100)
    }
}
