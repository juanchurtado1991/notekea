package app.notekea.shell.presentation.workspace

import app.notekea.core.common.AppDispatchers
import app.notekea.core.notes.domain.attachments.AttachmentStore
import app.notekea.feature.editor.domain.note.EditorPreferencesStore
import app.notekea.shell.domain.GetNoteCoverUseCase
import app.notekea.shell.domain.WorkspaceStore

class WorkspaceTools(
    val workspaceStore: WorkspaceStore,
    val editorPreferencesStore: EditorPreferencesStore,
    val getNoteCover: GetNoteCoverUseCase,
    val attachmentStore: AttachmentStore,
    val dispatchers: AppDispatchers
)
