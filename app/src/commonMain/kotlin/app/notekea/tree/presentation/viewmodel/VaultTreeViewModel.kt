package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.CreateFolderUseCase
import app.notekea.tree.domain.FileRevealer
import app.notekea.tree.domain.FlattenTreeUseCase
import app.notekea.tree.domain.FollowLinkUseCase
import app.notekea.tree.domain.ObserveVaultTreeUseCase
import app.notekea.tree.domain.Trash
import app.notekea.tree.domain.TreePreferences
import app.notekea.tree.domain.TreePreferencesStore
import app.notekea.tree.presentation.model.BookmarkIntent
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.TimeSource

/**
 * Vault sidebar: shows the vault tree, kept up to date by the file watcher, and runs the actions on its entries. The
 * expanded folders and the sort are restored when the vault opens and saved on every change; the rows are flattened
 * again whenever they or the tree change. Bookmarks, daily notes, templates and renaming are parts of their own.
 */
class VaultTreeViewModel(
    private val vaultPath: String,
    platformConventions: PlatformConventions,
    private val observeVaultTree: ObserveVaultTreeUseCase,
    private val flattenTree: FlattenTreeUseCase,
    private val newNotes: NewNoteTools,
    private val createFolder: CreateFolderUseCase,
    renameEntry: RenameEntryUseCase,
    private val trash: Trash,
    fileRevealer: FileRevealer,
    updateLinksAfterRename: UpdateLinksAfterRenameUseCase,
    private val followLink: FollowLinkUseCase,
    private val treePreferencesStore: TreePreferencesStore,
    fileOpener: FileOpener,
    days: DailyNoteTools,
    bookmarkStore: BookmarkStore
) : BaseViewModel<VaultTreeState, VaultTreeIntent, VaultTreeEffect>(
        VaultTreeState(vaultPath, platformConventions)
    ) {
    private val host = object :
        TreeHost,
        ViewModelHost<VaultTreeState, VaultTreeEffect> by hostOf(::showUnexpectedError) {
        override fun updateTree(transform: (VaultTreeState) -> VaultTreeState) = this@VaultTreeViewModel.updateTree(
            transform
        )

        override fun open(path: RelativePath?) = this@VaultTreeViewModel.open(path)

        override fun reveal(path: RelativePath) = this@VaultTreeViewModel.reveal(path)
    }
    private val files = TreeFiles(host, vaultPath, fileOpener, fileRevealer)
    private val bookmarks = TreeBookmarks(
        host,
        vaultPath,
        bookmarkStore
    )
    private val dailyNotes = TreeDays(host, vaultPath, days)
    private val templates = TreeTemplates(host, vaultPath, newNotes)
    private val renaming = TreeRenaming(host, vaultPath, renameEntry, updateLinksAfterRename, bookmarks, templates)

    init {
        launchGuarded(::showUnexpectedError) {
            val preferences = treePreferencesStore.read(vaultPath)
            updateTree { restorePreferences(it, preferences) }
            dailyNotes.loadSettings()
            templates.loadSettings()
            bookmarks.load()
            observe()
        }
    }

    override fun handleIntent(intent: VaultTreeIntent) {
        when (intent) {
            is VaultTreeIntent.OnChevronClick -> {
                updateTree { reduceToggleFolder(it, intent.path) }
            }

            VaultTreeIntent.OnCollapseSelected -> {
                updateTree(::reduceCollapseSelected)
            }

            VaultTreeIntent.OnDeleteCancel -> {
                reduce { it.copy(pendingDelete = emptyList()) }
            }

            VaultTreeIntent.OnDeleteConfirm -> {
                delete()
            }

            is VaultTreeIntent.OnEntryRenamed -> {
                renaming.onRenamedElsewhere(intent)
            }

            is VaultTreeIntent.OnDeleteRequest -> {
                reduce { state ->
                    val path = intent.path ?: state.selectedPath

                    val asked = if (intent.isWithChosen) {
                        path?.let(state::actedOn)
                    } else {
                        listOfNotNull(path)
                    }

                    state.copy(pendingDelete = asked.orEmpty())
                }
            }

            VaultTreeIntent.OnErrorDismiss -> {
                reduce { it.copy(actionError = null, hasUnexpectedError = false) }
            }

            VaultTreeIntent.OnExpandSelected -> {
                updateTree(::reduceExpandSelected)
            }

            VaultTreeIntent.OnExpandAll -> {
                updateTree { it.copy(expandedFolders = it.tree.folders) }
            }

            VaultTreeIntent.OnCollapseAll -> {
                updateTree { it.copy(expandedFolders = emptySet()) }
            }

            is VaultTreeIntent.OnFollowLink -> {
                follow(intent)
            }

            is VaultTreeIntent.OnNewFolderClick -> {
                create(intent.baseName, true)
            }

            is VaultTreeIntent.OnMoveInto -> {
                // A folder never goes into itself or into a folder inside it.
                val moved = state
                    .value
                    .actedOn(path = intent.path)
                    .filterNot { intent.folder.isWithin(it) }

                if (renaming.moveInto(moved, intent.folder, newNotes.moveEntry)) {
                    reduce { it.copy(marked = emptySet()) }
                }
            }

            is VaultTreeIntent.OnDuplicate -> {
                duplicate(intent)
            }

            is VaultTreeIntent.OnNewNoteClick -> {
                create(intent.baseName, false)
            }

            VaultTreeIntent.OnNewNoteFromTemplateClick -> {
                templates.choose()
            }

            is VaultTreeIntent.OnNoteFromTemplate -> {
                templates.create(intent)
            }

            VaultTreeIntent.OnNoticeDismiss -> {
                reduce { it.copy(notice = null) }
            }

            VaultTreeIntent.OnUnexpectedError, is VaultTreeIntent.OnUnsavedKept -> {
                tellFromOutside(
                    intent
                )
            }

            is VaultTreeIntent.Selection -> {
                handleSelection(intent)
            }

            is BookmarkIntent -> {
                bookmarks.onIntent(intent)
            }

            is VaultTreeIntent.Day -> {
                dailyNotes.onIntent(intent)
            }
        }

        dailyNotes.update()
    }

    // The intents of renaming, revealing, selecting and the sidebar: the rest of [handleIntent].
    private fun handleSelection(intent: VaultTreeIntent.Selection) {
        when (intent) {
            VaultTreeIntent.OnRenameCancel -> {
                renaming.cancel()
            }

            VaultTreeIntent.OnRenameConfirm -> {
                renaming.confirm()
            }

            is VaultTreeIntent.OnRenameRequest -> {
                renaming.start(intent.path)
            }

            is VaultTreeIntent.OnRenameTextChange -> {
                renaming.changeText(intent.text)
            }

            VaultTreeIntent.OnRetryClick -> {
                retry()
            }

            is VaultTreeIntent.OnRevealRequest -> {
                files.showInFileManager(intent.path)
            }

            is VaultTreeIntent.OnRevealNote -> {
                reveal(intent.path)
            }

            is VaultTreeIntent.OnRevealInTree -> {
                revealInTree(intent.path)
            }

            is VaultTreeIntent.OnRowClick -> {
                clickRow(intent.path, intent.inBackground)
            }

            VaultTreeIntent.OnOpenSelected -> {
                openSelected()
            }

            is VaultTreeIntent.OnRowSelect -> {
                reduce {
                    if (it.isChosen(intent.path)) {
                        it
                    } else {
                        it.copy(selectedPath = intent.path, marked = emptySet())
                    }
                }
            }

            is VaultTreeIntent.OnRowToggle -> {
                reduce { reduceToggle(it, intent.path) }
            }

            is VaultTreeIntent.OnRowExtend -> {
                reduce { reduceExtend(it, intent.path) }
            }

            VaultTreeIntent.OnSelectionClear -> {
                reduce { it.copy(selectedPath = null, marked = emptySet()) }
            }

            VaultTreeIntent.OnSelectNext, VaultTreeIntent.OnSelectPrevious -> {
                moveSelection(
                    intent
                )
            }

            is VaultTreeIntent.OnSidebarResize -> {
                resizeSidebar(intent.widthDp)
            }

            VaultTreeIntent.OnSidebarToggle -> {
                updateTree { it.copy(isSidebarCollapsed = !it.isSidebarCollapsed) }
            }

            is VaultTreeIntent.OnSortChange -> {
                updateTree { it.copy(sort = intent.sort) }
            }

            is VaultTreeIntent.OnFileOpen -> {
                files.openWithApp(intent.path)
            }
        }
    }

    /** The editors and the tabs have no banner of their own: the sidebar's says what happened to them. */
    private fun tellFromOutside(intent: VaultTreeIntent) {
        reduce {
            if (intent is VaultTreeIntent.OnUnsavedKept) {
                it.copy(notice = unsavedNotice(intent))
            } else {
                it.copy(hasUnexpectedError = true)
            }
        }
    }

    private fun moveSelection(intent: VaultTreeIntent) {
        val step = if (intent == VaultTreeIntent.OnSelectNext) 1 else -1
        reduce { reduceSelectionMove(it, step) }
    }

    private fun openSelected() {
        state.value.selectedPath?.let { clickRow(it, false) }
    }

    /**
     * A note, file or folder clicked (or chosen with Enter) opens in a tab; a folder also opens or closes in the tree.
     */
    private fun clickRow(path: RelativePath, inBackground: Boolean) {
        updateTree { reduceRowClick(it, path) }
        open(path, inBackground)
    }

    /** An entry chosen outside the tree (the quick switcher) is selected with its folders open, and opened in a tab. */
    private fun reveal(path: RelativePath) {
        updateTree { reduceReveal(it, path) }
        open(path)
    }

    /** Asks the tabs to open [path]; [inBackground] keeps the current tab shown (a middle click). */
    private fun open(path: RelativePath?, inBackground: Boolean = false) {
        path?.let {
            emit(
                VaultTreeEffect.OpenEntry(it, inBackground)
            )
        }
    }

    /**
     * A folder or file named outside the tree (the status bar, the folder above a title) is shown in Files, opening the
     * sidebar if it was hidden; a note chosen in the quick switcher goes to [reveal].
     */
    private fun revealInTree(path: RelativePath) {
        updateTree { reduceReveal(state = it, path = path).copy(isSidebarCollapsed = false) }
    }

    /**
     * Creates a note or folder in the selected folder; a hidden sidebar opens first, so the new entry is seen where it
     * went, with its name ready to type.
     */
    private fun create(baseName: String, isFolder: Boolean) {
        if (state.value.isSidebarCollapsed) {
            updateTree { it.copy(isSidebarCollapsed = false) }
        }

        launchGuarded(::showUnexpectedError) {
            val folder = targetFolder(state.value)

            val outcome = if (isFolder) {
                createFolder(vaultPath, folder, baseName)
            } else {
                newNotes.createNote(vaultPath, folder, baseName)
            }

            updateTree { reduceCreated(it, outcome, isFolder) }

            if (!isFolder) open(outcome.valueOrNull())
        }
    }

    private fun duplicate(intent: VaultTreeIntent.OnDuplicate) {
        launchGuarded(::showUnexpectedError) {
            val outcome = newNotes.duplicateNote(
                vaultPath,
                intent.path,
                intent.suffix
            )

            // As a new note: it shows in the tree with its name ready to change.
            updateTree { reduceCreated(it, outcome, false) }
        }
    }

    // Each entry asked about goes to the trash in turn; one refused stops there, saying why.
    private fun delete() {
        val paths = state.value.pendingDelete.ifEmpty {
            return
        }

        // Asked no more before the trash ends, so a second Enter does not trash the entry again.
        reduce { it.copy(pendingDelete = emptyList(), marked = emptySet()) }

        launchGuarded(::showUnexpectedError) {
            for (path in paths) {
                val outcome = trash.moveToTrash(vaultPath, path)
                updateTree { reduceDeleted(it, path, outcome) }
                if (outcome !is Outcome.Success) break
                bookmarks.change { it.deleted(path) }
                emit(VaultTreeEffect.EntryDeleted(path))
            }
        }
    }

    private suspend fun observe() {
        val start = TimeSource.Monotonic.markNow()
        var isFirstTree = true

        observeVaultTree(vaultPath = vaultPath).collect { outcome ->
            when (outcome) {
                is Outcome.Failure -> {
                    reduce { reduceLoadFailed(it, outcome.error) }
                }

                is Outcome.Success -> {
                    if (isFirstTree) {
                        logger.i {
                            TREE_LOADED_MESSAGE + outcome.value.notes.size + NOTES_IN +
                                start.elapsedNow()
                        }
                    }

                    isFirstTree = false

                    updateTree {
                        reduceTreeLoaded(
                            it,
                            renaming.withPending(outcome.value)
                        )
                    }
                }
            }
        }
    }

    /** Selects the note a clicked link leads to; a created note joins the tree at once, before the watcher sees it. */
    private fun follow(intent: VaultTreeIntent.OnFollowLink) {
        launchGuarded(::showUnexpectedError) {
            val outcome = followLink(
                vaultPath,
                state.value.tree.notes.keys,
                intent.source,
                intent.target,
                intent.kind
            )

            updateTree { reduceFollowedLink(it, outcome) }

            open(
                outcome.valueOrNull()?.path,
                intent.inBackground
            )
        }
    }

    private fun resizeSidebar(widthDp: Int) {
        updateTree {
            it.copy(sidebarWidthDp = TreePreferences.clampSidebarWidth(widthDp))
        }
    }

    private fun retry() {
        if (state.value.loadError == null) return

        reduce {
            it.copy(
                isLoading = it.tree.notes.isEmpty() && it.tree.folders.isEmpty(),
                loadError = null
            )
        }

        launchGuarded(::showUnexpectedError) { observe() }
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        reduce { it.copy(isLoading = false, hasUnexpectedError = true) }
    }

    /** Applies [transform], flattens the rows again and saves the expanded folders and sort if they changed. */
    private fun updateTree(transform: (VaultTreeState) -> VaultTreeState) {
        val before = state.value

        reduce { current ->
            val next = transform(current)

            // A change of selection, rename or dialog leaves the rows as they are: flattening walks the whole vault.
            val isLayoutSame =
                next.tree === current.tree &&
                    next.expandedFolders == current.expandedFolders &&
                    next.sort == current.sort

            if (isLayoutSame) {
                next
            } else {
                next.copy(
                    rows = flattenTree(
                        next.tree,
                        next.expandedFolders,
                        next.sort
                    )
                )
            }
        }

        val after = state.value
        dailyNotes.update()
        val preferences = preferencesOf(after)

        val hasNewPreferences = preferences != preferencesOf(before) && !after.isLoading

        if (hasNewPreferences) {
            launchGuarded(::showUnexpectedError) {
                treePreferencesStore.write(vaultPath, preferences)
            }
        }
    }

    companion object {
        private const val NOTES_IN = " notes in "
        private const val TREE_LOADED_MESSAGE = "Vault tree loaded: "
        private const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the vault tree"
    }
}
