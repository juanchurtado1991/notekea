package app.notekea.shell.presentation.workspace

import androidx.compose.ui.unit.IntSize
import app.notekea.core.notes.domain.AttachmentKind
import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.sidepanel.SidePanelPreferences
import app.notekea.core.presentation.BaseViewModel
import app.notekea.shell.domain.Workspace
import co.touchlab.kermit.Severity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The tabs and panes of the vault at [vaultPath], saved on every change and restored when the vault opens again. */
class WorkspaceViewModel(
    private val vaultPath: String,
    private val tools: WorkspaceTools
) : BaseViewModel<WorkspaceState, WorkspaceIntent, WorkspaceEffect>(
        WorkspaceState()
    ) {
    private val pictures = VaultPictures(
        vaultPath,
        tools.attachmentStore,
        tools.dispatchers
    )

    // One save at a time, each writing the latest state, so a slow save never lands after a newer one.
    private val savingPanel = Mutex()
    private val savingTabs = Mutex()

    // The tabs of the last run, until the vault's files are known ([treeLoaded]).
    private var saved: Workspace? = null
    private var treeLoaded = false

    // The cards in view and the size each is drawn at.
    private val coverSizes = mutableMapOf<RelativePath, IntSize>()

    private val previews = ShownFiles(::sourceOf, ::readPreview)
    private val covers = ShownFiles(::sourceOf, ::readCover)

    private val panelRestored = CompletableDeferred<Unit>()

    init {
        // Restored or not, the panel is no longer waited for: a read that failed would leave every later toggle,
        // resize and mode waiting for good.
        launchGuarded(::showUnexpectedError) {
            try {
                // As wide as it may be: a width stored by an older version can be out of bounds.
                val panel = tools.editorPreferencesStore.sidePanel().let {
                    it.copy(SidePanelPreferences.clampWidth(it.widthDp))
                }

                reduce { it.copy(sidePanel = panel) }
            } finally {
                panelRestored.complete(Unit)
            }
        }

        launchGuarded(::showUnexpectedError) {
            // The tabs and panes the vault was left with, or a single empty pane the first time.
            saved = tools.workspaceStore.read(vaultPath) ?: Workspace.EMPTY
            restoreIfReady()
        }
    }

    override fun handleIntent(intent: WorkspaceIntent) {
        when (intent) {
            is WorkspaceIntent.OnTreeChange -> {
                changeTree(intent)
            }

            is WorkspaceIntent.OnOpen -> {
                change { it.open(intent.path, intent.inBackground) }
            }

            is WorkspaceIntent.OnTabSelect -> {
                change { it.select(intent.pane, intent.tab) }
            }

            is WorkspaceIntent.OnTabClose -> {
                change { it.close(intent.pane, intent.tab) }
            }

            is WorkspaceIntent.OnCloseOthers -> {
                change { it.closeOthers(intent.pane, intent.tab) }
            }

            WorkspaceIntent.OnCloseActive -> {
                change {
                    it.close(
                        it.activePane,
                        it.panes[it.activePane].active
                    )
                }
            }

            is WorkspaceIntent.OnCycle -> {
                change { it.cycle(intent.step) }
            }

            is WorkspaceIntent.OnJump -> {
                change { it.jump(intent.number) }
            }

            WorkspaceIntent.OnSplitRight -> {
                change { it.splitRight() }
            }

            is WorkspaceIntent.OnOpenBeside -> {
                change { it.openBeside(intent.path) }
            }

            is WorkspaceIntent.OnCompare -> {
                change { it.compare(intent.path, intent.other) }
            }

            is WorkspaceIntent.OnTabMove -> {
                change {
                    it.move(intent.path, intent.toPane, intent.toIndex)
                }
            }

            is WorkspaceIntent.OnPaneFocus -> {
                change { it.focus(intent.pane) }
            }

            is WorkspaceIntent.OnRenamed -> {
                change { it.renamed(intent.from, intent.to) }
            }

            is WorkspaceIntent.OnDeleted -> {
                change { it.without(intent.path) }
            }

            is WorkspaceIntent.OnCardShown -> {
                coverSizes[intent.path] = intent.size
                readPictures()
            }

            is WorkspaceIntent.OnCardHidden -> {
                coverSizes -= intent.path
                readPictures()
            }

            is WorkspaceIntent.OnFlushRequest -> {
                launchGuarded(::showUnexpectedError) {
                    panelRestored.await()
                    savingPanel.withLock { }
                    savingTabs.withLock { }
                }.invokeOnCompletion { intent.done.complete(Unit) }
            }

            is WorkspaceIntent.SidePanel -> {
                onSidePanelIntent(intent)
            }
        }
    }

    private fun onSidePanelIntent(intent: WorkspaceIntent.SidePanel) {
        when (intent) {
            WorkspaceIntent.OnSidePanelToggle -> {
                updateSidePanel { it.copy(isVisible = !it.isVisible) }
            }

            is WorkspaceIntent.OnSidePanelResize -> {
                updateSidePanel { it.copy(SidePanelPreferences.clampWidth(intent.widthDp)) }
            }

            // The outline is at the note's edge: the panel stays as it is.
            WorkspaceIntent.OnOutlineFocusRequest -> {
                emit(WorkspaceEffect.FocusOutline)
            }

            WorkspaceIntent.OnChatFocusRequest -> {
                if (!state.value.sidePanel.isVisible) updateSidePanel { it.copy(isVisible = true) }
                emit(WorkspaceEffect.FocusChat)
            }
        }
    }

    /** Applies [transform] to the tabs, saves them once they are restored, and reads the files they now show. */
    private fun change(transform: (Workspace) -> Workspace) {
        val before = state.value.workspace
        reduce { it.copy(transform(it.workspace)) }
        val hasNewTabs = state.value.workspace != before && state.value.isRestored
        if (hasNewTabs) saveTabs()
        readPictures()
    }

    private fun changeTree(intent: WorkspaceIntent.OnTreeChange) {
        reduce { it.copy(tree = intent.tree) }

        // The tree remembered from the last run can still list files deleted while Notekea was closed (1.11-10), so
        // the tabs come back against the scanned one.
        val isScanned = intent.isLoaded && !intent.tree.isFromCache

        if (isScanned) {
            treeLoaded = true
            restoreIfReady()
        }

        readPictures()
    }

    /** Once the vault's files are known, the last run's tabs come back, those of files that are gone closed. */
    private fun restoreIfReady() {
        val workspace = saved ?: return
        val current = state.value
        if (current.isRestored || !treeLoaded) return
        saved = null

        val existing = current.tree.notes.keys + current.tree.attachments.keys + current.tree.folders

        val opened = current.workspace.panes.flatMap { it.tabs }

        val restored = opened
            .fold(workspace.keepingOnly(existing)) { tabs, path ->
                tabs.open(path)
            }

        reduce { it.copy(restored, true) }

        saveTabs()
        readPictures()
    }

    private fun saveTabs() {
        launchGuarded(::showUnexpectedError) {
            savingTabs.withLock {
                tools.workspaceStore.write(vaultPath, state.value.workspace)
            }
        }
    }

    /** The pictures on screen, the panes' files and the cards in view, read when they need it; the others let go. */
    private fun readPictures() {
        val current = state.value

        val shown = current.workspace.panes
            .mapNotNull { it.activePath }
            .filter { it in current.tree.attachments && isPicture(it) }
            .toSet()

        previews.show(shown)
        covers.show(coverSizes.keys)

        reduce {
            it.copy(
                previews = it.previews.filterKeys { path -> path in shown },
                covers = it.covers.filterKeys { path -> path in coverSizes }
            )
        }
    }

    private fun readPreview(path: RelativePath): Job = launchGuarded(::showUnexpectedError) {
        val file = state.value.tree.attachments[path] ?: return@launchGuarded
        val preview = pictures.preview(file)
        reduce { it.copy(previews = it.previews + (path to preview)) }
    }

    private fun readCover(path: RelativePath): Job = launchLogged(COVER_ERROR_MESSAGE, Severity.Warn) {
        val picture = if (path.isMarkdown) {
            tools.getNoteCover(
                vaultPath,
                path,
                state.value.tree.attachments.keys
            )
        } else {
            path.takeIf(::isPicture)
        }

        val image = picture?.let { pictures.cover(it, coverSizes.getValue(path)) }
        reduce { it.copy(covers = it.covers + (path to image)) }
    }

    private fun isPicture(path: RelativePath): Boolean = AttachmentKind.of(path.name) == AttachmentKind.IMAGE

    private fun sourceOf(path: RelativePath): NoteFile? = state.value.tree.let {
        it.notes[path]?.file ?: it.attachments[path]
    }

    // At once when the stored panel is back; a change made before waits for it, or it would save the defaults
    // over what was stored and then be undone by the restore.
    private fun updateSidePanel(change: (SidePanelPreferences) -> SidePanelPreferences) {
        val isRestored = panelRestored.isCompleted
        if (isRestored) reduce { it.copy(sidePanel = change(it.sidePanel)) }

        launchGuarded(::showUnexpectedError) {
            panelRestored.await()
            if (!isRestored) reduce { it.copy(sidePanel = change(it.sidePanel)) }
            savingPanel.withLock { tools.editorPreferencesStore.setSidePanel(state.value.sidePanel) }
        }
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }
        emit(WorkspaceEffect.UnexpectedError)
    }

    private companion object {
        const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the editor's tabs"
        const val COVER_ERROR_MESSAGE = "A card's picture could not be read"
    }
}
