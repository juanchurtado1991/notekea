package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.feature.tree.domain.bookmarks.Bookmarks
import app.notekea.feature.tree.domain.tree.TreePreferences
import app.notekea.feature.tree.domain.tree.TreeRow

data class VaultTreeState(
    val vaultPath: String,
    val platformConventions: PlatformConventions,
    val isLoading: Boolean = true,
    val tree: VaultTree = VaultTree.EMPTY,
    val rows: List<TreeRow> = emptyList(),
    val preferences: TreePreferences = TreePreferences.DEFAULT,
    val selectedPath: RelativePath? = null,
    val marked: Set<RelativePath> = emptySet(),
    val dayNeighbors: DayNeighbors? = null,
    val dailyFolder: String = "",
    val templatesFolder: String = "",
    val bookmarks: Bookmarks = Bookmarks(),
    val isBookmarksExpanded: Boolean = true,
    val renaming: RenameDraft? = null,
    val pendingDelete: List<RelativePath> = emptyList(),
    val unclearToday: NotesError.DayUnclear? = null,
    val notice: TreeNotice? = null,
    val loadError: NotesError? = null,
    val actionError: NotesError? = null,
    val hasUnexpectedError: Boolean = false
) {
    val isLoaded: Boolean
        get() = !isLoading && loadError == null

    val chosen: Set<RelativePath>
        get() = marked + listOfNotNull(selectedPath)

    fun withPreferences(transform: (TreePreferences) -> TreePreferences): VaultTreeState =
        copy(preferences = transform(preferences))

    fun isChosen(path: RelativePath): Boolean = path == selectedPath || path in marked

    fun actedOn(path: RelativePath): List<RelativePath> {
        // Only shown entries: one in a folder closed since it was chosen is not acted on unseen.
        val order = rows.map { it.path }

        val all = chosen.filter {
            it in order
        }

        if (path !in all || all.size < 2) return listOf(path)

        return all
            .filterNot { entry ->
                all.any {
                    it != entry && entry.isWithin(it)
                }
            }.sortedBy { order.indexOf(it) }
    }

    fun holdsSelection(row: TreeRow): Boolean = row is TreeRow.Folder &&
        selectedPath?.let { it != row.path && it.isWithin(row.path) } == true
}
