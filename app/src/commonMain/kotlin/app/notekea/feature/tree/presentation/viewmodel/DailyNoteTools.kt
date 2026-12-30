package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.feature.tree.domain.files.OpenDailyNoteUseCase

class DailyNoteTools(val vaultSettings: VaultSettingsReader, val openDailyNote: OpenDailyNoteUseCase)
