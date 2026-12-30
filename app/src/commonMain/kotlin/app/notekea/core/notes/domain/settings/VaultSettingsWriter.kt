package app.notekea.core.notes.domain.settings

import app.notekea.core.common.Outcome
import app.notekea.core.notes.domain.NotesError

interface VaultSettingsWriter {
    suspend fun setAttachmentFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError>

    suspend fun setDailyNotes(
        vaultPath: String,
        folder: String,
        format: String
    ): Outcome<Unit, NotesError>

    suspend fun setTemplatesFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError>
}
