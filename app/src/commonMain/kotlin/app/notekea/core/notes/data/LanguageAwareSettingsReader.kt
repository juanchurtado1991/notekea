package app.notekea.core.notes.data

import app.notekea.core.domain.AppDispatchers
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.templates.DailyNoteLanguages
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import kotlinx.coroutines.withContext

/**
 * [settings] with the languages the vault's daily notes are named in, found by [languages] among its notes. The vault
 * is only listed when the format writes names, or to make a note, whose numbers follow the others' digits; one that
 * cannot be listed keeps the format's own.
 */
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
