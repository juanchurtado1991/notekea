package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.presentation.model.VaultTreeEffect
import app.notekea.tree.presentation.model.VaultTreeIntent
import app.notekea.tree.presentation.model.VaultTreeState
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Renaming in the sidebar: the name typed in place, confirmed once even when Enter and the field losing focus both
 * confirm it. After a rename the notes that link to the entry are updated in the background, one rename's links at a
 * time, the bookmarks follow it, and a note made from a template is filled once named.
 */
internal class TreeRenaming(
    private val host: TreeHost,
    private val vaultPath: String,
    private val renameEntry: RenameEntryUseCase,
    private val updateLinksAfterRename: UpdateLinksAfterRenameUseCase,
    private val bookmarks: TreeBookmarks,
    private val templates: TreeTemplates
) {
    private val logger = Logger.withTag(LOG_TAG)
    private val updatingLinks = Mutex()
    private var job: Job? = null
    private var renames = 0

    fun start(path: RelativePath?) {
        val target = path ?: host.state.value.selectedPath ?: return
        host.reduce { reduceRenameStart(it, target) }
    }

    fun changeText(text: String) {
        host.reduce {
            it.copy(
                renaming = it.renaming?.copy(text = text, error = null)
            )
        }
    }

    // Renames done on disk that a tree read before them does not show yet.
    private val pending = mutableListOf<Pair<RelativePath, RelativePath>>()

    /**
     * [tree] with the renames it was read too early to show: a tree scanned a moment before a rename would put the
     * old name back until the next change. A rename is forgotten once a tree no longer holds its old name.
     */
    fun withPending(tree: VaultTree): VaultTree {
        pending.removeAll { (from, _) ->
            !tree.holds(from)
        }

        return pending.fold(tree) { current, (from, to) ->
            current.renamed(from, to)
        }
    }

    private fun VaultTree.holds(path: RelativePath): Boolean = (notes.keys + attachments.keys + folders).any {
        it == path || it.isWithin(path)
    }

    fun confirm() {
        val draft = host.state.value.renaming ?: return
        if (job?.isActive == true) return

        job = host.launch {
            val outcome = renameEntry(
                vaultPath,
                draft.path,
                draft.text
            )

            val isMoved = outcome is Outcome.Success && outcome.value != draft.path

            if (isMoved) {
                host.emit(
                    VaultTreeEffect.EntryRenamed(draft.path, outcome.value)
                )
            }

            host.updateTree {
                reduceRenameOutcome(it, draft.path, outcome)
            }

            if (isMoved) {
                renames++
                pending += draft.path to outcome.value
                bookmarks.change { it.renamed(draft.path, outcome.value) }
            }

            host.launch {
                if (isMoved) {
                    updateLinks(draft.path, outcome.value)
                }

                if (outcome is Outcome.Success) {
                    templates.apply(draft.path, outcome.value)
                }
            }
        }
    }

    /**
     * [paths] dropped on [folder], moved one after the other; one refused stops there, saying why. False, nothing
     * moved, while a rename or another move is still going.
     */
    fun moveInto(
        paths: List<RelativePath>,
        folder: RelativePath,
        moveEntry: MoveEntryUseCase
    ): Boolean {
        if (job?.isActive == true) return false

        job = host.launch {
            for (path in paths) {
                if (!moveOne(path, folder, moveEntry)) break
            }
        }

        return true
    }

    // Whether [path] went into [folder] (or was there already): moved as a rename moves it, its tabs, bookmarks and
    // the links to it following; what stops it (a name taken there) is said as the tree's error.
    private suspend fun moveOne(
        path: RelativePath,
        folder: RelativePath,
        moveEntry: MoveEntryUseCase
    ): Boolean {
        val outcome = moveEntry(vaultPath, path, folder)

        val to = when (outcome) {
            is Outcome.Failure -> {
                host.reduce { it.copy(actionError = outcome.error) }
                return false
            }

            is Outcome.Success -> {
                outcome.value
            }
        }

        if (to == path) return true

        host.emit(
            VaultTreeEffect.EntryRenamed(path, to)
        )

        host.updateTree {
            val moved = reduceRenameOutcome(it, path, outcome)

            // The folder opens, so what was dropped in it is seen there.
            moved.copy(expandedFolders = moved.expandedFolders + folder)
        }

        renames++
        pending += path to to

        bookmarks.change { it.renamed(path, to) }

        host.launch { updateLinks(path, to) }
        return true
    }

    fun cancel() {
        val draft = host.state.value.renaming

        host.reduce { it.copy(renaming = null) }

        if (draft != null) {
            host.launch { templates.apply(draft.path, draft.path) }
        }
    }

    /** The editor's title renamed a note: the tree selects it at its new path and reports the links it updated. */
    fun onRenamedElsewhere(intent: VaultTreeIntent.OnEntryRenamed) {
        host.updateTree {
            reduceRenameOutcome(
                it,
                intent.from,
                Outcome.Success(intent.to)
            )
        }

        renames++

        bookmarks.change { it.renamed(intent.from, intent.to) }

        intent.links?.let { result ->
            host.reduce { reduceLinksUpdated(it, result) }
        }
    }

    /** Rewrites the links to [from] in the notes that had them, now that it is [to]; nothing when none link to it. */
    private suspend fun updateLinks(from: RelativePath, to: RelativePath) {
        val result = updatingLinks.withLock { linksUpdated(from, to) } ?: return

        logger.i {
            LINKS_UPDATED_MESSAGE + result.updatedCount + NOTES_SKIPPED + result.skipped.size
        }

        host.emit(
            VaultTreeEffect.LinksRewritten(
                result.updated,
                result.originals
            )
        )

        host.reduce { reduceLinksUpdated(it, result) }
    }

    /** A rename meanwhile may have moved a note from under the update, so the vault is gone through again. */
    private suspend fun linksUpdated(from: RelativePath, to: RelativePath): LinkUpdateResult? {
        val updated = mutableListOf<RelativePath>()
        var skipped = emptyList<RelativePath>()

        // The text a note had before its first rewrite, the one an open editor last saw (bug hunt D2).
        val originals = mutableMapOf<RelativePath, String>()

        do {
            val seen = renames

            val tree = host.state.value.tree

            // The attachments too: a renamed folder of pictures takes the links into it along (A5).
            val pass = updateLinksAfterRename(
                vaultPath,
                before(tree.notes.keys, from, to),
                before(tree.attachments.keys, from, to),
                from,
                to
            )

            updated += pass?.updated.orEmpty()

            pass?.originals.orEmpty().forEach { (path, text) ->
                originals.getOrPut(path) { text }
            }

            skipped = pass?.skipped.orEmpty()
        } while (seen != renames)

        val result = LinkUpdateResult(updated, skipped, originals)

        return result.takeIf {
            updated.isNotEmpty() || skipped.isNotEmpty()
        }
    }

    /** [paths] as they were before `from` became [to], whether the tree shows the rename yet or not. */
    private fun before(
        paths: Set<RelativePath>,
        from: RelativePath,
        to: RelativePath
    ): Set<RelativePath> = paths.mapTo(mutableSetOf()) {
        it.rebased(to, from)
    }

    companion object {
        private const val LINKS_UPDATED_MESSAGE = "Links updated after a rename: "
        private const val LOG_TAG = "TreeRenaming"
        private const val NOTES_SKIPPED = " notes, skipped: "
    }
}
