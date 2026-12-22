package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteFixtures.path
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.presentation.effectsOf
import app.notekea.tree.domain.TrashLocation
import app.notekea.tree.domain.VaultChange
import app.notekea.tree.presentation.model.RenameDraft
import app.notekea.tree.presentation.model.TreeNotice
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class VaultTreeEditsTest : VaultTreeViewModelTestBase() {
    @Test
    fun `new note from template asks for a template for the selected folder, then makes the note to name`() =
        runTest(testDispatcher) {
            contents.texts[path(MEETING_TEMPLATE)] = "# {{title}}\n{{date}}\n"
            val viewModel = startedViewModel()
            val effects = mutableListOf<VaultTreeEffect>()

            backgroundScope.launch {
                viewModel.effects.collect { effects += it }
            }

            viewModel.onIntent(VaultTreeIntent.OnRowClick(path(ROADMAP)))
            advanceUntilIdle()
            runCurrent()
            effects.clear()

            viewModel.onIntent(VaultTreeIntent.OnNewNoteFromTemplateClick)
            viewModel.onIntent(fromTemplate())
            advanceUntilIdle()
            runCurrent()
            contents.texts[path("$PROJECTS/Kickoff.md")] = ""
            viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Kickoff"))
            viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
            advanceUntilIdle()

            assertEquals(
                listOf(
                    VaultTreeEffect.ChooseTemplate(path(PROJECTS)),
                    VaultTreeEffect.OpenEntry(path("$PROJECTS/Untitled.md")),
                    "# Kickoff\n2026-10-27\n"
                ),
                effects.take(n = 2) + contents.texts[path("$PROJECTS/Kickoff.md")]
            )
        }

    @Test
    fun `a note from a template keeps its first name when the rename is cancelled, and is filled with it`() =
        runTest(testDispatcher) {
            contents.texts[path(MEETING_TEMPLATE)] = "# {{title}}\n"
            val viewModel = startedViewModel()

            viewModel.onIntent(fromTemplate())
            advanceUntilIdle()
            contents.texts[path("$PROJECTS/Untitled.md")] = ""
            viewModel.onIntent(VaultTreeIntent.OnRenameCancel)
            advanceUntilIdle()

            assertEquals(
                null to "# Untitled\n",
                viewModel.state.value.renaming to contents.texts[path("$PROJECTS/Untitled.md")]
            )
        }

    // The code review of 2026-11-13: a tree read a moment before a rename put the old name back in the tree.
    @Test
    fun `a tree read before a rename does not bring the old name back`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Start here"))
        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()

        // The scan still lists the old name: it began before the rename reached the disk.
        watcher.emit(VaultChange.Overflow)
        advanceUntilIdle()

        val names = viewModel.state.value.tree.notes.keys

        assertEquals(
            listOf(true, false),
            listOf(path("Start here.md") in names, path(WELCOME) in names)
        )
    }

    @Test
    fun `a tree read before a rename from the editor's title does not bring the old name back`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()

            viewModel.onIntent(
                VaultTreeIntent.OnEntryRenamed(path(WELCOME), path("Start here.md"), null)
            )

            // The scan still lists the old name: it began before the rename reached the disk.
            watcher.emit(VaultChange.Overflow)
            advanceUntilIdle()

            val names = viewModel.state.value.tree.notes.keys

            assertEquals(
                listOf(true, false),
                listOf(path("Start here.md") in names, path(WELCOME) in names)
            )
        }

    @Test
    fun `a note renamed and named back before the next tree keeps its name`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        val renamed = path("Start here.md")

        viewModel.onIntent(VaultTreeIntent.OnEntryRenamed(path(WELCOME), renamed, null))
        viewModel.onIntent(VaultTreeIntent.OnEntryRenamed(renamed, path(WELCOME), null))
        watcher.emit(VaultChange.Overflow)
        advanceUntilIdle()

        val names = viewModel.state.value.tree.notes.keys

        assertEquals(
            listOf(true, false),
            listOf(path(WELCOME) in names, renamed in names)
        )
    }

    @Test
    fun `a rename typed outside the tree leaves its selection and its field alone, a refusal is said`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()
            viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))

            viewModel.onIntent(VaultTreeIntent.OnRename(path(ROADMAP), "Plan"))
            advanceUntilIdle()
            viewModel.onIntent(VaultTreeIntent.OnRename(path("$PROJECTS/Plan.md"), "a/b"))
            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(
                listOf(
                    path(ROADMAP) to path("$PROJECTS/Plan.md"),
                    path(WELCOME),
                    RenameDraft(path(WELCOME), "Welcome"),
                    NotesError.InvalidName
                ),
                listOf(
                    operations.moves.single(),
                    state.selectedPath,
                    state.renaming,
                    state.actionError
                )
            )
        }

    @Test
    fun `a name typed for a note of a folder's grid shows in the sidebar, opened for it`() = runTest(testDispatcher) {
        contents.texts[path(ROADMAP)] = ""

        val shown = listOf(
            VaultTreeIntent.OnRenameRequest(path(ROADMAP)),
            VaultTreeIntent.OnDuplicate(path(ROADMAP), "copy")
        ).map { intent ->
            val viewModel = startedViewModel()
            viewModel.onIntent(VaultTreeIntent.OnSidebarToggle)
            viewModel.onIntent(intent)
            advanceUntilIdle()

            val state = viewModel.state.value

            Triple(
                state.preferences.isSidebarCollapsed,
                state.renaming != null,
                state.rows.any { it.path == state.renaming?.path }
            )
        }

        assertEquals(List(2) { Triple(false, true, true) }, shown)
    }

    @Test
    fun `confirming a rename twice at once moves the entry once`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Start here"))

        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()

        assertEquals(
            listOf(path(WELCOME) to path("Start here.md")),
            operations.moves
        )

        assertEquals(
            path("Start here.md") to null,
            viewModel.state.value.selectedPath to viewModel.state.value.renaming
        )
    }

    @Test
    fun `a second rename goes on while the links of the first are still being updated`() = runTest(testDispatcher) {
        contents.texts[path(ROADMAP)] = "Begin with [[Welcome]]."
        val viewModel = startedViewModel()
        val slowDisk = CompletableDeferred<Unit>()
        contents.readGate = slowDisk

        rename(viewModel, WELCOME, "Start here")

        rename(viewModel, ROADMAP, "Plan")

        val renamed = operations.moves.map { it.second }
        slowDisk.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            listOf(path("Start here.md"), path("$PROJECTS/Plan.md")) to null,
            renamed to viewModel.state.value.renaming
        )
    }

    @Test
    fun `a note renamed while the links are updated still gets its link`() = runTest(testDispatcher) {
        operations.onMove = { from, to ->
            contents
                .texts
                .remove(from)
                ?.let { contents.texts[to] = it }
        }

        contents.texts[path(ROADMAP)] = "Begin with [[Welcome]]."
        val viewModel = startedViewModel()
        val slowDisk = CompletableDeferred<Unit>()
        contents.readGate = slowDisk

        rename(viewModel, WELCOME, "Start here")

        rename(viewModel, ROADMAP, "Plan")

        slowDisk.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            "Begin with [[Start here]].",
            contents.texts[path("$PROJECTS/Plan.md")]
        )
    }

    @Test
    fun `a rename says which notes its link update rewrote`() = runTest(testDispatcher) {
        contents.texts[path(ROADMAP)] = "Begin with [[Welcome]]."
        val viewModel = startedViewModel()
        val effects = effectsOf(viewModel)

        rename(viewModel, WELCOME, "Start here")

        advanceUntilIdle()
        runCurrent()

        assertEquals(
            VaultTreeEffect.LinksRewritten(
                listOf(path(ROADMAP)),
                mapOf(path(ROADMAP) to "Begin with [[Welcome]].")
            ),
            effects.filterIsInstance<VaultTreeEffect.LinksRewritten>().single()
        )
    }

    @Test
    fun `renaming a linked note updates the notes that link to it and says so`() = runTest(testDispatcher) {
        contents.texts[path("Start here.md")] = ""
        contents.texts[path(ROADMAP)] = "Begin with [[Welcome]]."
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Start here"))

        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()

        assertEquals(
            "Begin with [[Start here]]." to TreeNotice.LinksUpdated(
                listOf("Roadmap"),
                0
            ),
            contents.texts.getValue(path(ROADMAP)) to viewModel.state.value.notice
        )
    }

    @Test
    fun `a shown links notice never blocks the next rename, its links or its notice`() = runTest(testDispatcher) {
        contents.texts[path(ROADMAP)] = "Begin with [[Welcome]]."
        val viewModel = startedViewModel()

        rename(viewModel, WELCOME, "Start here")

        val first = viewModel.state.value.notice

        rename(viewModel, "Start here.md", "Begin")

        assertEquals(
            Triple(
                TreeNotice.LinksUpdated(listOf("Roadmap"), 0),
                "Begin with [[Begin]].",
                TreeNotice.LinksUpdated(listOf("Roadmap"), 0)
            ),
            Triple(
                first,
                contents.texts.getValue(path(ROADMAP)),
                viewModel.state.value.notice
            )
        )
    }

    @Test
    fun `renaming a note nothing links to changes no other note and says nothing`() = runTest(testDispatcher) {
        contents.texts[path(ROADMAP)] = "No links here."
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Start here"))

        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()

        assertEquals(
            "No links here." to null,
            contents.texts.getValue(path(ROADMAP)) to viewModel.state.value.notice
        )
    }

    @Test
    fun `a rename in the tree tells the editor where the note went`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        val effects = effectsOf(viewModel)
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("Start here"))

        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()
        runCurrent()

        assertEquals(
            listOf<VaultTreeEffect>(
                VaultTreeEffect.EntryRenamed(path(WELCOME), path("Start here.md"))
            ),
            effects
        )
    }

    @Test
    fun `a rename from the editor selects the note at its new path and reports the links`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))

        viewModel.onIntent(
            VaultTreeIntent.OnEntryRenamed(
                path(WELCOME),
                path("Start here.md"),
                LinkUpdateResult(
                    listOf(path(ROADMAP), path("Ideas/Plan.md")),
                    emptyList()
                )
            )
        )

        advanceUntilIdle()

        assertEquals(
            path("Start here.md") to TreeNotice.LinksUpdated(
                listOf("Plan", "Roadmap"),
                0
            ),
            viewModel.state.value.selectedPath to viewModel.state.value.notice
        )

        assertTrue(path("Start here.md") in viewModel.state.value.tree.notes)
    }

    @Test
    fun `a refused name stays in the field with its reason`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRenameRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnRenameTextChange("a/b"))

        viewModel.onIntent(VaultTreeIntent.OnRenameConfirm)
        advanceUntilIdle()

        assertEquals(
            RenameDraft(
                path(WELCOME),
                "a/b",
                NotesError.InvalidName
            ),
            viewModel.state.value.renaming
        )
    }

    @Test
    fun `deleting asks first, then trashes the entry and tells where it went`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnRowClick(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnDeleteRequest())
        val asking = viewModel.state.value.pendingDelete

        viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(
            listOf(path(WELCOME), path(WELCOME)),
            asking + trash.trashed
        )

        assertEquals(
            TreeNotice.MovedToVaultTrash("Welcome"),
            viewModel.state.value.notice
        )
    }

    // The code review of 2026-11-22: a second Enter trashed the entry again, and its failure was shown.
    @Test
    fun `a delete confirmed twice trashes the entry once`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnDeleteRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
        viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(
            listOf(path(WELCOME)),
            trash.trashed.toList()
        )
    }

    @Test
    fun `a cancelled delete trashes nothing`() = runTest(testDispatcher) {
        val viewModel = startedViewModel()
        viewModel.onIntent(VaultTreeIntent.OnDeleteRequest(path(WELCOME)))
        viewModel.onIntent(VaultTreeIntent.OnDeleteCancel)
        viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
        advanceUntilIdle()

        assertEquals(emptyList(), trash.trashed)

        assertEquals(
            TrashLocation.VAULT_TRASH_FOLDER,
            (trash.outcome as Outcome.Success).value
        )
    }

    @Test
    fun `a note or folder created while the sidebar is hidden shows it, with the new name ready to type`() =
        runTest(testDispatcher) {
            val viewModel = startedViewModel()
            viewModel.onIntent(VaultTreeIntent.OnSidebarToggle)
            val hidden = viewModel.state.value.preferences.isSidebarCollapsed

            viewModel.onIntent(
                VaultTreeIntent.OnNewFolderClick("Untitled folder")
            )

            advanceUntilIdle()

            assertEquals(
                Triple(true, false, path("Untitled folder")),
                Triple(
                    hidden,
                    viewModel.state.value.preferences.isSidebarCollapsed,
                    viewModel.state.value.renaming
                        ?.path
                )
            )
        }

    @Test
    fun `a file opens with its app, a failure is shown, and a deletion is told to the tabs`() =
        runTest(testDispatcher) {
            scanner.addAttachment(file(PLATE))
            scanner.addAttachment(file(MENU))
            val viewModel = startedViewModel()
            val effects = effectsOf(viewModel)

            viewModel.onIntent(VaultTreeIntent.OnFileOpen(path(MENU)))
            advanceUntilIdle()
            opener.failure = NotesError.OpenFailed(PLATE)
            viewModel.onIntent(VaultTreeIntent.OnFileOpen(path(PLATE)))
            viewModel.onIntent(VaultTreeIntent.OnDeleteRequest(path(MENU)))
            viewModel.onIntent(VaultTreeIntent.OnDeleteConfirm)
            advanceUntilIdle()
            runCurrent()

            assertEquals(
                Triple(
                    listOf(path(MENU)),
                    NotesError.OpenFailed(PLATE),
                    listOf<VaultTreeEffect>(VaultTreeEffect.EntryDeleted(path(MENU)))
                ),
                Triple(
                    opener.opened.toList(),
                    viewModel.state.value.actionError,
                    effects.toList()
                )
            )
        }
}
