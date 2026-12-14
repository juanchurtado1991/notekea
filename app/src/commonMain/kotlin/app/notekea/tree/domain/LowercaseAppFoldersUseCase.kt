package app.notekea.tree.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.memory.domain.MemoryNote
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.VaultSettingsReader
import app.notekea.core.notes.domain.WebSourcesFolder
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import app.notekea.core.notes.domain.templates.TemplateSettings

/**
 * The folders an older Notekea made, renamed in lowercase when a vault opens (2026-12-14): "Journal" is "journal", the
 * links following. One Obsidian's settings name is the person's; the test vaults of `smoke-data` stay as they are.
 */
class LowercaseAppFoldersUseCase(
    private val noteScanner: NoteScanner,
    private val vaultSettings: VaultSettingsReader,
    private val renameEntry: RenameEntryUseCase,
    private val updateLinksAfterRename: UpdateLinksAfterRenameUseCase
) {
    /** The folders renamed, each from its old path to its new one. */
    suspend operator fun invoke(vaultPath: String): List<Pair<RelativePath, RelativePath>> {
        val parts = vaultPath.replace(oldChar = '\\', newChar = '/').split('/')
        if (FIXTURES in parts) return emptyList()

        val daily = vaultSettings.dailyNotes(vaultPath = vaultPath)
        val templates = vaultSettings.templates(vaultPath = vaultPath)

        val wanted = listOfNotNull(
            DailyNoteSettings.DEFAULT_FOLDER.takeIf { daily == null },
            TemplateSettings.DEFAULT_FOLDER.takeIf { templates == null },
            MemoryNote.FOLDER.value,
            WebSourcesFolder.PATH.value
        )

        return wanted.mapNotNull { renamed(vaultPath = vaultPath, wanted = it) }
    }

    private suspend fun renamed(
        vaultPath: String,
        wanted: String
    ): Pair<RelativePath, RelativePath>? {
        val scanned = noteScanner.scan(vaultPath = vaultPath)
        val listing = (scanned as? Outcome.Success)?.value ?: return null

        val named = listing.folders.filter {
            it.parent == RelativePath.ROOT && it.value.equals(other = wanted, ignoreCase = true)
        }

        val old = named.singleOrNull()?.takeIf { it.value != wanted } ?: return null

        val outcome = renameEntry(vaultPath = vaultPath, path = old, newName = wanted)
        val to = (outcome as? Outcome.Success)?.value ?: return null

        updateLinksAfterRename(
            vaultPath = vaultPath,
            notesBefore = listing.files.map { it.path }.toSet(),
            attachmentsBefore = listing.attachments.map { it.path }.toSet(),
            from = old,
            to = to
        )

        return old to to
    }

    private companion object {
        const val FIXTURES = "smoke-data"
    }
}
