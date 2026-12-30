package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.notes.domain.files.CreateNoteUseCase
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.feature.tree.domain.files.ApplyTemplateUseCase
import app.notekea.feature.tree.domain.files.DuplicateNoteUseCase
import app.notekea.feature.tree.domain.files.MoveEntryUseCase

class NewNoteTools(
    val createNote: CreateNoteUseCase,
    val applyTemplate: ApplyTemplateUseCase,
    val vaultSettings: VaultSettingsReader,
    val duplicateNote: DuplicateNoteUseCase,
    val moveEntry: MoveEntryUseCase
)
