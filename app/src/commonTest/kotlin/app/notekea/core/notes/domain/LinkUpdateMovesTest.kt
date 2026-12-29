package app.notekea.core.notes.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Link updates for moved notes, attachments and names a wiki link cannot hold. */
class LinkUpdateMovesTest {
    private val store = FakeNoteContentStore()
    private val plan = PlanLinkUpdatesUseCase(
        store,
        JetBrainsMarkdownLinkFinder()
    )

    // A4: a moved note's relative links kept pointing from its old folder, and broke.
    @Test
    fun `a moved note's own relative links are rewritten from its new folder, the rest left as written`() = runTest {
        store.texts[path(MOVED)] = "[x](../Recipes/Arepas.md) and [[./Plan]] and [[Arepas]]"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(DAY), path("Journal/Plan.md"), path(AREPAS)),
            emptySet(),
            path(DAY),
            path(MOVED)
        )

        assertEquals(
            "[x](../../Recipes/Arepas.md) and [[../../Journal/Plan]] and [[Arepas]]",
            rewrites.single().updated
        )
    }

    @Test
    fun `links to a top-level note renamed as one of the linking note's folder still lead to it`() = runTest {
        store.texts[path(DAY)] = "[[Home]] ![[Home#Steps|steps]] [x](Home.md) [[./Plan]]"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(DAY), path("Journal/Plan.md"), path("Home.md")),
            emptySet(),
            path("Home.md"),
            path("Plan.md")
        )

        assertEquals(
            "[[../Plan]] ![[../Plan#Steps|steps]] [x](../Plan.md) [[./Plan]]",
            rewrites.single().updated
        )
    }

    @Test
    fun `a link that a renamed or moved note would take over is written to lead where it did`() = runTest {
        store.texts[path(DAY)] = "[[Home]] [[Home#Steps|steps]] [x](Home.md) [[Arepas]]"
        val others = setOf(path(DAY), path("Home.md"), path(AREPAS))

        val rewrites = listOf("Journal/Plan.md", "Recipes/Home.md").map { from ->
            planLinkUpdates(VAULT, others + path(from), emptySet(), path(from), path("Journal/Home.md"))
        }

        val expected = "[[../Home]] [[../Home#Steps|steps]] [x](../Home.md) [[Arepas]]"
        assertEquals(List(2) { expected }, rewrites.map { it.single().updated })
    }

    // Only the notes naming the moved folder were looked at, so [[Plan]] went on to open the one it brought closer.
    @Test
    fun `a link by name still opens its note when a moved folder brings another of that name closer`() = runTest {
        store.texts[path("Index.md")] = "[[Plan]] and [[Arepas]]"

        val rewrites = planLinkUpdates(
            VAULT,
            listOf("Index.md", "Work/Plans/Plan.md", "Old/2023/Drafts/Plan.md", AREPAS).map { path(it) }.toSet(),
            emptySet(),
            path("Old/2023/Drafts"),
            path("Drafts")
        )

        assertEquals("[[Work/Plans/Plan]] and [[Arepas]]", rewrites.single().updated)
    }

    @Test
    fun `a link by name still opens its note when that note or its folder moves further away`() = runTest {
        store.texts[path("Index.md")] = "[[Plan]]"
        val notes = listOf("Index.md", "Drafts/Plan.md", "Work/Plans/Plan.md").map { path(it) }.toSet()

        val moves = listOf("Drafts" to "Old/2023/Drafts", "Drafts/Plan.md" to "Old/2023/Drafts/Plan.md")

        val rewrites = moves.map { (from, to) ->
            planLinkUpdates(VAULT, notes, emptySet(), path(from), path(to)).map { it.updated }
        }

        assertEquals(List(2) { listOf("[[Old/2023/Drafts/Plan]]") }, rewrites)
    }

    // A5: links and embeds to a renamed picture were left pointing at the old name.
    @Test
    fun `links and embeds to a renamed attachment follow it`() = runTest {
        store.texts[path(WELCOME)] = "![[pic.png]] ![](assets/pic.png) ![[assets/pic.png|200]]"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(WELCOME)),
            setOf(path(PIC)),
            path(PIC),
            path("assets/photo.png")
        )

        assertEquals(
            "![[photo.png]] ![](assets/photo.png) ![[assets/photo.png|200]]",
            rewrites.single().updated
        )
    }

    // A5: a renamed folder of attachments left the links into it pointing at the old folder.
    @Test
    fun `links and embeds into a renamed folder of attachments follow it, a bare name left as written`() = runTest {
        store.texts[path(WELCOME)] = "![[assets/pic.png]] ![](assets/pic.png) [doc](assets/a.pdf) ![[pic.png]]"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(WELCOME)),
            setOf(path(PIC), path("assets/a.pdf")),
            path("assets"),
            path("media")
        )

        assertEquals(
            "![[media/pic.png]] ![](media/pic.png) [doc](media/a.pdf) ![[pic.png]]",
            rewrites.single().updated
        )
    }

    // A5: a bare name two pictures share was rewritten to the renamed one, which it may not have meant.
    @Test
    fun `a bare name two attachments share is not rewritten, a path to the renamed one is`() = runTest {
        store.texts[path(WELCOME)] = "![[pic.png]] ![[assets/pic.png]]"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(WELCOME)),
            setOf(path(PIC), path("old/pic.png")),
            path(PIC),
            path("assets/photo.png")
        )

        assertEquals(
            "![[pic.png]] ![[assets/photo.png]]",
            rewrites.single().updated
        )
    }

    // G4: `[[C# arepas]]` was written, which leads to the heading "arepas" of a note "C".
    @Test
    fun `a wiki link to a note renamed with a hash becomes a Markdown link, keeping its embed, heading and alias`() =
        runTest {
            val rewrites = renameArepas(
                "Recipes/C# arepas.md",
                "[[Arepas]] and ![[Arepas#Dough|the dough]]"
            )

            assertEquals(
                "[C# arepas](Recipes/C%23%20arepas.md) and " +
                    "![the dough](Recipes/C%23%20arepas.md#Dough)",
                rewrites.single().updated
            )
        }

    // G5 and G7: a link with no extension was not found, and a leading slash was lost.
    @Test
    fun `a Markdown link with no extension or a leading slash keeps its form`() = runTest {
        val rewrites = renameArepas(
            "Recipes/Arepas reina.md",
            "[x](Recipes/Arepas) [y](/Recipes/Arepas.md)"
        )

        assertEquals(
            "[x](Recipes/Arepas%20reina) [y](/Recipes/Arepas%20reina.md)",
            rewrites.single().updated
        )
    }

    private suspend fun renameArepas(to: String, text: String): List<NoteRewrite> {
        store.texts[path(WELCOME)] = text

        return planLinkUpdates(
            VAULT,
            setOf(path(AREPAS), path(WELCOME)),
            emptySet(),
            path(AREPAS),
            path(to)
        )
    }

    private suspend fun planLinkUpdates(
        vaultPath: String,
        notes: Set<RelativePath>,
        attachments: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath
    ): List<NoteRewrite> = plan(vaultPath, notes, attachments, from, to).rewrites

    private companion object {
        const val AREPAS = "Recipes/Arepas.md"
        const val DAY = "Journal/Day.md"
        const val MOVED = "Archive/2026/Day.md"
        const val PIC = "assets/pic.png"
        const val WELCOME = "Welcome.md"
    }
}
