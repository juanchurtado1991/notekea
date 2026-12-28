package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings
import kotlinx.coroutines.CompletableDeferred

/** Obsidian's vault settings in memory: none unless a test sets them. Those of days wait for [dailyNotesReady]. */
class FakeVaultSettingsReader(
    var attachmentFolder: String? = null,
    var dailyNotes: DailyNoteSettings? = null,
    var templates: TemplateSettings? = null
) : VaultSettingsReader {
    var dailyNotesReady: CompletableDeferred<Unit>? = null

    // How often the settings of days were read: each lists the vault where days are named.
    var dailyReads = 0

    override suspend fun attachmentFolderPath(vaultPath: String): String? = attachmentFolder

    override suspend fun dailyNotes(vaultPath: String): DailyNoteSettings? {
        dailyReads++
        dailyNotesReady?.await()
        return dailyNotes
    }

    override suspend fun templates(vaultPath: String): TemplateSettings? = templates

    override suspend fun dailyNotesOrDefault(vaultPath: String): DailyNoteSettings =
        dailyNotes(vaultPath) ?: DailyNoteSettings.DEFAULT

    override suspend fun dailyNotesForNew(vaultPath: String): DailyNoteSettings = dailyNotesOrDefault(vaultPath)

    override suspend fun templatesOrDefault(vaultPath: String): TemplateSettings = templates ?: TemplateSettings.DEFAULT
}
