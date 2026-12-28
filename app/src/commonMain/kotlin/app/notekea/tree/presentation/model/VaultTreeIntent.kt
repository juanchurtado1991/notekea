package app.notekea.tree.presentation.model

import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.tree.domain.TreeSort
import kotlinx.coroutines.CompletableDeferred

/** Actions without a path apply to the selected entry. */
sealed interface VaultTreeIntent {
    /** Renaming, revealing, selecting, opening a row and the sidebar itself: the view model's second half. */
    sealed interface Selection : VaultTreeIntent

    /** Today's daily note and the days beside the selected one. */
    sealed interface Day : VaultTreeIntent

    data class OnChevronClick(val path: RelativePath) : VaultTreeIntent

    data object OnCollapseSelected : VaultTreeIntent

    data object OnDeleteCancel : VaultTreeIntent

    /** A copy of the note [path] is made beside it, named with [suffix] (the localized "copy"). */
    data class OnDuplicate(
        val path: RelativePath,
        val suffix: String
    ) : VaultTreeIntent

    /**
     * The entry [path] was dragged in the tree and dropped on [folder] (the vault's root for the empty part); with it,
     * the other entries chosen when it is one of them.
     */
    data class OnMoveInto(
        val path: RelativePath,
        val folder: RelativePath
    ) : VaultTreeIntent

    data object OnDeleteConfirm : VaultTreeIntent

    /**
     * Asks to delete [path] (the selected entry when none), and every entry chosen with it when it is one of several.
     */
    data class OnDeleteRequest(val path: RelativePath? = null) : VaultTreeIntent

    /** Deletes [path] alone, already confirmed outside the tree (a chart, in its tab). */
    data class OnDelete(val path: RelativePath) : VaultTreeIntent

    /** The note editor renamed [from] to [to]: the tabs, the bookmarks and the links to it follow. */
    data class OnEntryRenamed(
        val from: RelativePath,
        val to: RelativePath
    ) : VaultTreeIntent

    /** The chat moved [from] to [to], its links and bookmarks already with it: the tree follows. */
    data class OnMovedByChat(
        val from: RelativePath,
        val to: RelativePath
    ) : VaultTreeIntent

    /** The chat trashed [path], its bookmarks already gone: the tree lets it go. */
    data class OnTrashedByChat(val path: RelativePath) : VaultTreeIntent

    /** The vault or the window closes: [done] completes once the preferences and every rename's links are saved. */
    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : VaultTreeIntent

    data object OnErrorDismiss : VaultTreeIntent

    data object OnExpandSelected : VaultTreeIntent

    data object OnExpandAll : VaultTreeIntent

    data object OnCollapseAll : VaultTreeIntent

    /** Opens a file that is not a note with the system's app for it. */
    data class OnFileOpen(val path: RelativePath) : Selection

    /** A link in the open note [source] was clicked: select the note it leads to, creating a missing wiki link's. */
    data class OnFollowLink(
        val source: RelativePath,
        val target: String,
        val kind: LinkKind,
        val inBackground: Boolean = false
    ) : VaultTreeIntent

    /** [baseName] is the localized name of a new folder ("Untitled folder"). */
    data class OnNewFolderClick(val baseName: String) : VaultTreeIntent

    /** [baseName] is the localized name of a new note ("Untitled"). */
    data class OnNewNoteClick(val baseName: String) : VaultTreeIntent

    /** "New note from template" in the menu: the template picker opens for a new note in the selected folder. */
    data object OnNewNoteFromTemplateClick : VaultTreeIntent

    /**
     * A [template] chosen for a new note in [folder]: the note is made (named after [baseName], the localized
     * "Untitled") with its name ready to type, and filled from the template once it is named, so `{{title}}` is its
     * name.
     */
    data class OnNoteFromTemplate(
        val folder: RelativePath,
        val template: RelativePath,
        val baseName: String
    ) : VaultTreeIntent

    data object OnNoticeDismiss : VaultTreeIntent

    /** Something unexpected went wrong around the tree (the tabs): the sidebar's banner says so. */
    data object OnUnexpectedError : VaultTreeIntent

    /** The editor kept what it could not save of [note]: in [copy], or apart when even that failed (null). */
    data class OnUnsavedKept(
        val note: RelativePath,
        val copy: RelativePath?
    ) : VaultTreeIntent

    data object OnRenameCancel : Selection

    data object OnRenameConfirm : Selection

    /** Renames [path] to a [name] already typed outside the tree (a chart, in its tab). */
    data class OnRename(
        val path: RelativePath,
        val name: String
    ) : Selection

    data class OnRenameRequest(val path: RelativePath? = null) : Selection

    data class OnRenameTextChange(val text: String) : Selection

    data object OnRetryClick : Selection

    data class OnRevealRequest(val path: RelativePath) : Selection

    /** A row was clicked: it is selected and opens in a tab, behind the current one when [inBackground]. */
    data class OnRowClick(
        val path: RelativePath,
        val inBackground: Boolean = false
    ) : Selection

    /** Enter on the selected row: it opens in a tab, as a click does. */
    data object OnOpenSelected : Selection

    /** A note chosen outside the tree (the quick switcher): it is selected, with the folders above it expanded. */
    data class OnRevealNote(val path: RelativePath) : Selection

    /**
     * A folder or note named outside the tree (the status bar's path, the folder above a note's title): the sidebar
     * opens if it was hidden and selects it, with the folders above it expanded, without opening it.
     */
    data class OnRevealInTree(val path: RelativePath) : Selection

    /** Mod+click: [path] is chosen beside the others, or left out when it was chosen; nothing opens. */
    data class OnRowToggle(val path: RelativePath) : Selection

    /** Shift+click: every row from the selected one to [path] is chosen; nothing opens. */
    data class OnRowExtend(val path: RelativePath) : Selection

    /** Selects without opening or closing a folder (a right click before its menu); one of several chosen keeps all. */
    data class OnRowSelect(val path: RelativePath) : Selection

    /** A click or right click on the empty part of the tree: nothing is selected, so new entries go to the root. */
    data object OnSelectionClear : Selection

    data object OnSelectNext : Selection

    data class OnSidebarResize(val widthDp: Int) : Selection

    data object OnSidebarToggle : Selection

    /** The chat was asked for the sidebar: it shows, and stays when it already does. */
    data object OnSidebarShow : Selection

    data object OnSelectPrevious : Selection

    data class OnSortChange(val sort: TreeSort) : Selection

    /** "Today" or `Mod+D`: today's daily note is selected, created first if needed. */
    data object OnTodayClick : Day

    /** Today's note is made, though one the vault has may be it ([VaultTreeState.unclearToday]). */
    data object OnTodayCreate : Day

    data object OnTodayCancel : Day

    /** The daily note before ([step] -1) or after ([step] 1) the selected one is selected, when there is one. */
    data class OnDayStep(val step: Int) : Day
}
