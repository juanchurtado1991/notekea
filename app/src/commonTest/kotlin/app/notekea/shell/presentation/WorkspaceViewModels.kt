package app.notekea.shell.presentation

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
import app.notekea.editor.domain.FakeEditorPreferencesStore
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.presentation.workspace.WorkspaceTools
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import kotlinx.coroutines.CoroutineDispatcher

/** The workspace on fakes, its panes kept in [workspaces]. */
fun workspaceViewModel(
    dispatcher: CoroutineDispatcher,
    workspaces: FakeWorkspaceStore,
    preferences: FakeEditorPreferencesStore = FakeEditorPreferencesStore(),
    contents: FakeNoteContentStore = FakeNoteContentStore(),
    attachmentStore: FakeAttachmentStore = FakeAttachmentStore()
): WorkspaceViewModel = WorkspaceViewModel(
    VAULT,
    WorkspaceTools(
        workspaces,
        preferences,
        GetNoteCoverUseCase(contents, FakeVaultSettingsReader()),
        attachmentStore,
        FakeAppDispatchers(dispatcher)
    )
)

/** A tree with [notes] and nothing else. */
fun treeOf(notes: List<RelativePath>): VaultTree = notes.fold(VaultTree.EMPTY) { tree, path ->
    tree.withNote(NoteEntry(file(path.value), NoteMetadata.NONE))
}
