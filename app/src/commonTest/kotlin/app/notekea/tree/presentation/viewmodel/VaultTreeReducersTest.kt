package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NaturalNameComparator
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.tree.domain.FlattenTreeUseCase
import app.notekea.tree.domain.TrashLocation
import app.notekea.tree.domain.TreeSort
import app.notekea.tree.presentation.model.RenameDraft
import app.notekea.tree.presentation.model.TreeNotice
import app.notekea.tree.presentation.model.VaultTreeState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VaultTreeReducersTest {
    private val flattenTree = FlattenTreeUseCase(NaturalNameComparator())
    private val tree = listOf(WELCOME, TOMATO_PLAN, ROADMAP, LISBON)
        .fold(VaultTree.EMPTY) { tree, path -> tree.withNote(entry(path)) }

    @Test
    fun `a selected note that disappears stays selected for the editor, a folder does not`() {
        val note = path(GARDEN + "/Tomato plan.md")
        val withoutNote = state().copy(selectedPath = note)
        val withoutFolder = state().copy(selectedPath = path(GARDEN))

        val emptied = VaultTree(emptySet(), emptyMap())

        assertEquals(
            note to null,
            reduceTreeLoaded(state = withoutNote, tree = emptied).selectedPath to
                reduceTreeLoaded(withoutFolder, emptied).selectedPath
        )
    }

    @Test
    fun `new entries go to the selected folder, the selected note's folder or the top of the vault`() {
        assertEquals(
            listOf(path(GARDEN), path(PROJECTS), RelativePath.ROOT),
            listOf(path(GARDEN), path(ROADMAP), null).map {
                targetFolder(state(selected = it))
            }
        )
    }

    @Test
    fun `a loaded tree ends loading, drops a folder that no longer exists and keeps an entry being renamed`() {
        val renaming = state(selected = path(NEW_NOTE)).copy(
            renaming = RenameDraft(path(NEW_NOTE), "New")
        )

        assertEquals(
            listOf(null, path(NEW_NOTE)),
            listOf(
                reduceTreeLoaded(state(selected = path("Gone")), tree).selectedPath,
                reduceTreeLoaded(renaming, tree).selectedPath
            )
        )

        assertEquals(
            false,
            reduceTreeLoaded(
                state().copy(isLoading = true),
                tree
            ).isLoading
        )
    }

    @Test
    fun `clicking a folder selects and toggles it, clicking a note only selects it`() {
        val clickedFolder = reduceRowClick(state(), path(PROJECTS))

        val clickedNote = reduceRowClick(state(), path(WELCOME))

        assertEquals(
            listOf(setOf(path(PROJECTS)), emptySet()),
            listOf(clickedFolder.expandedFolders, clickedNote.expandedFolders)
        )

        assertEquals(path(WELCOME), clickedNote.selectedPath)
    }

    @Test
    fun `collapsing a folder moves a hidden selection up to it`() {
        val collapsed = reduceToggleFolder(
            state(
                setOf(PROJECTS, GARDEN),
                path(TOMATO_PLAN)
            ),
            path(PROJECTS)
        )

        assertEquals(
            path(PROJECTS) to setOf(path(GARDEN)),
            collapsed.selectedPath to collapsed.expandedFolders
        )
    }

    @Test
    fun `arrow keys move through the visible rows and stop at the ends`() {
        val start = state(selected = null)

        val first = reduceSelectionMove(start, 1)

        val beforeFirst = reduceSelectionMove(
            first,
            -1
        )

        val last = reduceSelectionMove(state(selected = path(WELCOME)), 1)

        assertEquals(
            listOf(path(PROJECTS), path(PROJECTS), path(WELCOME)),
            listOf(first.selectedPath, beforeFirst.selectedPath, last.selectedPath)
        )
    }

    @Test
    fun `right expands a folder, then enters it, and does nothing on a note`() {
        val expanded = reduceExpandSelected(state(selected = path(PROJECTS)))

        val entered = reduceExpandSelected(
            state(setOf(PROJECTS), path(PROJECTS))
        )

        val onNote = reduceExpandSelected(state(selected = path(WELCOME)))

        assertEquals(
            listOf(setOf(path(PROJECTS)), path(GARDEN), path(WELCOME)),
            listOf(expanded.expandedFolders, entered.selectedPath, onNote.selectedPath)
        )
    }

    @Test
    fun `left collapses an open folder, otherwise goes up to the parent folder`() {
        val collapsed = reduceCollapseSelected(
            state(setOf(PROJECTS), path(PROJECTS))
        )

        val parent = reduceCollapseSelected(
            state(setOf(PROJECTS), path(ROADMAP))
        )

        val topLevel = reduceCollapseSelected(state(selected = path(WELCOME)))

        assertEquals(
            listOf(emptySet<RelativePath>(), setOf(path(PROJECTS)), emptySet()),
            listOf(
                collapsed.expandedFolders,
                parent.expandedFolders,
                topLevel.expandedFolders
            )
        )

        assertEquals(
            listOf(path(PROJECTS), path(PROJECTS), path(WELCOME)),
            listOf(collapsed.selectedPath, parent.selectedPath, topLevel.selectedPath)
        )
    }

    @Test
    fun `a created note appears at once, revealed and being renamed`() {
        val created = reduceCreated(
            state(),
            Outcome.Success(path("$GARDEN/Untitled.md")),
            false
        )

        assertEquals(
            RenameDraft(path("$GARDEN/Untitled.md"), "Untitled"),
            created.renaming
        )

        assertEquals(
            setOf(path(PROJECTS), path(GARDEN)),
            created.expandedFolders
        )

        assertEquals(
            true,
            path("$GARDEN/Untitled.md") in created.tree.notes
        )
    }

    @Test
    fun `a failed creation shows an action error`() {
        val failed = reduceCreated(
            state(),
            Outcome.Failure(NotesError.OperationFailed(GARDEN)),
            true
        )

        assertEquals(
            NotesError.OperationFailed(GARDEN),
            failed.actionError
        )
    }

    @Test
    fun `a refused rename keeps the draft with its error, a done one moves selection and open folders`() {
        val renaming = reduceRenameStart(
            state(setOf(PROJECTS, GARDEN)),
            path(PROJECTS)
        )

        val refused = reduceRenameOutcome(
            renaming,
            path(PROJECTS),
            Outcome.Failure(NotesError.InvalidName)
        )

        val done = reduceRenameOutcome(
            renaming,
            path(PROJECTS),
            Outcome.Success(path("Work"))
        )

        assertEquals(
            RenameDraft(
                path(PROJECTS),
                PROJECTS,
                NotesError.InvalidName
            ),
            refused.renaming
        )

        assertEquals(
            listOf(null, path("Work"), setOf(path("Work"), path("Work/Garden"))),
            listOf(done.renaming, done.selectedPath, done.expandedFolders)
        )
    }

    @Test
    fun `a deleted entry leaves the tree and the selection moves to its neighbor`() {
        val asking = state(
            expanded = setOf(TRAVEL),
            selected = path(LISBON)
        ).copy(pendingDelete = listOf(path(LISBON)))

        val deleted = reduceDeleted(
            asking,
            path(LISBON),
            Outcome.Success(TrashLocation.SYSTEM_TRASH)
        )

        assertEquals(
            listOf(path(WELCOME), emptyList<RelativePath>(), null),
            listOf(deleted.selectedPath, deleted.pendingDelete, deleted.notice)
        )

        assertNull(deleted.tree.notes[path(LISBON)])
    }

    @Test
    fun `a delete into the vault trash folder says so, and a failed one shows an error`() {
        val asking = state(selected = path(WELCOME)).copy(pendingDelete = listOf(path(WELCOME)))

        assertEquals(
            TreeNotice.MovedToVaultTrash("Welcome"),
            reduceDeleted(
                asking,
                path(WELCOME),
                Outcome.Success(TrashLocation.VAULT_TRASH_FOLDER)
            ).notice
        )

        assertEquals(
            NotesError.EntryMissing(path = WELCOME) to emptyList<RelativePath>(),
            reduceDeleted(
                state = asking,
                path = path(WELCOME),
                outcome = Outcome.Failure(NotesError.EntryMissing(WELCOME))
            ).let {
                it.actionError to it.pendingDelete
            }
        )
    }

    private fun state(
        expanded: Set<String> = emptySet(),
        selected: RelativePath? = null
    ): VaultTreeState {
        val expandedFolders = expanded.map { path(it) }.toSet()

        return VaultTreeState(
            VAULT,
            PreviewPlatformConventions.linux,
            false,
            tree,
            flattenTree(
                tree,
                expandedFolders,
                TreeSort.NAME
            ),
            expandedFolders,
            selectedPath = selected
        )
    }

    private fun path(value: String): RelativePath = RelativePath(value)

    companion object {
        private const val GARDEN = "Projects/Garden"
        private const val LISBON = "Travel/Lisbon trip.md"
        private const val NEW_NOTE = "New note.md"
        private const val PROJECTS = "Projects"
        private const val ROADMAP = "Projects/Roadmap.md"
        private const val TOMATO_PLAN = "Projects/Garden/Tomato plan.md"
        private const val TRAVEL = "Travel"
        private const val WELCOME = "Welcome.md"
    }
}
