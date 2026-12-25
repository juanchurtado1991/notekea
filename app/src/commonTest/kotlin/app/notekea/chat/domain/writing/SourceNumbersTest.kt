package app.notekea.chat.domain.writing

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.Outcome
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A written note's sources are numbered for the model, which cites the number; the code writes each link. */
class SourceNumbersTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val soup = RelativePath("Recipes/Soup.md")
    private val bread = RelativePath("Recipes/Bread.md")
    private val page = ReadPage("https://example.org/2019/stock", "Stock\nSimmer the bones for 90 minutes.")

    private val compose = ComposeNotesUseCase(
        engine,
        NoteTextCache(store),
        GhostTextNotesReader()
    )

    private suspend fun bodyOf(notes: List<RelativePath>, pages: List<ReadPage> = emptyList()): String {
        val written = compose(
            ActionStep(ActionKind.WRITE_FROM_NOTES, notes, pages = pages, title = "Both"),
            TurnTask("write a note of these"),
            VAULT,
            notes.map { entry(it.value) }
        )

        return (written as Outcome.Success)
            .value.content
            .single()
            .text
            .substringAfter("# Both\n\n")
            .trimEnd()
    }

    @Test
    fun `each number becomes its source's link, one of no source goes, and code is left`() = runTest {
        store.texts[soup] = "Leeks and potatoes."
        store.texts[bread] = "Rye flour."

        engine.reply = {
            "- Leeks and potatoes [@1].\n- Rye flour [@2][@3]\n- Salt ([@7]).\n- Run `list[1]`.\n\n```\nrow[2]\n```"
        }

        assertEquals(
            "- Leeks and potatoes [[Soup]].\n- Rye flour [[Bread]] [example.org](${page.address})\n- Salt.\n" +
                "- Run `list[1]`.\n\n```\nrow[2]\n```",
            bodyOf(listOf(soup, bread), listOf(page))
        )
    }

    @Test
    fun `a page not cited is listed under the note, a cited one is not`() = runTest {
        store.texts[soup] = "Leeks and potatoes."
        val other = ReadPage("https://other.example.org/leeks", "Leeks\nWash them well.")
        engine.reply = { "- Leeks and potatoes [@1].\n- Simmer the bones for 90 minutes [@2]." }

        assertEquals(
            "- Leeks and potatoes [[Soup]].\n- Simmer the bones for 90 minutes [example.org](${page.address}).\n\n" +
                "## Sources\n- [Leeks](${other.address})",
            bodyOf(listOf(soup), listOf(page, other))
        )
    }

    @Test
    fun `a note of one source has its link once, whatever marks the model writes`() = runTest {
        store.texts[soup] = "Leeks and potatoes."
        engine.reply = { "- Leeks [@1].\n- Potatoes [@1]" }

        assertEquals(
            listOf(
                "- Leeks.\n- Potatoes\n\n[[Soup]]",
                "- Leeks.\n- Potatoes\n\n## Sources\n- [Stock](${page.address})"
            ),
            listOf(bodyOf(listOf(soup)), bodyOf(emptyList(), listOf(page)))
        )
    }

    @Test
    fun `a note that ends in a table keeps its last row, its mark written after it or in it`() = runTest {
        store.texts[soup] = "The oven takes 45 min."
        store.texts[bread] = "The pan takes 20 min."
        engine.reply = { "| Tool | Time |\n| --- | --- |\n| Pan | 20 min [@2] |\n| Oven | 45 min | [@1]" }

        assertEquals(
            "| Tool | Time |\n| --- | --- |\n| Pan | 20 min [[Bread]] |\n| Oven | 45 min [[Soup]] |",
            bodyOf(listOf(soup, bread))
        )
    }

    // The numbers a source writes are its own: read as they are, and copied into the note they are no source's.
    @Test
    fun `the numbers and links a source writes reach the model and the note to the letter`() = runTest {
        val own = "Leeks came from Egypt [2], as [[12]] and arr[1] say [^1]."
        store.texts[soup] = own
        store.texts[bread] = "Rye flour."
        engine.reply = { "Leeks came from Egypt [2], as arr[1] says [^1] [@1].\n\nRye [@2]" }
        val body = bodyOf(listOf(soup, bread))

        assertEquals(
            listOf("Leeks came from Egypt [2], as arr[1] says [^1] [[Soup]].\n\nRye [[Bread]]", true),
            listOf(
                body,
                "### [@1] Soup\n$own\n" in engine.generated
                    .first()
                    .last()
                    .text
            )
        )
    }

    // The second source keeps its number when both are digested, whichever digest ends first.
    @Test
    fun `sources digested first keep their numbers`() = runTest {
        store.texts[soup] = "Leeks and potatoes. ".repeat(3_000)
        store.texts[bread] = "Rye flour. ".repeat(3_000)

        engine.reply = { messages ->
            val isWriter = messages.first().text.startsWith("You write the body")

            when {
                isWriter -> "- Leeks [@1]\n- Rye [@2]"
                "Rye" in messages.last().text -> "- rye"
                else -> "- leeks"
            }
        }

        val body = bodyOf(listOf(soup, bread))
        val asked = engine.generated
            .first { it.first().text.startsWith("You write the body") }
            .last()
            .text

        assertEquals(
            listOf("- Leeks [[Soup]]\n- Rye [[Bread]]", true, true),
            listOf(body, "### [@1] Soup\n- leeks" in asked, "### [@2] Bread\n- rye" in asked)
        )
    }

    @Test
    fun `the model is asked for numbers only of several sources`() {
        val asked = listOf(1, 2).map { count ->
            val sources = List(count) { "Note $it" to "Text." }

            val messages = WritePrompt.fromNotes(TurnTask("a note"), "All.", sources)
            val isAsked = "write the number" in messages.first().text
            isAsked to ("### [@1] Note 0" in messages.last().text)
        }

        assertEquals(listOf(false to false, true to true), asked)
    }
}
