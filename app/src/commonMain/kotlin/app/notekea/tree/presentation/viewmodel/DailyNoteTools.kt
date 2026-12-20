package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.tree.domain.OpenDailyNoteUseCase

/** What the sidebar needs for daily notes, given together so its constructor stays short. */
class DailyNoteTools(
    val vaultSettings: VaultSettingsReader,
    val openDailyNote: OpenDailyNoteUseCase
)
