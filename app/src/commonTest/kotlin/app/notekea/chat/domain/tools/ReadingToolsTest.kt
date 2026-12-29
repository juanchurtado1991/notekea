package app.notekea.chat.domain.tools

import app.notekea.chat.domain.FakeActionRunner
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.lookup.ReadTool
import app.notekea.chat.domain.tools.reading.DigestTool
import app.notekea.chat.domain.tools.reading.LinksTool
import app.notekea.chat.domain.tools.reading.ListTool
import app.notekea.chat.domain.tools.reading.OutlineTool
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.writing.TextParts
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteFixtures.tags
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The tools that read no more than is needed: a long note seen by its outline and read by its section, a folder listed,
 * a note's links, and long documents digested outside the turn's context.
 */
class ReadingToolsTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val cache = NoteTextCache(store)

    private val lease = RelativePath("Home/Lease.md")
    private val arepas = RelativePath("Recipes/Arepas.md")
    private val soup = RelativePath("Recipes/Soup.md")

    private val context = ToolContext(
        VAULT,
        listOf(
            entry(
                lease.value,
                3_000,
                NoteMetadata.NONE.copy(
                    tasks = listOf(true, false, false).map {
                        NoteTask(0, 0, "Call Ana", it)
                    }
                )
            ),
            entry(arepas.value, 2_000, tags("latin")),
            entry(
                soup.value,
                1_000,
                NoteMetadata.NONE.copy(
                    properties = listOf(
                        NoteProperty(
                            "serves",
                            PropertyValue.Text("4")
                        )
                    )
                )
            )
        ),
        TurnTask("what does the lease say about ending it?"),
        null
    )

    private suspend fun said(
        tool: ChatTool,
        vararg arguments: Pair<String, String>
    ): String = replyOf(tool, context, *arguments)

    @Test
    fun `an outline gives a note's headings, nested, with the words each part holds`() = runTest {
        store.texts[lease] = LEASE
        val outline = said(OutlineTool(cache), "note" to "Lease")

        assertEquals(
            listOf(
                "outline \"Lease\" (30 words):",
                "- (before the first heading)",
                "- Lease",
                "  - Rent (8 words)",
                "  - Ending it",
                "- Contacts"
            ),
            outline.lines().mapIndexed { index, line ->
                val isKept = index == 0 || "Rent" in line
                if (isKept) line else line.substringBeforeLast(" (")
            }
        )
    }

    // Suite 40, batch 20u: the callout the kitchen waits on was read past. Whole or by a section, it reads as prose.
    @Test
    fun `a note read gives its callouts as prose, whole or by a section`() = runTest {
        val read = ReadTool(cache)
        store.texts[arepas] = "# Arepas\n\n> [!warning] Waiting\n> No flour left."
        store.texts[lease] = "$LONG_LEASE\n# Notice\n\n> [!warning] Waiting\n> No flour left."

        val replies = listOf(
            said(read, "note" to "Arepas"),
            said(read, "note" to "Lease", "section" to "Notice")
        )

        assertEquals(
            listOf(true, true),
            replies.map { reply ->
                "\nWaiting: No flour left." in reply && "[!warning]" !in reply
            }
        )
    }

    @Test
    fun `a long note is read by a section, its subsections with it, and a section it lacks gets its headings`() =
        runTest {
            store.texts[lease] = LONG_LEASE
            val read = ReadTool(cache)
            val rent = said(read, "note" to "Lease", "section" to "rent")
            val whole = said(read, "note" to "Lease", "section" to "## Lease")
            val none = said(read, "note" to "Lease", "section" to "Deposit")

            assertEquals(
                listOf(
                    true,
                    false,
                    true,
                    "read \"Lease\": no section \"Deposit\". Its headings: Lease, Rent, Ending it, Contacts, " +
                        "Archive.",
                    listOf(lease)
                ),
                listOf(
                    rent.startsWith("read \"Lease\", section \"Rent\" (8 words):") && "950 euros" in rent,
                    "60 days" in rent,
                    "950 euros" in whole &&
                        "60 days" in whole &&
                        "Ana" !in whole,
                    none,
                    context.reads.read
                )
            )
        }

    // The loop's dev run, 2026-11-19: Sprint 44 read by "Highlights" hid the points written above it.
    @Test
    fun `a section of a short note is the whole note`() = runTest {
        store.texts[lease] = LEASE
        val rent = said(ReadTool(cache), "note" to "Lease", "section" to "rent")

        assertEquals(
            true,
            "Intro line." in rent && "Ana" in rent
        )
    }

    @Test
    fun `a folder or a tag is listed by name with its properties, and with neither the last changed first`() = runTest {
        val list = ListTool(FakeActionRunner())

        assertEquals(
            listOf(
                "list, 2 notes in \"recipes\":\nRecipes/Arepas (#latin)\nRecipes/Soup (serves)",
                "list, 1 notes tagged latin:\nRecipes/Arepas (#latin)",
                "list, 3 notes changed last:\nHome/Lease (2 open tasks)\nRecipes/Arepas (#latin)\n" +
                    "Recipes/Soup (serves)",
                "list: no note in \"Trips\".",
                // A tag asked as a folder, and a folder asked as a tag.
                "list, 1 notes tagged latin:\nRecipes/Arepas (#latin)",
                "list, 2 notes in \"Recipes\":\nRecipes/Arepas (#latin)\nRecipes/Soup (serves)",
                "list: no note in \"Tags/latin\"."
            ),
            listOf(
                said(list, "folder" to "recipes"),
                said(list, "tag" to "latin"),
                said(list),
                said(list, "folder" to "Trips"),
                said(list, "folder" to "#latin"),
                said(list, "tag" to "Recipes"),
                said(list, "folder" to "Tags/latin")
            )
        )
    }

    @Test
    fun `a note's links are the notes it links to and the ones that link to it`() = runTest {
        store.texts[lease] = "See [[Arepas]] for the dinner."
        store.texts[arepas] = "Corn flour."
        store.texts[soup] = "Goes with [[Lease]]? No: with [[Arepas]]."

        val links = LinksTool(
            cache,
            JetBrainsMarkdownLinkFinder(),
            FakeActionRunner()
        )

        assertEquals(
            listOf(
                "links \"Arepas\":\nIt links to: no note\nLinked from: Home/Lease, Recipes/Soup",
                "links \"Lease\":\nIt links to: Recipes/Arepas\nLinked from: Recipes/Soup",
                "links \"Tacos\": no note of that name."
            ),
            listOf(
                said(links, "note" to "Arepas"),
                said(links, "note" to "Lease"),
                said(links, "note" to "Tacos")
            )
        )
    }

    @Test
    fun `a long note is digested part by part in calls of their own, and counts as read`() = runTest {
        val long = (1..6)
            .joinToString("\n\n") { "A fact about the lease. ".repeat(100) }

        store.texts[lease] = long
        engine.reply = { "It can be ended with 60 days of notice." }

        val digest = said(
            DigestTool(engine, cache),
            "notes" to "Lease\nTacos",
            "question" to "how is it ended?"
        )

        val parts = TextParts.of(long).size

        assertEquals(
            listOf(true, true, parts, true, listOf(lease)),
            listOf(
                digest.startsWith("digest \"Lease\" ($parts parts read):\nIt can be ended"),
                digest.endsWith("digest \"Tacos\": no note of that name."),
                engine.generated.size,
                engine.generated.all { messages ->
                    "how is it ended?" in messages.last().text
                },
                context.reads.read
            )
        )
    }

    // Suite3 26 (2026-12-11): "summarize all my book notes" gave no book its author nor its rating, which only the
    // properties hold. A digest gives them as written, as read does, its text empty too.
    @Test
    fun `a digest gives the note's properties as written`() = runTest {
        store.texts[soup] = "Tomatoes roasted with garlic."
        engine.reply = { "Roasted tomatoes." }

        val digest = said(
            DigestTool(engine, cache),
            "notes" to "Soup",
            "question" to "summarize it"
        )

        store.texts[soup] = ""

        // Read afresh: the cache keeps the text it read.
        val empty = said(
            DigestTool(engine, NoteTextCache(store)),
            "notes" to "Soup",
            "question" to "summarize it"
        )

        assertEquals(
            listOf(
                "digest \"Soup\" (1 parts read):\nserves: 4\nRoasted tomatoes.",
                "digest \"Soup\": it holds no text.\nserves: 4\n"
            ),
            listOf(digest, empty)
        )
    }

    // The code review of 2026-11-22: the same notes asked another question had the same key, and were not read.
    @Test
    fun `a digest of the same notes with another question is another call`() = runTest {
        val digest = DigestTool(engine, cache)

        val registry = ToolRegistry(listOf(digest))

        val keys = listOf("how is it ended?", "how is it ended?", "who signed it?").map {
            registry.keyOf(
                ToolCall(
                    digest.name,
                    mapOf(
                        "notes" to "Lease",
                        "question" to it
                    )
                ),
                context
            )
        }

        assertEquals(
            listOf(true, false),
            listOf(keys[0] == keys[1], keys[0] == keys[2])
        )
    }

    // The list took a top folder with every other of its name, where counting took it alone (2026-12-21).
    @Test
    fun `a folder is listed by the last names of its path, and the one at the whole path alone`() = runTest {
        val list = ListTool(FakeActionRunner())

        val nested = ToolContext(
            VAULT,
            listOf("Work/Projects/Web/Site.md", "Archive/Old.md", "2025/Archive/Older.md").map { entry(it) },
            TurnTask("what is there?"),
            null
        )

        assertEquals(
            listOf(
                "list, 1 notes in \"Projects/Web\":\nWork/Projects/Web/Site",
                "list, 1 notes in \"Archive\":\nArchive/Old"
            ),
            listOf(
                replyOf(list, nested, "folder" to "Projects/Web"),
                replyOf(list, nested, "folder" to "Archive")
            )
        )
    }

    // The review of 2026-12-28: a tag beside a folder was left out, and two folders of one name were listed as one.
    @Test
    fun `a folder and a tag are listed together, and a folder's name two share is asked`() = runTest {
        val list = ListTool(FakeActionRunner())

        val books = ToolContext(
            VAULT,
            listOf(
                entry("Boeken/Dune.md", metadata = tags("gelezen")),
                entry("Boeken/Emma.md"),
                entry("Werk/Web/Site.md", metadata = tags("gelezen")),
                entry("Archief/Web/Oud.md")
            ),
            TurnTask("welke boeken heb ik gelezen?"),
            null
        )

        assertEquals(
            listOf(
                "list, 1 notes in \"Boeken\", tagged gelezen:\nBoeken/Dune (#gelezen)",
                "list: 2 folders are named \"Web\" (Werk/Web, Archief/Web). Call list with the whole path of the " +
                    "one the task means, or with each when it means them all."
            ),
            listOf(
                replyOf(list, books, "folder" to "Boeken", "tag" to "gelezen"),
                replyOf(list, books, "folder" to "Web")
            )
        )
    }

    // The review of 2026-12-28: with a folder too, the untagged notes of the whole vault were given.
    @Test
    fun `the notes with no tag of a folder are those of it alone`() = runTest {
        val runner = FakeActionRunner()

        val books = ToolContext(
            VAULT,
            listOf(
                entry("Boeken/Dune.md", metadata = tags("gelezen")),
                entry("Boeken/Emma.md"),
                entry("Werk/Site.md")
            ),
            TurnTask("welke boeken hebben geen tag?"),
            null
        )

        val said = replyOf(ListTool(runner), books, "folder" to "Boeken", "tag" to ListTool.NO_TAG)

        assertEquals(
            "list, 1 notes in \"Boeken\", with no tag:\nBoeken/Emma" to emptyList<ActionStep>(),
            said to runner.asked
        )
    }

    private companion object {
        const val LEASE = "Intro line.\n\n# Lease\nSigned in May.\n\n## Rent\nThe rent is 950 euros a month.\n\n" +
            "## Ending it\nEither side may end it with 60 days of notice.\n\n# Contacts\nAna, the landlord."

        val LONG_LEASE = LEASE + "\n\n# Archive\n" + "An old line of the lease. ".repeat(120)
    }
}
