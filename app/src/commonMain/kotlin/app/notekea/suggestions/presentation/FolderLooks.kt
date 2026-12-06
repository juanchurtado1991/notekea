package app.notekea.suggestions.presentation

import app.notekea.core.notes.domain.RelativePath
import app.notekea.suggestions.domain.FindFoldersUseCase
import app.notekea.suggestions.domain.Suggestion
import app.notekea.suggestions.domain.VaultLook
import kotlin.time.Instant

/**
 * The folders said for the vault's root notes, kept between looks: a note is asked of the index again only when it
 * changed, as each asks the model.
 */
class FolderLooks(private val findFolders: FindFoldersUseCase) {
    private val said = mutableMapOf<RelativePath, Pair<Instant?, Suggestion.Folder?>>()

    suspend fun of(vaultPath: String, look: VaultLook): List<Suggestion.Folder> {
        val changed = look
            .notes
            .filter {
                said[it.file.path]?.first != it.file.modifiedAt || it.file.path !in said
            }
            .map { it.file.path }

        val times = look.notes.associate {
            it.file.path to it.file.modifiedAt
        }

        val found = findFolders(vaultPath = vaultPath, look = look, only = changed)
        changed.forEach { path -> said[path] = times[path] to found[path] }
        said.keys.retainAll(times.keys)
        return said.values.mapNotNull { it.second }
    }
}
