package app.notekea.core.notes.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.time.MomentFormat
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.settings.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteLanguages
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import kotlinx.coroutines.withContext

class LanguageAwareSettingsReader(
    private val settings: VaultSettingsReader,
    private val noteScanner: NoteScanner,
    private val languages: DailyNoteLanguages,
    private val dispatchers: AppDispatchers
) : VaultSettingsReader by settings {
    override suspend fun dailyNotes(vaultPath: String): DailyNoteSettings? =
        settings.dailyNotes(vaultPath)?.let { withLanguages(vaultPath, it) }

    override suspend fun dailyNotesOrDefault(vaultPath: String): DailyNoteSettings =
        withLanguages(vaultPath, settings.dailyNotesOrDefault(vaultPath))

    override suspend fun dailyNotesForNew(vaultPath: String): DailyNoteSettings =
        learned(vaultPath, settings.dailyNotesOrDefault(vaultPath))

    private suspend fun withLanguages(vaultPath: String, daily: DailyNoteSettings): DailyNoteSettings =
        if (MomentFormat.isOfLanguage(daily.format)) learned(vaultPath, daily) else daily

    private suspend fun learned(vaultPath: String, daily: DailyNoteSettings): DailyNoteSettings {
        val listing = noteScanner.scan(vaultPath).valueOrNull() ?: return daily
        val notes = listing.files.map { it.path }
        return withContext(dispatchers.default) { languages.of(notes, daily) }
    }
}
