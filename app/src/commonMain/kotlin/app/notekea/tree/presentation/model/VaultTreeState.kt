package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.tree.domain.Bookmarks
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreeRow

/**
 * [isLoading] covers the first scan only; [rows] are [tree] flattened with the folders and sort of
 * [preferences]; [marked] are entries chosen beside the selected one, acted on together; [unclearToday] asks whether to
 * make today's note beside those that may be it.
 */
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
    /** Whether [tree] is the vault's: read at least once, and not failed. */
    val isLoaded: Boolean
        get() = !isLoading && loadError == null

    /** The entries chosen together: those marked with Mod+click or Shift+click ([marked]) and the selected one. */
    val chosen: Set<RelativePath>
        get() = marked + listOfNotNull(selectedPath)

    fun withPreferences(transform: (TreePreferences) -> TreePreferences): VaultTreeState =
        copy(preferences = transform(preferences))

    fun isChosen(path: RelativePath): Boolean = path == selectedPath || path in marked

    /**
     * What an action on [path] applies to: every entry chosen and shown when [path] is one of several, in the tree's
     * order, an entry inside a chosen folder going with its folder; else [path] alone.
     */
    fun actedOn(path: RelativePath): List<RelativePath> {
        // Only those seen: one in a folder closed since it was chosen is not acted on unseen.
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

    /** Whether [row] is a folder the selected entry is inside, the way to where the person is. */
    fun holdsSelection(row: TreeRow): Boolean = row is TreeRow.Folder &&
        selectedPath?.let { it != row.path && it.isWithin(row.path) } == true
}
