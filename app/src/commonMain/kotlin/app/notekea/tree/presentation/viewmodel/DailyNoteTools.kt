package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.tree.domain.OpenDailyNoteUseCase

/** Grouped so the sidebar's constructor stays short. */
class DailyNoteTools(
    val vaultSettings: VaultSettingsReader,
    val openDailyNote: OpenDailyNoteUseCase
)
