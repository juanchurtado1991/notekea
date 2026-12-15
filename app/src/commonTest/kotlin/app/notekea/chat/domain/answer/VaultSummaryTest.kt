package app.notekea.chat.domain.answer

import app.notekea.core.domain.FakeAppDispatchers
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
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A fresh batch's 19, 2026-12-13: "resúmeme todo el vault en pocas líneas" was told from the names alone, "they seem
 * to be recipes", as the map gave the model no note's words. A small vault's map gives each note's first words.
 */
class VaultSummaryTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()

    private val cache = NoteTextCache(contentStore = store)

    private val findings = SuggestionsForChat(
        findSuggestions = FindSuggestionsUseCase(
            linkFinder = JetBrainsMarkdownLinkFinder(),
            mentionFinder = JetBrainsMarkdownMentionFinder()
        ),
        vaultSettingsReader = FakeVaultSettingsReader(),
        localCalendar = FakeLocalCalendar(),
        clock = FixedClock,
        dispatchers = FakeAppDispatchers(dispatcher = Dispatchers.Unconfined)
    )

    private val describeVault = DescribeVaultUseCase(
        llmEngine = engine,
        noteTextCache = cache,
        vaultFindings = findings
    )

    @Test
    fun `a small vault is mapped with each note's first words, its marks left out`() = runTest {
        val plan =
            "---\nstatus: planning\n---\n# Garden plan\n\n> [!info] Beds\n> Three raised beds by the fence."

        val budget = "# Budget 2026\n\n| Item | Planned |\n|---|---|\n| Kitchen | 4500 |"

        val idea =
            "![[Pasted image.png]]\n```kotlin\nfun main() {}\n```\n**Run** models <b>offline</b> with " +
                "[llama.cpp](https://github.com/ggml-org/llama.cpp).\n\n---\n- [x] Try a 3-bit model"

        store.texts[RelativePath(value = "Ideas/Local AI.md")] = idea
        store.texts[RelativePath(value = "Projects/Garden plan.md")] = plan
        store.texts[RelativePath(value = "Projects/Budget 2026.md")] = budget

        val notes = listOf(
            entry(path = "Projects/Garden plan.md"),
            entry(path = "Projects/Budget 2026.md"),
            entry(path = "Journal/2026-10-20.md"),
            entry(path = "Journal/2026-10-21.md"),
            entry(path = "Ideas/Local AI.md")
        )

        describeVault(question = SUMMARY, vaultPath = VAULT, notes = notes).toList()
        val map = engine.generated.last().first().text.substringAfter(delimiter = "Vault:\n")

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
            .take(n = 6)

        assertEquals(expected = expected, actual = folders)
    }

    // Fresh 19, batch 19a: the launch's date and the kitchen on hold, written only in their properties, were never
    // told in a summary of the vault.
    @Test
    fun `a note's properties but its tags are given beside its name`() = runTest {
        store.texts[RelativePath(value = "Projects/Kitchen.md")] = "# Kitchen\n\nNew counters."

        val kitchen = entry(
            path = "Projects/Kitchen.md",
            metadata = NoteMetadata.NONE.copy(
                tags = listOf("home"),
                properties = listOf(
                    NoteProperty(
                        key = "status",
                        value = PropertyValue.Text(text = "on hold")
                    ),
                    NoteProperty(
                        key = "tags",
                        value = PropertyValue.Items(items = listOf("home"))
                    )
                )
            )
        )

        describeVault(question = SUMMARY, vaultPath = VAULT, notes = listOf(kitchen)).toList()
        val map = engine.generated.last().first().text

        assertEquals(
            expected = true,
            actual = "  - Kitchen (status: on hold): New counters." in map
        )
    }

    @Test
    fun `an overview has room to tell its map again, within the model's context`() = runTest {
        val notes = (1..40).map { entry(path = "Recipes/Recipe $it.md") }

        notes.forEach {
            store.texts[it.file.path] = "Two cups of flour, a pinch of salt and warm water, mixed and rested."
        }

        describeVault(question = SUMMARY, vaultPath = VAULT, notes = notes).toList()
        val prompt = engine.generated.last().joinToString(separator = "\n") { it.text }
        val room = engine.options.last().maxTokens

        // Each note's words told again take more than the 600 tokens an overview of names had.
        assertEquals(
            expected = listOf(true, true),
            actual = listOf(room > 900, engine.countTokens(text = prompt) + room <= 4096)
        )
    }

    // Fresh 19, batch 21i: the launch was told as "status: active", its first property, and never when it is due.
    @Test
    fun `when a note is due is given before its other properties`() = runTest {
        store.texts[RelativePath(value = "Projects/Launch.md")] = "The first release."

        val properties = listOf("status" to "active", "due" to "2026-11-15").map { (key, value) ->
            NoteProperty(
                key = key,
                value = PropertyValue.Text(text = value)
            )
        }

        val launch = entry(
            path = "Projects/Launch.md",
            metadata = NoteMetadata.NONE.copy(properties = properties)
        )

        describeVault(question = SUMMARY, vaultPath = VAULT, notes = listOf(launch)).toList()

        assertEquals(
            expected = true,
            actual = "  - Launch (due: 2026-11-15; status: active): The first release." in engine
                .generated
                .last()
                .first()
                .text
        )
    }

    // Fresh 25, 2026-12-13: asked for suggestions, the 12B gave a note with text as empty; it is given what is true.
    @Test
    fun `how the vault could be better is told from what the app finds in it`() = runTest {
        store.texts[RelativePath(value = "Projects/Launch.md")] = "- [ ] Send the announcement\n- [x] Book the room"
        store.texts[RelativePath(value = "Embeds.md")] = "See [[Shopping list]] and [[Launch]]."

        val tasks = listOf(
            taskOf(text = "Send the announcement", isDone = false, day = 30),
            taskOf(text = "Book the room", isDone = true, day = 1)
        )

        val launch = entry(
            path = "Projects/Launch.md",
            metadata = NoteMetadata.NONE.copy(tasks = tasks)
        )

        val notes = listOf(launch, entry(path = "Embeds.md"))
        val question = "give me good suggestions to improve my vault"
        engine.reply = { "{\"asks\": \"better\"}" }
        describeVault(question = question, vaultPath = VAULT, notes = notes).toList()
        val prompt = engine.generated.last().first().text
        val found = prompt.substringAfter(delimiter = "Found by the app:\n")

        val expected = "- Open task past its date 2026-10-30 in Launch: Send the announcement\n" +
            "- Link to a note that does not exist in Embeds: [[Shopping list]]"

        assertEquals(expected = expected, actual = found)
    }

    // Fresh 25, batch 20i: asked for disagreements, the 12B made one up between two notes that agree; the code finds
    // a task linking a note checked unlike its checkbox property, and nothing where they agree.
    @Test
    fun `a task checked unlike the note it links to is found by the app`() = runTest {
        val tasks = listOf(
            NoteTask(stateIndex = 0, endIndex = 0, text = "[[Deep Work]]", isDone = false),
            NoteTask(stateIndex = 0, endIndex = 0, text = "[[Dune]]", isDone = true)
        )

        val notes = listOf(
            entry(
                path = "Books/Reading list.md",
                metadata = NoteMetadata.NONE.copy(tasks = tasks)
            ),
            bookOf(name = "Deep Work", isFinished = true),
            bookOf(name = "Dune", isFinished = true)
        )

        notes.forEach { store.texts[it.file.path] = "# ${it.file.path.nameWithoutExtension}" }
        val question = "give me good suggestions to improve my vault"
        engine.reply = { "{\"asks\": \"better\"}" }
        describeVault(question = question, vaultPath = VAULT, notes = notes).toList()
        val prompt = engine.generated.last().first().text
        val found = prompt.substringAfter(delimiter = "Found by the app:\n")

        assertEquals(
            expected = "- Task [[Deep Work]] unchecked in Reading list, while Deep Work has finished: true",
            actual = found
        )
    }

    // Held-out 14 and fresh 22, batch 20p: what the overview shows, while written and at its end, went unfiltered.
    @Test
    fun `an overview shows no line sending a note to the folder it is in`() = runTest {
        val notes = listOf(entry(path = "Books/Reading list.md"), entry(path = "Home.md"))

        val replies =
            ArrayDeque(listOf("{\"asks\": \"folders\"}", "Move Home to Projects\nMove Reading list to Books"))

        engine.reply = { replies.removeFirst() }

        val steps = describeVault(
            question = "how would you organize my folders?",
            vaultPath = VAULT,
            notes = notes
        ).toList()

        val done = steps.last() as AnswerStep.Done
        assertEquals(expected = "Move Home to Projects", actual = done.answer.text)
    }

    // Suite3 33, batches 13 to 17 and again with each word changed: one folder was asked for, and all were laid out.
    @Test
    fun `a layout asked for one folder is told from that folder's notes alone`() = runTest {
        engine.reply = { "{\"asks\": \"folders\"}" }

        val notes = listOf(
            entry(path = "Meetings/Vendor call.md"),
            entry(path = "Meetings/2026/Kickoff.md"),
            entry(path = "Recipes/Arepas.md")
        )

        describeVault(
            question = "sugiéreme una mejor forma de organizar Meetings",
            vaultPath = VAULT,
            notes = notes
        ).toList()

        val given = engine.generated.last().first().text

        assertEquals(
            expected = listOf(true, true, false),
            actual = listOf("Vendor call" in given, "Kickoff" in given, "Arepas" in given)
        )
    }

    @Test
    fun `a layout that names no folder, or two, is told from the whole vault`() = runTest {
        engine.reply = { "{\"asks\": \"folders\"}" }

        val notes =
            listOf(entry(path = "Meetings/Vendor call.md"), entry(path = "Recipes/Arepas.md"))

        val questions = listOf("how would you organize my vault?", "organize Meetings and Recipes")

        val isWhole = questions.map { question ->
            describeVault(question = question, vaultPath = VAULT, notes = notes).toList()
            val given = engine.generated.last().first().text
            "Vendor call" in given && "Arepas" in given
        }

        assertEquals(
            expected = listOf(true, true),
            actual = isWhole
        )
    }

    private fun bookOf(name: String, isFinished: Boolean): NoteEntry {
        val finished = NoteProperty(
            key = "finished",
            value = PropertyValue.Checkbox(isChecked = isFinished)
        )

        val metadata = NoteMetadata.NONE.copy(properties = listOf(finished))
        return entry(path = "Books/$name.md", metadata = metadata)
    }

    private fun taskOf(text: String, isDone: Boolean, day: Int): NoteTask = NoteTask(
        stateIndex = 0,
        endIndex = 0,
        text = text,
        isDone = isDone,
        date = CalendarDate(year = 2026, month = 10, day = day)
    )

    private object FixedClock : Clock {
        override fun now(): Instant = Instant.parse(input = "2026-12-14T12:00:00Z")
    }

    private companion object {
        const val SUMMARY = "summarize my vault"
    }
}
