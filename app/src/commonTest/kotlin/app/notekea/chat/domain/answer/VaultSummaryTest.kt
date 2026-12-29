package app.notekea.chat.domain.answer

import app.notekea.chat.domain.replies.DescribeVaultUseCase
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.domain.FakeClock
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.FakeLocalCalendar
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.shell.data.chat.SuggestionsForChat
import app.notekea.suggestions.domain.FindSuggestionsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** A small vault's map gives each note's first words, so a summary is not told from the names alone. */
class VaultSummaryTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()

    private val cache = NoteTextCache(store)

    private val findings = SuggestionsForChat(
        FindSuggestionsUseCase(
            JetBrainsMarkdownLinkFinder(),
            JetBrainsMarkdownMentionFinder()
        ),
        FakeVaultSettingsReader(),
        FakeLocalCalendar(),
        FakeClock(Instant.parse("2026-12-14T12:00:00Z")),
        FakeAppDispatchers(Dispatchers.Unconfined)
    )

    private val describeVault = DescribeVaultUseCase(
        engine,
        cache,
        findings
    )

    @Test
    fun `a small vault is mapped with each note's first words, its marks left out`() = runTest {
        val plan = "---\nstatus: planning\n---\n# Garden plan\n\n> [!info] Beds\n> Three raised beds by the fence."

        val budget = "# Budget 2026\n\n| Item | Planned |\n|---|---|\n| Kitchen | 4500 |"

        val idea = "![[Pasted image.png]]\n```kotlin\nfun main() {}\n```\n**Run** models <b>offline</b> with " +
            "[llama.cpp](https://github.com/ggml-org/llama.cpp).\n\n---\n- [x] Try a 3-bit model"

        store.texts[RelativePath("Ideas/Local AI.md")] = idea
        store.texts[RelativePath("Projects/Garden plan.md")] = plan
        store.texts[RelativePath("Projects/Budget 2026.md")] = budget

        val notes = listOf(
            entry("Projects/Garden plan.md"),
            entry("Projects/Budget 2026.md"),
            entry("Journal/2026-10-20.md"),
            entry("Journal/2026-10-21.md"),
            entry("Ideas/Local AI.md")
        )

        describeVault(SUMMARY, VAULT, notes).toList()
        val map = engine.generated
            .last()
            .first()
            .text
            .substringAfter("Vault:\n")

        val expected = listOf(
            "- Projects (2): Budget 2026, Garden plan",
            "  - Budget 2026: Item, Planned Kitchen, 4500",
            "  - Garden plan: Beds Three raised beds by the fence.",
            "- Journal (2): dated 2026-10-20 to 2026-10-21",
            "- Ideas (1): Local AI",
            "  - Local AI: Run models offline with llama.cpp. [x] Try a 3-bit model"
        )

        val folders = map
            .lines()
            .drop(n = 1)
            .take(6)

        assertEquals(expected, folders)
    }

    // The review of 2026-12-28: over 1,000 notes nothing was looked at, and the model was told nothing was found.
    @Test
    fun `a big vault is checked as a small one is`() = runTest {
        val notes = List(size = 1_200) { entry("Notes/Note $it.md") }
        store.texts[notes.last().file.path] = "See [[Nowhere]]."
        engine.reply = { """{"asks":["better"]}""" }

        describeVault("how could my notes be better?", VAULT, notes).toList()

        val prompt = engine.generated
            .last()
            .first()
            .text

        assertEquals(
            "Found by the app:\n- Link to a note that does not exist in Note 1199: [[Nowhere]]",
            prompt.substringAfter("\n\n")
        )
    }

    // Fresh 19, batch 19a: the launch's date and the kitchen on hold, written only in their properties, were never
    // told in a summary of the vault.
    @Test
    fun `a note's properties but its tags are given beside its name`() = runTest {
        store.texts[RelativePath("Projects/Kitchen.md")] = "# Kitchen\n\nNew counters."

        val kitchen = entry(
            "Projects/Kitchen.md",
            metadata = NoteMetadata.NONE.copy(
                listOf("home"),
                properties = listOf(
                    NoteProperty(
                        "status",
                        PropertyValue.Text("on hold")
                    ),
                    NoteProperty(
                        "tags",
                        PropertyValue.Items(listOf("home"))
                    )
                )
            )
        )

        describeVault(SUMMARY, VAULT, listOf(kitchen)).toList()
        val map = engine.generated
            .last()
            .first()
            .text

        assertEquals(
            true,
            "  - Kitchen (status: on hold): New counters." in map
        )
    }

    @Test
    fun `an overview has room to tell its map again, within the model's context`() = runTest {
        val notes = (1..40).map { entry("Recipes/Recipe $it.md") }

        notes.forEach {
            store.texts[it.file.path] = "Two cups of flour, a pinch of salt and warm water, mixed and rested."
        }

        describeVault(SUMMARY, VAULT, notes).toList()
        val prompt = engine.generated.last().joinToString("\n") { it.text }
        val room = engine.options.last().maxTokens

        // Each note's words told again take more than the 600 tokens an overview of names had.
        assertEquals(
            listOf(true, true),
            listOf(room > 900, engine.countTokens(text = prompt) + room <= 4096)
        )
    }

    // Fresh 19, batch 21i: the launch was told as "status: active", its first property, and never when it is due.
    @Test
    fun `when a note is due is given before its other properties`() = runTest {
        store.texts[RelativePath("Projects/Launch.md")] = "The first release."

        val properties = listOf("status" to "active", "due" to "2026-11-15").map { (key, value) ->
            NoteProperty(
                key,
                PropertyValue.Text(value)
            )
        }

        val launch = entry(
            "Projects/Launch.md",
            metadata = NoteMetadata.NONE.copy(properties = properties)
        )

        describeVault(SUMMARY, VAULT, listOf(launch)).toList()

        assertEquals(
            true,
            "  - Launch (due: 2026-11-15; status: active): The first release." in engine
                .generated
                .last()
                .first()
                .text
        )
    }

    // Fresh 25, 2026-12-13: asked for suggestions, the 12B gave a note with text as empty; it is given what is true.
    @Test
    fun `how the vault could be better is told from what the app finds in it`() = runTest {
        store.texts[RelativePath("Projects/Launch.md")] = "- [ ] Send the announcement\n- [x] Book the room"
        store.texts[RelativePath("Embeds.md")] = "See [[Shopping list]] and [[Launch]]."

        val tasks = listOf(
            taskOf("Send the announcement", false, 30),
            taskOf("Book the room", true, 1)
        )

        val launch = entry(
            "Projects/Launch.md",
            metadata = NoteMetadata.NONE.copy(tasks = tasks)
        )

        val notes = listOf(launch, entry("Embeds.md"))
        val question = "give me good suggestions to improve my vault"
        engine.reply = { "{\"asks\": \"better\"}" }
        describeVault(question, VAULT, notes).toList()
        val prompt = engine.generated
            .last()
            .first()
            .text
        val found = prompt.substringAfter("Found by the app:\n")

        val expected = "- Open task past its date 2026-10-30 in Launch: Send the announcement\n" +
            "- Link to a note that does not exist in Embeds: [[Shopping list]]"

        assertEquals(expected, found)
    }

    // Fresh 25, batch 20i: asked for disagreements, the 12B made one up between two notes that agree; the code finds
    // a task linking a note checked unlike its checkbox property, and nothing where they agree.
    // The tasks' text has no brackets, as the scan reads "- [ ] [[Deep Work]]".
    @Test
    fun `a task checked unlike the note it links to is found by the app`() = runTest {
        val tasks = listOf(
            NoteTask(0, 0, "Deep Work", false),
            NoteTask(0, 0, "Dune", true)
        )

        val notes = listOf(
            entry(
                "Books/Reading list.md",
                metadata = NoteMetadata.NONE.copy(tasks = tasks)
            ),
            bookOf("Deep Work", true),
            bookOf("Dune", true)
        )

        notes.forEach { store.texts[it.file.path] = "# ${it.file.path.nameWithoutExtension}" }
        val question = "give me good suggestions to improve my vault"
        engine.reply = { "{\"asks\": \"better\"}" }
        describeVault(question, VAULT, notes).toList()
        val prompt = engine.generated
            .last()
            .first()
            .text
        val found = prompt.substringAfter("Found by the app:\n")

        assertEquals(
            "- Task [[Deep Work]] unchecked in Reading list, while Deep Work has finished: true",
            found
        )
    }

    // Held-out 14 and fresh 22, batch 20p: what the overview shows, while written and at its end, went unfiltered.
    @Test
    fun `an overview shows no line sending a note to the folder it is in`() = runTest {
        val notes = listOf(entry("Books/Reading list.md"), entry("Home.md"))

        val replies = ArrayDeque(listOf("{\"asks\": \"folders\"}", "Move Home to Projects\nMove Reading list to Books"))

        engine.reply = { replies.removeFirst() }

        val steps = describeVault(
            "how would you organize my folders?",
            VAULT,
            notes
        ).toList()

        val done = steps.last() as AnswerStep.Done
        assertEquals("Move Home to Projects", done.answer.text)
    }

    private fun bookOf(name: String, isFinished: Boolean): NoteEntry {
        val finished = NoteProperty(
            "finished",
            PropertyValue.Checkbox(isFinished)
        )

        val metadata = NoteMetadata.NONE.copy(properties = listOf(finished))
        return entry("Books/$name.md", metadata = metadata)
    }

    private fun taskOf(text: String, isDone: Boolean, day: Int): NoteTask = NoteTask(
        0,
        0,
        text,
        isDone,
        date = CalendarDate(2026, 10, day)
    )

    private companion object {
        const val SUMMARY = "summarize my vault"
    }
}
