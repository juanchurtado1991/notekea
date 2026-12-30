package app.notekea.shell.presentation

import androidx.compose.ui.unit.IntSize
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.attachments.FakeAttachmentStore
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.editor.domain.note.FakeEditorPreferencesStore
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.presentation.workspace.WorkspaceIntent
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent

@OptIn(ExperimentalCoroutinesApi::class)
abstract class WorkspaceViewModelTestBase : ViewModelTestBase() {
    protected val workspaces = FakeWorkspaceStore()
    protected val preferences = FakeEditorPreferencesStore()
    protected val contents = FakeNoteContentStore()
    protected val attachmentStore = FakeAttachmentStore()

    protected val tree = treeOf(listOf(AREPAS, WELCOME))
        .withAttachment(file(PLATE.value))
        .withAttachment(file(BROKEN.value))

    protected fun TestScope.started(isLoaded: Boolean = true): WorkspaceViewModel {
        val viewModel = workspaceViewModel(
            testDispatcher,
            workspaces,
            preferences,
            contents,
            attachmentStore
        )

        if (isLoaded) {
            viewModel.onIntent(WorkspaceIntent.OnTreeChange(tree, true))
        }

        advanceUntilIdle()
        runCurrent()

        return viewModel
    }

    protected companion object {
        const val SLOW_SAVE_MILLIS = 1_000L
        val COVER_SIZE = IntSize(336, 252)
        const val PNG_BASE64 =
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII="
        val AREPAS = RelativePath("Recipes/Arepas.md")
        val BROKEN = RelativePath("attachments/broken.png")
        val GONE = RelativePath("Gone.md")
        val PLATE = RelativePath("attachments/plate.png")
        val RECIPES = RelativePath("Recipes")
        val WELCOME = RelativePath("Welcome.md")
    }
}
