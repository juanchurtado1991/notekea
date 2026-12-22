package app.notekea.shell.presentation.workspace

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.notes.domain.AttachmentStore
import app.notekea.editor.domain.EditorPreferencesStore
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.domain.WorkspaceStore

/** Grouped so the ViewModel's constructor stays short. */
class WorkspaceTools(
    val workspaceStore: WorkspaceStore,
    val editorPreferencesStore: EditorPreferencesStore,
    val getNoteCover: GetNoteCoverUseCase,
    val attachmentStore: AttachmentStore,
    val dispatchers: AppDispatchers
)
