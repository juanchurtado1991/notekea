package app.notekea.editor.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase

/**
 * Renames an entry and updates the links to it, for callers that do not hold the vault's tree (the editor's title).
 * The vault is listed before the rename, so old links resolve as they did; the tree renames with
 * [RenameEntryUseCase] and [UpdateLinksAfterRenameUseCase] directly because it already knows every note.
 */
class RenameAndUpdateLinksUseCase(
    private val noteScanner: NoteScanner,
    private val renameEntry: RenameEntryUseCase,
    private val updateLinksAfterRename: UpdateLinksAfterRenameUseCase
) {
    suspend operator fun invoke(
        vaultPath: String,
        path: RelativePath,
        newName: String
    ): Outcome<RenamedEntry, NotesError> {
        val listing = when (val scanned = noteScanner.scan(vaultPath)) {
            is Outcome.Failure -> return scanned
            is Outcome.Success -> scanned.value
        }

        return when (
            val renamed = renameEntry(
                vaultPath,
                path,
                newName
            )
        ) {
            is Outcome.Failure -> {
                renamed
            }

            is Outcome.Success -> {
                val links = if (renamed.value == path) {
                    null
                } else {
                    updateLinksAfterRename(
                        vaultPath,
                        listing.files.map { it.path }.toSet(),
                        listing.attachments.map { it.path }.toSet(),
                        path,
                        renamed.value
                    )
                }

                Outcome.Success(
                    RenamedEntry(renamed.value, links)
                )
            }
        }
    }
}
