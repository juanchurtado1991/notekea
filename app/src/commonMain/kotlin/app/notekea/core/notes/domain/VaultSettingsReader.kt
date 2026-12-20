package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.notes.domain.templates.Templates

/** Obsidian's settings of a vault (in `.obsidian`) that Notekea follows. */
interface VaultSettingsReader {
    /** The `attachmentFolderPath` setting, or null when the vault has none or it cannot be read. */
    suspend fun attachmentFolderPath(vaultPath: String): String?

    /**
     * The Daily notes plugin's settings (`.obsidian/daily-notes.json`): blank fields as Obsidian reads them (the vault
     * root, `YYYY-MM-DD`, no template), and null when the vault has no such file or it cannot be read.
     */
    suspend fun dailyNotes(vaultPath: String): DailyNoteSettings?

    /**
     * The Templates plugin's settings (`.obsidian/templates.json`): blank fields as Obsidian reads them (the vault
     * root, `YYYY-MM-DD`, `HH:mm`), and null when the vault has no such file or it cannot be read.
     */
    suspend fun templates(vaultPath: String): TemplateSettings?

    /** [dailyNotes], or Notekea's defaults when the vault has no such file or it cannot be read. */
    suspend fun dailyNotesOrDefault(vaultPath: String): DailyNoteSettings

    /** [templates], or Notekea's defaults when the vault has no such file or it cannot be read. */
    suspend fun templatesOrDefault(vaultPath: String): TemplateSettings
}
