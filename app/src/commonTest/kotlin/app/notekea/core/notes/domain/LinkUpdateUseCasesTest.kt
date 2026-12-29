package app.notekea.core.notes.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.NoteRewrite
import app.notekea.core.notes.domain.links.PlanLinkUpdatesUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkUpdateUseCasesTest {
    private val store = FakeNoteContentStore()
    private val plan = PlanLinkUpdatesUseCase(
        store,
        JetBrainsMarkdownLinkFinder()
    )
    private val applyLinkUpdates = ApplyLinkUpdatesUseCase(store)

    @Test
    fun `bare links follow a renamed note and keep their alias, heading, embed and extension`() = runTest {
        val rewrites = renameArepas(
            "Try [[Arepas]], [[arepas|the arepas]], ![[Arepas#Dough]] and [[Arepas.md]]."
        )

        assertEquals(
            "Try [[Arepas reina]], [[Arepas reina|the arepas]], ![[Arepas reina#Dough]] " +
                "and [[Arepas reina.md]].",
            rewrites.single().updated
        )
    }

    @Test
    fun `path links stay paths and markdown links keep their base and encoding`() = runTest {
        val rewrites = renameArepas(
            "[[Recipes/Arepas]] [x](../Recipes/Arepas.md) [y](<Recipes/Arepas.md>) " +
                "[z](Recipes/Arepas.md#Dough)",
            "Journal/2026-10-20.md"
        )

        assertEquals(
            "[[Recipes/Arepas reina]] [x](../Recipes/Arepas%20reina.md) [y](<Recipes/Arepas reina.md>) " +
                "[z](Recipes/Arepas%20reina.md#Dough)",
            rewrites.single().updated
        )
    }

    @Test
    fun `a new name shared by another note is written as a path`() = runTest {
        store.texts[path("Ideas/Arepas reina.md")] = "# Another note with that name"

        val rewrites = renameArepas(
            "[[Arepas]]",
            others = setOf(path("Ideas/Arepas reina.md"))
        )

        assertEquals(
            "[[Recipes/Arepas reina]]",
            rewrites.single().updated
        )
    }

    @Test
    fun `code, other notes and ambiguous names are left alone`() = runTest {
        store.texts[path("Ideas/Arepas.md")] = "# Ideas about arepas"
        val notes = setOf(path(AREPAS), path("Ideas/Arepas.md"), path(SOURCE))
        store.texts[path(SOURCE)] = "`[[Recipes/Arepas]]` [[Pasta e fagioli]] [[Arepas]]"

        val rewrites = planLinkUpdates(
            VAULT,
            notes,
            emptySet(),
            path(AREPAS),
            path(RENAMED)
        )

        assertEquals(emptyList(), rewrites)
    }

    @Test
    fun `a renamed folder rebases path links and leaves bare ones`() = runTest {
        val notes = setOf(path(AREPAS), path(SOURCE))
        store.texts[path(SOURCE)] = "[[Recipes/Arepas]] [[Arepas]] [x](Recipes/Arepas.md)"

        val rewrites = planLinkUpdates(
            VAULT,
            notes,
            emptySet(),
            path("Recipes"),
            path("Cooking")
        )

        assertEquals(
            "[[Cooking/Arepas]] [[Arepas]] [x](Cooking/Arepas.md)",
            rewrites.single().updated
        )
    }

    // Audit: the text was only searched for the name as written, so these links broke without a word.
    @Test
    fun `a link that only holds the name percent-encoded is rewritten, for a note and for a folder`() = runTest {
        val note = "Travel/My Note.md"
        store.texts[path(SOURCE)] = "[x](Travel/My%20Note.md) [y](My%20Folder/a.md)"
        val notes = setOf(path(note), path("My Folder/a.md"), path(SOURCE))

        val renamedNote = planLinkUpdates(
            VAULT,
            notes,
            emptySet(),
            path(note),
            path("Travel/New.md")
        )

        val renamedFolder = planLinkUpdates(
            VAULT,
            notes,
            emptySet(),
            path("My Folder"),
            path("Other")
        )

        assertEquals(
            listOf(
                "[x](Travel/New.md) [y](My%20Folder/a.md)",
                "[x](Travel/My%20Note.md) [y](Other/a.md)"
            ),
            (renamedNote + renamedFolder).map { it.updated }
        )
    }

    @Test
    fun `a link in a table follows a rename and keeps its escaped bar`() = runTest {
        val rewrites = renameArepas("| [[Arepas\\|the arepas]] | x |")

        assertEquals(
            "| [[Arepas reina\\|the arepas]] | x |",
            rewrites.single().updated
        )
    }

    @Test
    fun `a note's links to itself follow it, read from its new path`() = runTest {
        store.texts[path(RENAMED)] = "Back to [[#Dough]] and [[Arepas#Filling]]"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(AREPAS)),
            emptySet(),
            path(AREPAS),
            path(RENAMED)
        )

        assertEquals(
            path(RENAMED) to "Back to [[#Dough]] and [[Arepas reina#Filling]]",
            rewrites.single().let {
                it.path to it.updated
            }
        )
    }

    @Test
    fun `only notes unchanged since planning are written, each with its text before`() = runTest {
        val rewrites = listOf("A.md", "B.md", "C.md").map { name ->
            store.texts[path(name)] = "[[Arepas]]"

            NoteRewrite(
                path(name),
                "[[Arepas]]",
                "[[Arepas reina]]"
            )
        }

        store.texts[path("B.md")] = "[[Arepas]] edited meanwhile"
        store.refused += path("C.md")

        val result = applyLinkUpdates(VAULT, rewrites)

        assertEquals(
            LinkUpdateResult(
                listOf(path("A.md")),
                listOf(path("B.md"), path("C.md"))
            ),
            result
        )

        assertEquals(
            listOf("[[Arepas reina]]", "[[Arepas]] edited meanwhile", "[[Arepas]]"),
            listOf("A.md", "B.md", "C.md").map { store.texts.getValue(path(it)) }
        )
    }

    @Test
    fun `one note's rewrite comes back written, and null when the note changed or was refused`() = runTest {
        val rewrites = listOf("A.md", "B.md", "C.md").map { name ->
            store.texts[path(name)] = "- [ ] Buy flour"

            NoteRewrite(
                path(name),
                "- [ ] Buy flour",
                "- [x] Buy flour"
            )
        }

        store.texts[path("B.md")] = "- [ ] Buy flour and cheese"
        store.refused += path("C.md")

        assertEquals(
            listOf(rewrites[0], null, null),
            rewrites.map {
                applyLinkUpdates.ifUnchanged(VAULT, it)
            }
        )

        assertEquals(
            listOf("- [x] Buy flour", "- [ ] Buy flour and cheese", "- [ ] Buy flour"),
            listOf("A.md", "B.md", "C.md").map { store.texts.getValue(path(it)) }
        )
    }

    // The code review of 2026-12-11: in angle brackets the "#" of the new name started the heading, so the link
    // led to "C".
    @Test
    fun `an angle link to a note renamed with a hash is written encoded, its heading kept`() = runTest {
        store.texts[path(SOURCE)] =
            "[see](<Recipes/Arepas.md>) [h](<Recipes/Arepas.md#Dough step> \"T\")"

        val rewrites = planLinkUpdates(
            VAULT,
            setOf(path(AREPAS), path(SOURCE)),
            emptySet(),
            path(AREPAS),
            path("Recipes/C# basics.md")
        )

        assertEquals(
            "[see](Recipes/C%23%20basics.md) [h](Recipes/C%23%20basics.md#Dough%20step \"T\")",
            rewrites.single().updated
        )
    }

    private suspend fun renameArepas(
        source: String,
        sourcePath: String = SOURCE,
        others: Set<RelativePath> = emptySet()
    ): List<NoteRewrite> {
        store.texts[path(sourcePath)] = source

        return planLinkUpdates(
            VAULT,
            setOf(path(AREPAS), path(sourcePath)) + others,
            emptySet(),
            path(AREPAS),
            path(RENAMED)
        )
    }

    private suspend fun planLinkUpdates(
        vaultPath: String,
        notes: Set<RelativePath>,
        attachments: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath
    ): List<NoteRewrite> = plan(vaultPath, notes, attachments, from, to).rewrites

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val RENAMED = "Recipes/Arepas reina.md"
        private const val SOURCE = "Welcome.md"
    }
}
