package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.templates.DayNeighbors
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.tree.domain.Bookmarks
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreeRow
import app.notekea.tree.domain.TreeSort

/**
 * State of the vault sidebar. [isLoading] covers the first scan only; later changes keep the rows on screen. [rows] are
 * [tree] flattened with [expandedFolders] and [sort]. A refused rename stays in [renaming]; [dayNeighbors] is a
 * selected daily note's date and neighbors; [marked] are entries chosen beside the selected one, acted on together;
 * [dailyFolder] and [templatesFolder] are where those notes are kept.
 */
data class VaultTreeState(
    val vaultPath: String,
    val platformConventions: PlatformConventions,
    val isLoading: Boolean = true,
    val tree: VaultTree = VaultTree.EMPTY,
    val rows: List<TreeRow> = emptyList(),
    val expandedFolders: Set<RelativePath> = emptySet(),
    val sort: TreeSort = TreeSort.NAME,
    val sidebarWidthDp: Int = TreePreferences.DEFAULT_SIDEBAR_WIDTH_DP,
    val isSidebarCollapsed: Boolean = false,
    val selectedPath: RelativePath? = null,
    val marked: Set<RelativePath> = emptySet(),
    val dayNeighbors: DayNeighbors? = null,
    val dailyFolder: String = "",
    val templatesFolder: String = "",
    val bookmarks: Bookmarks = Bookmarks(),
    val isBookmarksExpanded: Boolean = true,
    val renaming: RenameDraft? = null,
    val pendingDelete: List<RelativePath> = emptyList(),
    val notice: TreeNotice? = null,
    val loadError: NotesError? = null,
    val actionError: NotesError? = null,
    val hasUnexpectedError: Boolean = false
) {
    /** The entries chosen together: those marked with Mod+click or Shift+click ([marked]) and the selected one. */
    val chosen: Set<RelativePath>
        get() = marked + listOfNotNull(selectedPath)

    /** Whether [path] is one of the entries chosen. */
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
                    it != entry && entry.isWithin(folder = it)
                }
            }
            .sortedBy { order.indexOf(it) }
    }

    /** Whether [row] is a folder the selected entry is inside, the way to where the person is. */
    fun holdsSelection(row: TreeRow): Boolean = row is TreeRow.Folder &&
        selectedPath?.let { it != row.path && it.isWithin(folder = row.path) } == true
}
