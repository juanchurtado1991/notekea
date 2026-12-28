package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.FileOpener
import app.notekea.core.notes.domain.FileRevealer
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.CreateFolderUseCase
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.TimeSource

/**
 * Vault sidebar: the vault tree, kept up to date by the file watcher, and the actions on its entries; expanded folders
 * and sort are restored on open and saved on every change. It lives as the vault is open, so the vault's note texts
 * ([NoteTextCache]) follow its tree and are let go with it.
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
    private val noteTextCache: NoteTextCache,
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

        override fun create(
            isFolder: Boolean,
            onCreated: (RelativePath) -> Unit,
            make: suspend () -> Outcome<RelativePath, NotesError>
        ) = this@VaultTreeViewModel.create(isFolder, onCreated, make)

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

    // Whether the vault's files are known from the disk, not only remembered, or will not be: its scan failed.
    private val isScanned = MutableStateFlow(false)

    private val savingPreferences = Mutex()
    private var arePreferencesRestored = false

    private val renaming = TreeRenaming(
        host,
        vaultPath,
        renameEntry,
        updateLinksAfterRename,
        bookmarks,
        templates,
        isScanned
    )

    init {
        launchGuarded(::showUnexpectedError) {
            try {
                val preferences = treePreferencesStore.read(vaultPath)
                updateTree { it.copy(preferences = preferences) }
                arePreferencesRestored = true
                launchGuarded(::showUnexpectedError) { savePreferences() }
                loadDailyNotes()
                templates.loadSettings()
                bookmarks.load()
                observe()
            } finally {
                isScanned.value = true
            }
        }
    }

    // Beside the tree, which never waits for it: where days are named, their language takes listing the vault and the
    // names of every calendar.
    private fun loadDailyNotes() {
        launchGuarded(::showUnexpectedError) {
            dailyNotes.loadSettings()
            dailyNotes.update()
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
                val asked = state.value.pendingDelete

                // Asked no more before the trash ends, so a second Enter does not trash the entry again.
                reduce { it.copy(pendingDelete = emptyList(), marked = emptySet()) }
                delete(asked)
            }

            is VaultTreeIntent.OnDelete -> {
                delete(listOf(intent.path))
            }

            is VaultTreeIntent.OnEntryRenamed -> {
                renaming.moved(intent.from, intent.to)
            }

            is VaultTreeIntent.OnMovedByChat -> {
                renaming.followed(intent.from, intent.to)
            }

            is VaultTreeIntent.OnTrashedByChat -> {
                templates.forget(intent.path)
                updateTree { reduceGone(it, intent.path) }
            }

            is VaultTreeIntent.OnFlushRequest -> {
                // Side by side: a settings disk that is slow, or fails, never takes the time of the links.
                val saving = launchGuarded(::showUnexpectedError) { writePreferences() }

                launchGuarded(::showUnexpectedError) {
                    renaming.awaitLinks()
                    saving.join()
                }.invokeOnCompletion { intent.done.complete(Unit) }
            }

            is VaultTreeIntent.OnDeleteRequest -> {
                reduce { state ->
                    val path = intent.path ?: state.selectedPath
                    state.copy(pendingDelete = path?.let(state::actedOn).orEmpty())
                }
            }

            VaultTreeIntent.OnErrorDismiss -> {
                reduce { it.copy(actionError = null, hasUnexpectedError = false) }
            }

            VaultTreeIntent.OnExpandSelected -> {
                updateTree(::reduceExpandSelected)
            }

            VaultTreeIntent.OnExpandAll -> {
                updateTree { state -> state.withPreferences { it.copy(state.tree.folders) } }
            }

            VaultTreeIntent.OnCollapseAll -> {
                updateTree { state -> state.withPreferences { it.copy(emptySet()) } }
            }

            is VaultTreeIntent.OnFollowLink -> {
                follow(intent)
            }

            is VaultTreeIntent.OnNewFolderClick -> {
                create(true, {}) { createFolder(vaultPath, targetFolder(state.value), intent.baseName) }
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
                create(false, {}) { newNotes.duplicateNote(vaultPath, intent.path, intent.suffix) }
            }

            is VaultTreeIntent.OnNewNoteClick -> {
                create(false, { open(it) }) {
                    newNotes.createNote(vaultPath, targetFolder(state.value), intent.baseName)
                }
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

            is VaultTreeIntent.OnRename -> {
                renaming.rename(intent.path, intent.name)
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
                updateTree { state ->
                    state.withPreferences { it.copy(isSidebarCollapsed = !it.isSidebarCollapsed) }
                }
            }

            VaultTreeIntent.OnSidebarShow -> {
                updateTree(::withSidebarShown)
            }

            is VaultTreeIntent.OnSortChange -> {
                updateTree { state -> state.withPreferences { it.copy(sort = intent.sort) } }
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
        updateTree { withSidebarShown(reduceReveal(it, path)) }
    }

    private fun create(
        isFolder: Boolean,
        onCreated: (RelativePath) -> Unit,
        make: suspend () -> Outcome<RelativePath, NotesError>
    ) {
        launchGuarded(::showUnexpectedError) {
            val outcome = make()
            val named = state.value.renaming
            updateTree { reduceCreated(it, outcome, isFolder) }
            renaming.left(named)
            outcome.valueOrNull()?.let(onCreated)
        }
    }

    // Each entry goes to the trash in turn; one refused stops there, saying why.
    private fun delete(paths: List<RelativePath>) {
        launchGuarded(::showUnexpectedError) {
            for (path in paths) {
                val outcome = trash.moveToTrash(vaultPath, path)
                updateTree { reduceDeleted(it, path, outcome) }
                if (outcome !is Outcome.Success) break
                templates.forget(path)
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
                    noteTextCache.keepOnly(vaultPath, outcome.value.notes.keys)

                    updateTree {
                        reduceTreeLoaded(
                            it,
                            renaming.withPending(outcome.value)
                        )
                    }

                    if (!outcome.value.isFromCache) isScanned.value = true
                }
            }
        }
    }

    /**
     * Selects the note or file a clicked link leads to; a created note joins the tree at once, before the watcher sees it.
     */
    private fun follow(intent: VaultTreeIntent.OnFollowLink) {
        launchGuarded(::showUnexpectedError) {
            val tree = state.value.tree

            val outcome = followLink(
                vaultPath,
                tree.notes.keys,
                tree.attachments.keys,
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
        updateTree { state ->
            state.withPreferences { it.copy(sidebarWidthDp = TreePreferences.clampSidebarWidth(widthDp)) }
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

    /** Saves the preferences as they change after the restored ones. */
    private suspend fun savePreferences() {
        state.map { it.preferences }.distinctUntilChanged().drop(1).collect {
            launchGuarded(::showUnexpectedError) { writePreferences() }.join()
        }
    }

    /** One write at a time, each of the latest preferences; none before the stored ones are back, or it loses them. */
    private suspend fun writePreferences() = savingPreferences.withLock {
        if (arePreferencesRestored) treePreferencesStore.write(vaultPath, state.value.preferences)
    }

    /** Applies [transform], and flattens the rows again if their tree, open folders or sort changed. */
    private fun updateTree(transform: (VaultTreeState) -> VaultTreeState) {
        reduce { current ->
            val next = transform(current)

            // A change of selection, rename or dialog leaves the rows as they are: flattening walks the whole vault.
            val isLayoutSame =
                next.tree === current.tree &&
                    next.preferences.expandedFolders == current.preferences.expandedFolders &&
                    next.preferences.sort == current.preferences.sort

            if (isLayoutSame) {
                next
            } else {
                next.copy(
                    rows = flattenTree(
                        next.tree,
                        next.preferences.expandedFolders,
                        next.preferences.sort
                    )
                )
            }
        }

        dailyNotes.update()
    }

    override fun onCleared() {
        noteTextCache.close(vaultPath)
        super.onCleared()
    }

    companion object {
        private const val NOTES_IN = " notes in "
        private const val TREE_LOADED_MESSAGE = "Vault tree loaded: "
        private const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the vault tree"
    }
}
