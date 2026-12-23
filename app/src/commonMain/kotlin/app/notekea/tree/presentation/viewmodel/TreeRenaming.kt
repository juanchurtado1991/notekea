package app.notekea.tree.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.VaultTree
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.presentation.model.RenameDraft
import app.notekea.tree.presentation.model.VaultTreeEffect
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Renaming in the sidebar: the name typed in place, confirmed once even when Enter and the field losing focus both
 * confirm it. After a rename the notes that link to the entry are updated in the background, one rename's links at a
 * time and once the vault [isScanned], the bookmarks follow it, and a note made from a template is filled once named.
 */
internal class TreeRenaming(
    private val host: TreeHost,
    private val vaultPath: String,
    private val renameEntry: RenameEntryUseCase,
    private val updateLinksAfterRename: UpdateLinksAfterRenameUseCase,
    private val bookmarks: TreeBookmarks,
    private val templates: TreeTemplates,
    private val isScanned: StateFlow<Boolean>
) {
    private val logger = Logger.withTag(LOG_TAG)
    private val updatingLinks = Mutex()
    private var job: Job? = null
    private var renames = 0

    // The entry whose typed name is on its way to the disk.
    private var confirming: RelativePath? = null

    fun start(path: RelativePath?) {
        val target = path ?: host.state.value.selectedPath ?: return
        val named = host.state.value.renaming
        host.updateTree { reduceRenameStart(it, target) }
        left(named)
    }

    /**
     * [named] was being given a name when another entry's took its place: it keeps the one it has, unless the one typed
     * is on its way to the disk.
     */
    fun left(named: RenameDraft?) {
        val path = named?.path ?: return
        if (path == confirming || path == host.state.value.renaming
                ?.path
        ) {
            return
        }
        templates.fill(path)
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

    // The renames whose links are still to be updated, or being so, in the order they were made.
    private class LinkUpdate(val from: RelativePath, val to: RelativePath)

    private val linkUpdates = mutableListOf<LinkUpdate>()

    /**
     * [tree] with the renames it was read too early to show: a tree scanned a moment before a rename would put the
     * old name back until the next change. A rename is forgotten once a tree holds its new name, beside which the old
     * one is a new entry's, or no longer holds the old one.
     */
    fun withPending(tree: VaultTree): VaultTree {
        var current = tree

        pending.removeAll { (from, to) ->
            val isRead = !current.holds(from) || current.holds(to)
            if (!isRead) current = current.renamed(from, to)
            isRead
        }

        return current
    }

    private fun VaultTree.holds(path: RelativePath): Boolean = (notes.keys + attachments.keys + folders).any {
        it == path || it.isWithin(path)
    }

    fun confirm() {
        val draft = host.state.value.renaming ?: return
        if (job?.isActive == true) return

        confirming = draft.path

        job = host.launch {
            val outcome = try {
                renameEntry(vaultPath, draft.path, draft.text)
            } finally {
                confirming = null
            }

            when (outcome) {
                is Outcome.Failure -> {
                    changeDraft(draft.path) { it.copy(error = outcome.error) }
                    left(draft)
                }

                is Outcome.Success -> {
                    changeDraft(draft.path) { null }
                    val links = moved(draft.path, outcome.value)
                    templates.fill(outcome.value, links)
                }
            }
        }
    }

    // The name being typed for [path], never the one of another entry that took its place meanwhile.
    private fun changeDraft(path: RelativePath, change: (RenameDraft) -> RenameDraft?) {
        host.reduce { state ->
            val draft = state.renaming
            if (draft?.path == path) state.copy(renaming = change(draft)) else state
        }
    }

    /** Renames [path] to a [name] typed outside the sidebar (a chart's, in its tab); a refusal is the tree's error. */
    fun rename(path: RelativePath, name: String) {
        host.launch {
            when (val outcome = renameEntry(vaultPath, path, name)) {
                is Outcome.Failure -> host.reduce { it.copy(actionError = outcome.error) }
                is Outcome.Success -> moved(path, outcome.value)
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

        moved(path, to)

        // Its new place is shown, so what was dropped is seen there.
        host.updateTree { reduceReveal(it, to) }
        return true
    }

    /**
     * [from] has its new path [to] on disk, given here or by the editor's title: the tabs hear it before the tree shows
     * it, the bookmarks and the links follow.
     */
    fun moved(from: RelativePath, to: RelativePath): Job? {
        if (from == to) return null

        host.emit(VaultTreeEffect.EntryRenamed(from, to))
        val unnamed = shownAt(from, to)
        bookmarks.change { it.renamed(from, to) }
        val update = LinkUpdate(from, to)
        linkUpdates += update
        val links = host.launch { updateLinks(update) }
        unnamed?.let { templates.fill(it, links) }
        return links
    }

    /** [from] was moved to [to] with its links, its bookmarks and its tabs: only the tree is left to follow. */
    fun followed(from: RelativePath, to: RelativePath) {
        shownAt(from, to)?.let { templates.fill(it) }
    }

    // [from] shown at [to]; the new path of the entry whose name was being typed there, which it drops.
    private fun shownAt(from: RelativePath, to: RelativePath): RelativePath? {
        val named = host.state.value.renaming
            ?.path
            ?.takeIf { it.isWithin(from) }
        host.updateTree { reduceRenamed(it, from, to) }
        templates.moved(from, to)
        renames++

        // An entry named back is really there again: no tree that shows it is an old one.
        pending.removeAll { it.first == to }
        pending += from to to
        return named?.rebased(from, to)
    }

    /** Calls [then] once the links of the renames made so far are updated. */
    fun afterLinks(then: () -> Unit) {
        host.launch { updatingLinks.withLock { } }.invokeOnCompletion { then() }
    }

    fun cancel() {
        val draft = host.state.value.renaming

        host.reduce { it.copy(renaming = null) }

        left(draft)
    }

    /** Rewrites the links to [update]'s entry in the notes that had them; nothing when none link to it. */
    private suspend fun updateLinks(update: LinkUpdate) {
        val result = updatingLinks.withLock {
            // The tree remembered from the last run knows no attachments, and may miss notes.
            isScanned.first { it }

            try {
                linksUpdated(update)
            } finally {
                linkUpdates -= update
            }
        } ?: return

        logger.i {
            LINKS_UPDATED_MESSAGE + result.updatedCount + NOTES_SKIPPED + result.skipped.size
        }

        host.emit(VaultTreeEffect.NotesRewritten(result.updated))

        host.reduce { reduceLinksUpdated(it, result) }
    }

    /**
     * [update] made in the vault as it was then, whatever was renamed after it: the notes are read where they are now,
     * and the later renames update the links in their turn. A rename meanwhile may have moved a note from under it, so
     * the vault is gone through again, but for the notes already rewritten: their links lead from their new place.
     */
    private suspend fun linksUpdated(update: LinkUpdate): LinkUpdateResult? {
        // The notes rewritten, by their paths before [update]: where they are now may change between passes.
        val settled = mutableSetOf<RelativePath>()

        while (true) {
            val seen = renames
            val later = linkUpdates.dropWhile { it !== update }.drop(1)
            val undone = (listOf(update) + later).asReversed()
            val tree = host.state.value.tree

            fun placeNow(path: RelativePath): RelativePath =
                later.fold(path) { current, rename -> current.rebased(rename.from, rename.to) }

            // The attachments too: a renamed folder of pictures takes the links into it along (A5).
            val pass = updateLinksAfterRename(
                vaultPath,
                before(tree.notes.keys, undone),
                before(tree.attachments.keys, undone),
                update.from,
                update.to,
                settled,
                ::placeNow
            )

            settled += before(pass?.updated.orEmpty(), undone)
            if (seen != renames) continue

            val updated = settled.map { placeNow(it.rebased(update.from, update.to)) }
            val skipped = pass?.skipped.orEmpty()
            return LinkUpdateResult(updated, skipped).takeIf { updated.isNotEmpty() || skipped.isNotEmpty() }
        }
    }

    /** [paths] as they were before the renames [undone], the last one first, whether the tree shows them yet or not. */
    private fun before(paths: Collection<RelativePath>, undone: List<LinkUpdate>): Set<RelativePath> =
        paths.mapTo(mutableSetOf()) { path ->
            undone.fold(path) { current, rename -> current.rebased(rename.to, rename.from) }
        }

    companion object {
        private const val LINKS_UPDATED_MESSAGE = "Links updated after a rename: "
        private const val LOG_TAG = "TreeRenaming"
        private const val NOTES_SKIPPED = " notes, skipped: "
    }
}
