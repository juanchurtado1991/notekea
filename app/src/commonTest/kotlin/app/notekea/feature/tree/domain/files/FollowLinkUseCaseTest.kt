package app.notekea.feature.tree.domain.files

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.ValidateFileNameUseCase
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.CreateNotes
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class FollowLinkUseCaseTest {
    private val operations = FakeNoteFileOperations()
    private val followLink = FollowLinkUseCase(
        CreateNotes.withoutProperties(operations),
        operations,
        ValidateFileNameUseCase(),
        FakeVaultSettingsReader()
    )
    private val notes = setOf(AREPAS, WELCOME, JOURNAL).map { RelativePath(it) }.toSet()

    @Test
    fun `a wiki link opens the note it names, ignoring letter case`() = runTest {
        assertEquals(Outcome.Success(FollowedLink(RelativePath(AREPAS), false)), follow("arepas", LinkKind.WIKI))
    }

    @Test
    fun `a markdown link is read from the linking note's folder, then from the vault root`() = runTest {
        assertEquals(
            listOf(RelativePath(AREPAS), RelativePath(AREPAS)),
            listOf(
                follow(
                    "../Recipes/Arepas.md",
                    LinkKind.MARKDOWN_ANGLE,
                    JOURNAL
                ),
                follow(
                    "Recipes/Arepas.md",
                    LinkKind.MARKDOWN_ANGLE,
                    JOURNAL
                )
            ).map { (it as Outcome.Success).value.path }
        )
    }

    @Test
    fun `a name two notes share opens the closest one and creates nothing`() = runTest {
        val shared = setOf(SOUP_IN_RECIPES, SOUP_IN_ARCHIVE, SOUP_IN_TRAVEL, WELCOME, JOURNAL)
            .map {
                RelativePath(it)
            }.toSet()

        assertEquals(
            listOf(SOUP_IN_RECIPES, SOUP_IN_ARCHIVE, SOUP_IN_RECIPES).map {
                Outcome.Success(FollowedLink(RelativePath(it), false))
            },
            listOf(WELCOME, "Projects/Archive/Ideas.md", JOURNAL).map { source ->
                follow(
                    "Pasta e fagioli",
                    LinkKind.WIKI,
                    source,
                    shared
                )
            }
        )

        assertEquals(emptySet(), operations.existing)
    }

    @Test
    fun `a bare wiki link to a missing note creates it at the vault root`() = runTest {
        val outcome = follow("Café con leche", LinkKind.WIKI, JOURNAL)

        assertEquals(Outcome.Success(FollowedLink(RelativePath("Café con leche.md"), true)), outcome)
    }

    @Test
    fun `a wiki link with a folder creates the note there, folders too, and then opens it`() = runTest {
        val created = follow("Ideas/2026/Café", LinkKind.WIKI)

        val path = RelativePath("Ideas/2026/Café.md")

        val again = follow(
            "Ideas/2026/Café",
            LinkKind.WIKI,
            notes = notes + path
        )

        assertEquals(
            FollowedLink(path = path, isNew = true) to FollowedLink(path, false),
            (created as Outcome.Success).value to (again as Outcome.Success).value
        )

        assertEquals(
            setOf(
                RelativePath("Ideas"),
                RelativePath("Ideas/2026"),
                path
            ),
            operations.existing
        )
    }

    @Test
    fun `a note on the disk the tree does not know yet is opened, not made twice`() = runTest {
        val synced = listOf("New idea.md", "Ideas/2026/Café.md").map { RelativePath(it) }
        operations.existing += synced

        assertEquals(
            synced.map { Outcome.Success(FollowedLink(it, false)) } to synced,
            listOf("new idea", "Ideas/2026/Café").map { follow(it, LinkKind.WIKI) } to
                operations.existing.filter { it.isMarkdown }
        )
    }

    @Test
    fun `dots and a leading slash are read as paths, to open a note and to create one`() = runTest {
        val opened = listOf(
            follow("./Arepas", LinkKind.WIKI, "Recipes/Soup.md"),
            follow("../Recipes/Arepas", LinkKind.WIKI, JOURNAL),
            follow("/Recipes/Arepas", LinkKind.WIKI)
        )

        val created = listOf(
            follow("./New", LinkKind.WIKI, "Recipes/Soup.md"),
            follow("../Other", LinkKind.WIKI, "Recipes/Soup.md"),
            follow("/Recipes/Rooted", LinkKind.WIKI, JOURNAL)
        )

        assertEquals(
            List(3) {
                FollowedLink(RelativePath(AREPAS), false)
            },
            opened.map { (it as Outcome.Success).value }
        )

        assertEquals(
            listOf("Recipes/New.md", "Other.md", "Recipes/Rooted.md"),
            created.map { (it as Outcome.Success).value.path.value }
        )
    }

    @Test
    fun `a link that leaves the vault or cannot be a file creates nothing`() = runTest {
        val refused = listOf(
            "..\\..\\evil",
            "../../evil",
            "a/../../../evil",
            "a:b",
            "folder\\evil"
        ).map { follow(it, LinkKind.WIKI, JOURNAL) }

        assertEquals(List(5) { Outcome.Failure(NotesError.InvalidName) }, refused)

        assertEquals(Outcome.Failure(NotesError.HiddenName), follow(".obsidian/evil", LinkKind.WIKI))

        assertEquals(emptySet(), operations.existing)
    }

    @Test
    fun `a markdown link to a missing file is reported, nothing is created`() = runTest {
        assertEquals(
            Outcome.Failure(NotesError.EntryMissing("Missing.md")),
            follow("Missing.md", LinkKind.MARKDOWN_ANGLE)
        )

        assertEquals(emptySet(), operations.existing)
    }

    @Test
    fun `a folder another app made meanwhile is used`() = runTest {
        operations.takenOnCreate += RelativePath("Ideas")

        assertEquals(
            Outcome.Success(FollowedLink(RelativePath("Ideas/Café.md"), true)),
            follow("Ideas/Café", LinkKind.WIKI)
        )
    }

    @Test
    fun `a link to a file of the vault opens it, and one to a file it lacks is reported and makes no note`() = runTest {
        val files = setOf("Recipes/menu.zip", "Recipes/menu.pdf").map { RelativePath(it) }.toSet()

        val opened = listOf(
            follow("menu.zip", LinkKind.WIKI, attachments = files),
            follow("menu.pdf", LinkKind.MARKDOWN_ENCODED, AREPAS, attachments = files)
        )

        assertEquals(
            listOf("Recipes/menu.zip", "Recipes/menu.pdf").map {
                Outcome.Success(FollowedLink(RelativePath(it), false))
            },
            opened
        )

        assertEquals(Outcome.Failure(NotesError.EntryMissing("menu.zip")), follow("menu.zip", LinkKind.WIKI))

        assertEquals(emptySet(), operations.existing)
    }

    @Test
    fun `a note with a dot in its name opens, and one without an extension's letters is created`() = runTest {
        val node = RelativePath("Node.js.md")

        assertEquals(
            listOf(FollowedLink(node, false), FollowedLink(RelativePath("Release 1.2.md"), true)),
            listOf(
                follow("Node.js", LinkKind.WIKI, notes = notes + node),
                follow("Release 1.2", LinkKind.WIKI)
            ).map { (it as Outcome.Success).value }
        )
    }

    private suspend fun follow(
        target: String,
        kind: LinkKind,
        source: String = WELCOME,
        notes: Set<RelativePath> = this.notes,
        attachments: Set<RelativePath> = emptySet()
    ): Outcome<FollowedLink, NotesError> = followLink(
        VAULT,
        notes,
        attachments,
        RelativePath(source),
        target,
        kind
    )

    companion object {
        private const val AREPAS = "Recipes/Arepas.md"
        private const val JOURNAL = "Journal/2026-10-20.md"
        private const val SOUP_IN_ARCHIVE = "Projects/Archive/Pasta e fagioli.md"
        private const val SOUP_IN_RECIPES = "Recipes/Pasta e fagioli.md"
        private const val SOUP_IN_TRAVEL = "Travel/Pasta e fagioli.md"
        private const val WELCOME = "Welcome.md"
    }
}
