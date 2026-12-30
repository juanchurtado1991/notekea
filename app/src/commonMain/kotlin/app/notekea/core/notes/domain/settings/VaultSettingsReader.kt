package app.notekea.core.notes.domain.settings

import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings

interface VaultSettingsReader {
    suspend fun attachmentFolderPath(vaultPath: String): String?

    suspend fun dailyNotes(vaultPath: String): DailyNoteSettings?

    suspend fun templates(vaultPath: String): TemplateSettings?

    suspend fun dailyNotesOrDefault(vaultPath: String): DailyNoteSettings

    suspend fun dailyNotesForNew(vaultPath: String): DailyNoteSettings

    suspend fun templatesOrDefault(vaultPath: String): TemplateSettings
}
