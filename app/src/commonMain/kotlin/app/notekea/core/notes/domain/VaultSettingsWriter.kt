package app.notekea.core.notes.domain

import app.notekea.core.domain.Outcome

/**
 * Writes the vault settings where Obsidian keeps them, so both apps agree; every other setting in those files is kept.
 */
interface VaultSettingsWriter {
    /** `attachmentFolderPath` of `.obsidian/app.json`. */
    suspend fun setAttachmentFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError>

    /** `folder` and `format` of `.obsidian/daily-notes.json`. */
    suspend fun setDailyNotes(
        vaultPath: String,
        folder: String,
        format: String
    ): Outcome<Unit, NotesError>

    /** `folder` of `.obsidian/templates.json`. */
    suspend fun setTemplatesFolder(vaultPath: String, folder: String): Outcome<Unit, NotesError>
}
