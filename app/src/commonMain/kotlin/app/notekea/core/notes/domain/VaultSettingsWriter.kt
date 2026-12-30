package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

interface VaultSettingsWriter {
    suspend fun setAttachmentFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError>

    suspend fun setDailyNotes(
        vaultPath: String,
        folder: String,
        format: String
    ): Outcome<Unit, NotesError>

    suspend fun setTemplatesFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError>
}
