package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.NoteFixtures.file
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.time.Instant

class VaultTreeTest {
    @Test
    fun `adding a nested note adds its missing parent folders`() {
        val tree = VaultTree.EMPTY.withNote(note(TOMATO_PLAN))

        assertEquals(
            setOf(path(PROJECTS), path(GARDEN)),
            tree.folders
        )

        assertEquals(setOf(path(TOMATO_PLAN)), tree.notes.keys)
    }

    @Test
    fun `files that are not notes join with their folders, move with a renamed folder and leave with a removed one`() {
        val plate = file("Recipes/attachments/plate.png")
        val tree = VaultTree.EMPTY.withAttachment(plate)

        val moved = tree.renamed(
            RelativePath("Recipes"),
            RelativePath("Food")
        )

        assertEquals(
            setOf(
                RelativePath("Recipes"),
                RelativePath("Recipes/attachments")
            ),
            tree.folders
        )

        assertEquals(
            mapOf(
                RelativePath(value = "Food/attachments/plate.png") to
                    plate.copy(RelativePath("Food/attachments/plate.png"))
            ),
            moved.attachments
        )

        assertEquals(
            emptyMap(),
            tree.without(RelativePath("Recipes/attachments")).attachments
        )
    }

    @Test
    fun `a folder counts the notes and files inside it, subfolders too`() {
        val tree = VaultTree.EMPTY
            .withNote(note = note(TOMATO_PLAN))
            .withAttachment(file = file("$PROJECTS/plate.png"))
            .withAttachment(file("Other/plate.png"))

        assertEquals(
            2,
            tree.fileCountIn(path(PROJECTS))
        )
    }

    @Test
    fun `adding a note again replaces it`() {
        val updated = note(
            path = TOMATO_PLAN
        ).copy(metadata = NoteMetadata.NONE.copy(title = TITLE))

        val tree = VaultTree.EMPTY
            .withNote(
                note = note(TOMATO_PLAN)
            ).withNote(updated)

        assertEquals(
            mapOf(path(value = TOMATO_PLAN) to updated),
            tree.notes
        )
    }

    @Test
    fun `adding a note already known as it is, or removing a path the tree does not have, keeps the same tree`() {
        val tree = VaultTree.EMPTY.withNote(note(TOMATO_PLAN))

        assertSame(
            tree,
            tree.withNote(note(TOMATO_PLAN))
        )

        assertSame(
            tree,
            tree.without(path(PROJECTS_PLAN))
        )
    }

    @Test
    fun `adding a nested empty folder adds its parents and never the root`() {
        val tree = VaultTree.EMPTY
            .withFolder(
                path = path(GARDEN)
            ).withFolder(RelativePath.ROOT)

        assertEquals(
            setOf(path(PROJECTS), path(GARDEN)),
            tree.folders
        )
    }

    @Test
    fun `removing a folder removes everything inside it and nothing with a similar name`() {
        val tree = VaultTree.EMPTY
            .withNote(note = note(TOMATO_PLAN))
            .withNote(note = note(PROJECTS_PLAN))
            .withFolder(path("Projects/Empty"))

        val pruned = tree.without(path(PROJECTS))

        assertEquals(
            VaultTree(
                emptySet(),
                mapOf(path(value = PROJECTS_PLAN) to note(PROJECTS_PLAN))
            ),
            pruned
        )
    }

    @Test
    fun `removing a note keeps its folder`() {
        val tree = VaultTree.EMPTY
            .withNote(
                note = note(TOMATO_PLAN)
            ).without(path(TOMATO_PLAN))

        assertEquals(
            VaultTree(
                setOf(path(PROJECTS), path(GARDEN)),
                emptyMap()
            ),
            tree
        )
    }

    @Test
    fun `a renamed note keeps its metadata at the new path`() {
        val tagged = note(path = TOMATO_PLAN).copy(metadata = NoteMetadata.NONE.copy(title = TITLE))

        val tree = VaultTree.EMPTY
            .withNote(note = tagged)
            .renamed(
                path(TOMATO_PLAN),
                path("$GARDEN/Tomatoes.md")
            )

        assertEquals(
            mapOf(
                path(value = "$GARDEN/Tomatoes.md") to
                    tagged.copy(tagged.file.copy(path("$GARDEN/Tomatoes.md")))
            ),
            tree.notes
        )
    }

    @Test
    fun `a renamed folder takes its subfolders and notes along, and nothing with a similar name`() {
        val tree = VaultTree.EMPTY
            .withNote(note = note(TOMATO_PLAN))
            .withNote(note = note(PROJECTS_PLAN))
            .withFolder(path("Projects/Empty"))

        val renamed = tree.renamed(path(PROJECTS), path("Work"))

        assertEquals(
            setOf(
                path("Work"),
                path("Work/Garden"),
                path("Work/Empty")
            ),
            renamed.folders
        )

        assertEquals(
            setOf(
                path("Work/Garden/Tomato plan.md"),
                path(PROJECTS_PLAN)
            ),
            renamed.notes.keys
        )
    }

    private fun note(path: String): NoteEntry = NoteEntry(
        NoteFile(
            path(path),
            SIZE,
            Instant.fromEpochMilliseconds(MODIFIED_MILLIS)
        ),
        NoteMetadata.NONE
    )

    private fun path(value: String): RelativePath = RelativePath(value)

    companion object {
        private const val GARDEN = "Projects/Garden"
        private const val MODIFIED_MILLIS = 1_800_000_000_000L
        private const val PROJECTS = "Projects"
        private const val PROJECTS_PLAN = "Projects plan.md"
        private const val SIZE = 120L
        private const val TITLE = "Tomatoes"
        private const val TOMATO_PLAN = "Projects/Garden/Tomato plan.md"
    }
}
