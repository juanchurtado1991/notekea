package app.notekea.shell.presentation

import androidx.compose.ui.unit.IntSize
import app.notekea.core.domain.FakeAppDispatchers
import app.notekea.core.notes.domain.FakeAttachmentStore
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.FakeVaultSettingsReader
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.file
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.core.presentation.effectsOf
import app.notekea.editor.domain.FakeEditorPreferencesStore
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceEffect
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.io.encoding.Base64
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceViewModelTest : WorkspaceViewModelTestBase() {
    @Test
    fun `tabs that cannot be kept tell the window`() = runTest(testDispatcher) {
        val viewModel = started()
        workspaces.failure = IllegalStateException("bug")

        viewModel.onIntent(WorkspaceIntent.OnOpen(RelativePath("Bug.md")))

        assertEquals(
            WorkspaceEffect.UnexpectedError,
            viewModel.effects.first()
        )
    }

    @Test
    fun `a tab opens at once while the disk is still busy, and is saved when the disk answers`() =
        runTest(testDispatcher) {
            val viewModel = started()
            val onDisk = workspaces.workspaces[VAULT]
            workspaces.gate.close()

            viewModel.onIntent(WorkspaceIntent.OnOpen(AREPAS))
            advanceUntilIdle()

            assertEquals(
                listOf(AREPAS),
                viewModel.state.value.workspace.panes
                    .flatMap { it.tabs }
            )

            assertEquals(onDisk, workspaces.workspaces[VAULT])

            workspaces.gate.open()
            advanceUntilIdle()

            assertEquals(viewModel.state.value.workspace, workspaces.workspaces[VAULT])
        }

    @Test
    fun `opened entries get tabs, the second pane comes and goes, and every change is saved`() =
        runTest(testDispatcher) {
            val viewModel = started()

            listOf(AREPAS, WELCOME, PLATE).forEach {
                viewModel.onIntent(WorkspaceIntent.OnOpen(it))
            }

            viewModel.onIntent(WorkspaceIntent.OnSplitRight)
            val split = viewModel.state.value.workspace

            viewModel.onIntent(
                WorkspaceIntent.OnTabClose(1, 0)
            )

            advanceUntilIdle()

            assertEquals(
                Triple(
                    listOf(listOf(AREPAS, WELCOME), listOf(PLATE)),
                    Workspace(
                        listOf(
                            EditorPane(
                                listOf(AREPAS, WELCOME),
                                1
                            )
                        ),
                        0
                    ),
                    viewModel.state.value.workspace
                ),
                Triple(
                    split.panes.map { it.tabs },
                    viewModel.state.value.workspace,
                    workspaces.workspaces[VAULT]
                )
            )
        }

    @Test
    fun `the cache alone does not restore the tabs, so a note deleted while Notekea was closed stays closed`() =
        runTest(testDispatcher) {
            // The 1.11-10 Auto-Test case: the cache still lists the note deleted while the app was closed.
            workspaces.workspaces[VAULT] = Workspace.EMPTY.open(path = AREPAS).open(GONE)
            val viewModel = started(false)

            val gone = NoteEntry(file(GONE.value), NoteMetadata.NONE)

            val cached = tree.withNote(note = gone).copy(isFromCache = true)

            viewModel.onIntent(
                WorkspaceIntent.OnTreeChange(cached, true)
            )

            advanceUntilIdle()
            val fromCache = viewModel.state.value.isRestored

            viewModel.onIntent(
                WorkspaceIntent.OnTreeChange(tree, true)
            )

            advanceUntilIdle()

            assertEquals(
                false to listOf(listOf(AREPAS)),
                fromCache to viewModel.state.value.workspace.panes
                    .map { it.tabs }
            )
        }

    @Test
    fun `the last run's tabs come back once the files are known, without those of files that are gone`() =
        runTest(testDispatcher) {
            workspaces.workspaces[VAULT] = Workspace.EMPTY
                .open(path = AREPAS)
                .open(path = GONE)
                .open(PLATE)
                .splitRight()

            val viewModel = started(false)
            val beforeLoad = viewModel.state.value.workspace

            viewModel.onIntent(
                WorkspaceIntent.OnTreeChange(tree, true)
            )

            advanceUntilIdle()

            assertEquals(
                Triple(
                    Workspace.EMPTY,
                    listOf(listOf(AREPAS), listOf(PLATE)),
                    true
                ),
                Triple(
                    beforeLoad,
                    viewModel.state.value.workspace.panes
                        .map { it.tabs },
                    viewModel.state.value.isRestored
                )
            )
        }

    @Test
    fun `renames move tabs, deletions close them, and shortcuts cycle, jump and close the active one`() =
        runTest(testDispatcher) {
            val viewModel = started()

            listOf(AREPAS, WELCOME, PLATE).forEach {
                viewModel.onIntent(WorkspaceIntent.OnOpen(it))
            }

            viewModel.onIntent(
                WorkspaceIntent.OnRenamed(
                    RECIPES,
                    RelativePath("Food")
                )
            )

            viewModel.onIntent(WorkspaceIntent.OnDeleted(WELCOME))
            viewModel.onIntent(WorkspaceIntent.OnCycle(1))
            val cycled = viewModel.state.value.workspace.activePath
            viewModel.onIntent(WorkspaceIntent.OnJump(9))
            viewModel.onIntent(WorkspaceIntent.OnCloseActive)

            assertEquals(
                RelativePath(value = "Food/Arepas.md") to
                    listOf(RelativePath("Food/Arepas.md")),
                cycled to viewModel.state.value.workspace.panes
                    .single()
                    .tabs
            )
        }

    @Test
    fun `the side panel is shown at first and hides, and the outline shortcut focuses the outline, leaving it hidden`() =
        runTest(testDispatcher) {
            val viewModel = started()
            val effects = effectsOf(viewModel)
            val first = viewModel.state.value.sidePanel

            viewModel.onIntent(WorkspaceIntent.OnSidePanelToggle)
            viewModel.onIntent(WorkspaceIntent.OnSidePanelResize(2_000))
            advanceUntilIdle()
            val hidden = preferences.sidePanel
            viewModel.onIntent(WorkspaceIntent.OnOutlineFocusRequest)
            advanceUntilIdle()
            runCurrent()

            assertEquals(
                listOf(
                    SidePanelPreferences(340, true),
                    SidePanelPreferences(560, false),
                    SidePanelPreferences(560, false)
                ) to listOf<WorkspaceEffect>(WorkspaceEffect.FocusOutline),
                listOf(first, hidden, preferences.sidePanel) to effects.toList()
            )
        }

    @Test
    fun `the chat shortcut shows the hidden panel and gives the chat's field the keyboard`() = runTest(testDispatcher) {
        val viewModel = started()
        val effects = effectsOf(viewModel)
        viewModel.onIntent(WorkspaceIntent.OnSidePanelToggle)
        advanceUntilIdle()
        viewModel.onIntent(WorkspaceIntent.OnChatFocusRequest)
        advanceUntilIdle()
        runCurrent()

        assertEquals(
            SidePanelPreferences(isVisible = true) to
                listOf<WorkspaceEffect>(WorkspaceEffect.FocusChat),
            preferences.sidePanel to effects.toList()
        )
    }

    @Test
    fun `a slow save of the panel never lands after a newer one`() = runTest(testDispatcher) {
        val viewModel = started()
        preferences.sidePanelSaveMillis += listOf(SLOW_SAVE_MILLIS, 0L)
        viewModel.onIntent(WorkspaceIntent.OnSidePanelResize(300))
        runCurrent()
        viewModel.onIntent(WorkspaceIntent.OnSidePanelResize(360))
        advanceUntilIdle()
        assertEquals(360, preferences.sidePanel.widthDp)
    }

    // The Auto-Test's 1.9-06, now and then: a panel hidden right before closing was back in the next run.
    @Test
    fun `closing waits for the panel and the tabs to be saved`() = runTest(testDispatcher) {
        val viewModel = started()
        val closed = CompletableDeferred<Unit>()
        preferences.sidePanelSaveMillis += SLOW_SAVE_MILLIS
        workspaces.writeMillis += SLOW_SAVE_MILLIS

        viewModel.onIntent(WorkspaceIntent.OnSidePanelToggle)
        viewModel.onIntent(WorkspaceIntent.OnOpen(AREPAS))
        viewModel.onIntent(WorkspaceIntent.OnFlushRequest(closed))
        closed.await()

        assertEquals(
            false to viewModel.state.value.workspace,
            preferences.sidePanel.isVisible to workspaces.workspaces[VAULT]
        )
    }

    @Test
    fun `a slow save of the tabs never lands after a newer one`() = runTest(testDispatcher) {
        val viewModel = started()
        workspaces.writeMillis += listOf(SLOW_SAVE_MILLIS, 0L)

        viewModel.onIntent(WorkspaceIntent.OnOpen(AREPAS))
        runCurrent()
        viewModel.onIntent(WorkspaceIntent.OnOpen(WELCOME))
        advanceUntilIdle()

        assertEquals(
            viewModel.state.value.workspace,
            workspaces.workspaces[VAULT]
        )
    }
}
