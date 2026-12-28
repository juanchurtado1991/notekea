package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings

/** Obsidian's vault settings that Notekea follows. */
interface VaultSettingsReader {
    /** Null when the vault has none or it cannot be read. */
    suspend fun attachmentFolderPath(vaultPath: String): String?

    /**
     * Blank fields as Obsidian reads them (vault root, `YYYY-MM-DD`, no template); null when there is no readable file.
     */
    suspend fun dailyNotes(vaultPath: String): DailyNoteSettings?

    /** Blank fields as Obsidian reads them (vault root, `YYYY-MM-DD`, `HH:mm`); null when there is no readable file. */
    suspend fun templates(vaultPath: String): TemplateSettings?

    suspend fun dailyNotesOrDefault(vaultPath: String): DailyNoteSettings

    /** As [dailyNotesOrDefault], with all that naming a new note needs of the vault's, which may take listing them. */
    suspend fun dailyNotesForNew(vaultPath: String): DailyNoteSettings = dailyNotesOrDefault(vaultPath)

    suspend fun templatesOrDefault(vaultPath: String): TemplateSettings
}
