package app.notekea.tree.presentation.viewmodel

import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.tree.domain.OpenDailyNoteUseCase

class DailyNoteTools(val vaultSettings: VaultSettingsReader, val openDailyNote: OpenDailyNoteUseCase)
