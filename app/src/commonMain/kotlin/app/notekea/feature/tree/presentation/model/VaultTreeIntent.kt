package app.notekea.feature.tree.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.feature.tree.domain.tree.TreeSort
import kotlinx.coroutines.CompletableDeferred

/** Actions without a path apply to the selected entry. */
sealed interface VaultTreeIntent {
    sealed interface Selection : VaultTreeIntent

    sealed interface Day : VaultTreeIntent

    data class OnChevronClick(val path: RelativePath) : VaultTreeIntent

    data object OnCollapseSelected : VaultTreeIntent

    data object OnDeleteCancel : VaultTreeIntent

    data class OnDuplicate(val path: RelativePath, val suffix: String) : VaultTreeIntent

    data class OnMoveInto(val path: RelativePath, val folder: RelativePath) : VaultTreeIntent

    data object OnDeleteConfirm : VaultTreeIntent

    data class OnDeleteRequest(val path: RelativePath? = null) : VaultTreeIntent

    data class OnDelete(val path: RelativePath) : VaultTreeIntent

    data class OnEntryRenamed(val from: RelativePath, val to: RelativePath) : VaultTreeIntent

    data class OnMovedByChat(val from: RelativePath, val to: RelativePath) : VaultTreeIntent

    data class OnTrashedByChat(val path: RelativePath) : VaultTreeIntent

    /** [done] completes once the preferences and every rename's links are saved. */
    data class OnFlushRequest(val done: CompletableDeferred<Unit>) : VaultTreeIntent

    data object OnErrorDismiss : VaultTreeIntent

    data object OnExpandSelected : VaultTreeIntent

    data object OnExpandAll : VaultTreeIntent

    data object OnCollapseAll : VaultTreeIntent

    data class OnFileOpen(val path: RelativePath) : Selection

    data class OnFollowLink(
        val source: RelativePath,
        val target: String,
        val kind: LinkKind,
        val inBackground: Boolean = false
    ) : VaultTreeIntent

    data class OnNewFolderClick(val baseName: String) : VaultTreeIntent

    data class OnNewNoteClick(val baseName: String) : VaultTreeIntent

    data object OnNewNoteFromTemplateClick : VaultTreeIntent

    /** The template fills the note once it is named, so {{title}} is its name. */
    data class OnNoteFromTemplate(
        val folder: RelativePath,
        val template: RelativePath,
        val baseName: String
    ) : VaultTreeIntent

    data object OnNoticeDismiss : VaultTreeIntent

    data object OnUnexpectedError : VaultTreeIntent

    data class OnUnsavedKept(val note: RelativePath, val copy: RelativePath?) : VaultTreeIntent

    data object OnRenameCancel : Selection

    data object OnRenameConfirm : Selection

    data class OnRename(val path: RelativePath, val name: String) : Selection

    data class OnRenameRequest(val path: RelativePath? = null) : Selection

    data class OnRenameTextChange(val text: String) : Selection

    data object OnRetryClick : Selection

    data class OnRevealRequest(val path: RelativePath) : Selection

    data class OnRowClick(val path: RelativePath, val inBackground: Boolean = false) : Selection

    data object OnOpenSelected : Selection

    data class OnRevealNote(val path: RelativePath) : Selection

    data class OnRevealInTree(val path: RelativePath) : Selection

    data class OnRowToggle(val path: RelativePath) : Selection

    data class OnRowExtend(val path: RelativePath) : Selection

    data class OnRowSelect(val path: RelativePath) : Selection

    data object OnSelectionClear : Selection

    data object OnSelectNext : Selection

    data class OnSidebarResize(val widthDp: Int) : Selection

    data object OnSidebarToggle : Selection

    data object OnSidebarShow : Selection

    data object OnSelectPrevious : Selection

    data class OnSortChange(val sort: TreeSort) : Selection

    data object OnTodayClick : Day

    data object OnTodayCreate : Day

    data object OnTodayCancel : Day

    data class OnDayStep(val step: Int) : Day
}
