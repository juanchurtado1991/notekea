package app.notekea.tree.domain

import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteFixtures
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import kotlin.test.Test
import kotlin.test.assertEquals

class FlattenTreeUseCaseTest {
    private val flattenTree = FlattenTreeUseCase(NaturalNameComparator())
    private val tree = listOf(
        entry("Welcome.md", 30L),
        entry("Projects/Garden/Tomato plan.md"),
        entry("Projects/Roadmap.md"),
        entry("Journal/2026-10-10.md", 10L),
        entry("Journal/2026-10-9.md", 20L)
    ).fold(initial = VaultTree.EMPTY) { tree, note -> tree.withNote(note) }
        .withFolder(RelativePath("Empty"))

    @Test
    fun `collapsed folders show their recursive note count and hide their content`() {
        assertEquals(
            listOf(
                folder("Empty", 0, 0),
                folder("Journal", 0, 2),
                folder("Projects", 0, 2),
                note("Welcome.md", 0)
            ),
            flattenTree(
                tree = tree,
                expandedFolders = emptySet(),
                sort = TreeSort.NAME
            ).map(::withoutDates)
        )
    }

    @Test
    fun `expanded folders list subfolders before notes, at the next depth`() {
        val expanded = setOf(RelativePath("Projects"), RelativePath("Projects/Garden"))

        assertEquals(
            listOf(
                folder("Empty", 0, 0),
                folder("Journal", 0, 2),
                folder("Projects", 0, 2, true),
                folder("Projects/Garden", 1, 1, true),
                note("Projects/Garden/Tomato plan.md", 2),
                note("Projects/Roadmap.md", 1),
                note("Welcome.md", 0)
            ),
            flattenTree(
                tree = tree,
                expandedFolders = expanded,
                sort = TreeSort.NAME
            ).map(::withoutDates)
        )
    }

    @Test
    fun `an expanded folder inside a collapsed one stays hidden`() {
        val rows = flattenTree(
            tree,
            setOf(RelativePath("Projects/Garden")),
            TreeSort.NAME
        )

        assertEquals(4, rows.size)
    }

    @Test
    fun `notes sort naturally by name or most recent first, folders always by name`() {
        val expanded = setOf(RelativePath("Journal"))

        val journalNotes = { sort: TreeSort ->
            flattenTree(tree = tree, expandedFolders = expanded, sort = sort)
                .filter { it.path.value.startsWith("Journal/") }
                .map { it.path.value }
        }

        assertEquals(
            listOf(
                listOf("Journal/2026-10-9.md", "Journal/2026-10-10.md"),
                listOf("Journal/2026-10-9.md", "Journal/2026-10-10.md")
            ),
            listOf(journalNotes(TreeSort.NAME), journalNotes(TreeSort.MODIFIED))
        )

        assertEquals(
            listOf("Empty", "Journal", "Projects"),
            flattenTree(
                tree = tree,
                expandedFolders = emptySet(),
                sort = TreeSort.MODIFIED
            ).filterIsInstance<TreeRow.Folder>()
                .map { it.path.value }
        )
    }

    @Test
    fun `notes without a date come last when sorting by date`() {
        val undated = entry(path = "Undated.md").let {
            it.copy(it.file.copy(modifiedAt = null))
        }

        val withUndated = VaultTree.EMPTY
            .withNote(
                note = undated
            ).withNote(entry("Zebra.md"))

        assertEquals(
            listOf("Zebra.md", "Undated.md"),
            flattenTree(
                tree = withUndated,
                expandedFolders = emptySet(),
                sort = TreeSort.MODIFIED
            ).map { it.path.value }
        )
    }

    @Test
    fun `other files are listed with the notes by name or date, with their extension, and counted`() {
        val photos = VaultTree.EMPTY
            .withNote(
                note = entry("Recipes/Arepas.md", 10L)
            ).withAttachment(
                file = NoteFixtures.file("Recipes/Zucchini.png", 30L)
            ).withAttachment(
                NoteFixtures.file("Recipes/Banana.pdf", 20L)
            )

        val rows = { sort: TreeSort ->
            flattenTree(
                photos,
                setOf(RelativePath("Recipes")),
                sort
            )
        }

        assertEquals(
            listOf(
                folder("Recipes", 0, 3, true),
                note("Recipes/Arepas.md", 1),
                TreeRow.File(
                    RelativePath("Recipes/Banana.pdf"),
                    1,
                    null
                ),
                TreeRow.File(
                    RelativePath("Recipes/Zucchini.png"),
                    1,
                    null
                )
            ),
            rows(TreeSort.NAME).map(::withoutDates)
        )

        assertEquals(
            listOf(
                "Recipes",
                "Recipes/Zucchini.png",
                "Recipes/Banana.pdf",
                "Recipes/Arepas.md"
            ),
            rows(TreeSort.MODIFIED).map { it.path.value }
        )
    }

    @Test
    fun `a folder's grid holds what is directly inside it, with each subfolder's own count`() {
        val withMenu = tree
            .withNote(entry("Projects/Garden/Beds/North.md"))
            .withAttachment(NoteFixtures.file("Projects/Map.png"))

        assertEquals(
            listOf(
                folder("Projects/Garden", 0, 2),
                TreeRow.File(RelativePath("Projects/Map.png"), 0, null),
                note("Projects/Roadmap.md", 0)
            ),
            flattenTree(
                withMenu,
                emptySet(),
                TreeSort.NAME,
                RelativePath("Projects")
            ).map(::withoutDates)
        )
    }

    private fun folder(
        path: String,
        depth: Int,
        count: Int,
        isExpanded: Boolean = false
    ): TreeRow = TreeRow.Folder(
        RelativePath(path),
        depth,
        count,
        isExpanded
    )

    private fun note(
        path: String,
        depth: Int
    ): TreeRow = TreeRow.Note(RelativePath(path), depth, null)

    private fun withoutDates(row: TreeRow): TreeRow = when (row) {
        is TreeRow.Note -> row.copy(modifiedAt = null)
        is TreeRow.File -> row.copy(modifiedAt = null)
        is TreeRow.Folder -> row
    }
}
