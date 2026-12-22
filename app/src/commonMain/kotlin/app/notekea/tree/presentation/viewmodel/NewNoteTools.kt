package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.CreateNoteUseCase
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.tree.domain.ApplyTemplateUseCase
import app.notekea.tree.domain.DuplicateNoteUseCase
import app.notekea.tree.domain.MoveEntryUseCase

/** What the sidebar needs to make notes, grouped so its constructor stays short. */
class NewNoteTools(
    val createNote: CreateNoteUseCase,
    val applyTemplate: ApplyTemplateUseCase,
    val vaultSettings: VaultSettingsReader,
    val duplicateNote: DuplicateNoteUseCase,
    val moveEntry: MoveEntryUseCase
)
