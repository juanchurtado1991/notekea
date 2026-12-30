package app.notekea.shell.presentation

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.attachments.FakeAttachmentStore
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.file
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.settings.FakeVaultSettingsReader
import app.notekea.feature.editor.domain.note.FakeEditorPreferencesStore
import app.notekea.shell.domain.FakeWorkspaceStore
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.presentation.workspace.WorkspaceTools
import app.notekea.shell.presentation.workspace.WorkspaceViewModel
import kotlinx.coroutines.CoroutineDispatcher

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

fun treeOf(notes: List<RelativePath>): VaultTree = notes.fold(VaultTree.EMPTY) { tree, path ->
    tree.withNote(NoteEntry(file(path.value), NoteMetadata.NONE))
}
