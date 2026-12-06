package app.notekea.suggestions.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.FindRelatedNotesUseCase
import app.notekea.core.notes.domain.templates.DailyNotes

/**
 * The notes at the vault's root that the notes like them say belong in a folder ([FolderVote]), by the vault's index;
 * a daily note, a template and a note the index cannot read are left out (`docs/suggestions.md`, PR D). Only the
 * notes [only] names are looked at: those that changed since the last look, as each asks the model.
 */
class FindFoldersUseCase(private val findRelatedNotes: FindRelatedNotesUseCase) {
    private val dailyNotes = DailyNotes()
    private val vote = FolderVote()

    suspend operator fun invoke(
        vaultPath: String,
        look: VaultLook,
        only: Collection<RelativePath>
    ): Map<RelativePath, Suggestion.Folder?> {
        val paths = look.notes.map { it.file.path }

        val isLeftOut = { path: RelativePath ->
            val isDay = dailyNotes.dateOf(path = path, settings = look.daily) != null
            look.isTemplate(path = path) || isDay
        }

        return rootNotesOf(look = look)
            .filter {
                it in only
            }
            .filterNot(isLeftOut)
            .associateWith { path ->
                val text = look.texts[path]?.body ?: return@associateWith null

                val related = findRelatedNotes(
                    vaultPath = vaultPath,
                    note = path,
                    text = text,
                    notes = paths
                )

                val notes = (related as? Outcome.Success)?.value ?: return@associateWith null

                vote.of(related = notes, isLeftOut = isLeftOut)?.let {
                    Suggestion.Folder(path = path, folder = it)
                }
            }
    }

    // The notes at the vault's root, the ones a folder may be said for.
    private fun rootNotesOf(look: VaultLook): List<RelativePath> = look
        .written
        .map { it.file.path }
        .filter {
            it.parent == null || it.parent?.isRoot == true
        }
}
