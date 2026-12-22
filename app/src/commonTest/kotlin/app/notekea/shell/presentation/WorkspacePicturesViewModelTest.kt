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
import app.notekea.editor.domain.FakeEditorPreferencesStore
import app.notekea.shell.domain.EditorPane
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.domain.Workspace
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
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

/** The pictures a workspace reads for its file tabs and folder cards. */
@OptIn(ExperimentalCoroutinesApi::class)
class WorkspacePicturesViewModelTest : WorkspaceViewModelTestBase() {
    @Test
    fun `a file tab's picture is read, an unreadable one says so, and a folder card gets its note's first image`() =
        runTest(testDispatcher) {
            attachmentStore.contents[PLATE] = Base64.decode(PNG_BASE64)
            attachmentStore.contents[BROKEN] = "not a picture".encodeToByteArray()
            contents.texts[AREPAS] = "Intro\n![[plate.png]]"
            val viewModel = started()

            viewModel.onIntent(WorkspaceIntent.OnOpen(PLATE))
            viewModel.onIntent(WorkspaceIntent.OnOpen(BROKEN))
            viewModel.onIntent(WorkspaceIntent.OnSplitRight)

            viewModel.onIntent(
                WorkspaceIntent.OnCardShown(AREPAS, COVER_SIZE)
            )

            viewModel.onIntent(
                WorkspaceIntent.OnCardShown(WELCOME, COVER_SIZE)
            )

            advanceUntilIdle()
            val state = viewModel.state.value

            assertEquals(
                listOf(1, null, 1, null) to listOf(false, true),
                listOf(
                    state.previews[PLATE]?.image?.width,
                    state.previews[BROKEN]?.image?.width,
                    state.covers[AREPAS]?.width,
                    state.covers[WELCOME]
                ) to listOf(PLATE, BROKEN).map { state.previews.getValue(it).isUnreadable }
            )
        }

    @Test
    fun `a folder card keeps its picture while in view, however many are, and lets it go after`() =
        runTest(testDispatcher) {
            val viewModel = started()
            val paths = (1..CARDS_IN_VIEW).map { RelativePath("Card $it.md") }

            paths.forEach { viewModel.onIntent(WorkspaceIntent.OnCardShown(it, COVER_SIZE)) }
            advanceUntilIdle()
            val inView = viewModel.state.value.covers.keys

            viewModel.onIntent(WorkspaceIntent.OnCardHidden(paths.first()))

            assertEquals(
                paths.toSet() to paths.drop(1).toSet(),
                inView to viewModel.state.value.covers.keys
            )
        }

    @Test
    fun `a card in view gets its picture again when its file changes on disk`() = runTest(testDispatcher) {
        attachmentStore.contents[PLATE] = "half written".encodeToByteArray()
        val viewModel = started()

        viewModel.onIntent(WorkspaceIntent.OnCardShown(PLATE, COVER_SIZE))
        advanceUntilIdle()
        val before = viewModel.state.value.covers[PLATE]

        attachmentStore.contents[PLATE] = Base64.decode(PNG_BASE64)
        val changed = tree.withAttachment(file(PLATE.value, 1_000))
        viewModel.onIntent(WorkspaceIntent.OnTreeChange(changed, true))
        advanceUntilIdle()

        assertEquals(
            listOf(null, 1),
            listOf(
                before?.width,
                viewModel.state.value.covers[PLATE]
                    ?.width
            )
        )
    }

    @Test
    fun `a file's picture is let go once its tab is not the one shown`() = runTest(testDispatcher) {
        attachmentStore.contents[PLATE] = Base64.decode(PNG_BASE64)
        val viewModel = started()

        viewModel.onIntent(WorkspaceIntent.OnOpen(PLATE))
        advanceUntilIdle()
        val read = viewModel.state.value.previews.keys
        viewModel.onIntent(WorkspaceIntent.OnOpen(WELCOME))

        assertEquals(
            setOf(PLATE) to emptySet(),
            read to viewModel.state.value.previews.keys
        )
    }

    @Test
    fun `a picture still being read when its tab closes is not kept`() = runTest(testDispatcher) {
        attachmentStore.contents[PLATE] = Base64.decode(PNG_BASE64)
        val viewModel = started()

        attachmentStore.gate.close()
        viewModel.onIntent(WorkspaceIntent.OnOpen(PLATE))
        runCurrent()
        viewModel.onIntent(WorkspaceIntent.OnCloseActive)
        attachmentStore.gate.open()
        advanceUntilIdle()

        assertEquals(emptySet(), viewModel.state.value.previews.keys)
    }

    private companion object {
        const val CARDS_IN_VIEW = 61
    }
}
