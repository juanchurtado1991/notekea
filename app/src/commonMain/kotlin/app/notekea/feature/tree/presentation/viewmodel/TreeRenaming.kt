package app.notekea.feature.tree.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.files.VaultTree
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.presentation.model.RenameDraft
import app.notekea.feature.tree.presentation.model.VaultTreeEffect
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

    private var confirming: RelativePath? = null

    fun start(path: RelativePath?) {
        val target = path ?: host.state.value.selectedPath ?: return
        val named = host.state.value.renaming
        host.updateTree { reduceRenameStart(it, target) }
        left(named)
    }

    /** The entry being left keeps its name, unless the typed one is already on its way to the disk. */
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
            it.copy(renaming = it.renaming?.copy(text = text, error = null))
        }
    }

    private val pending = mutableListOf<Pair<RelativePath, RelativePath>>()

    private class LinkUpdate(val from: RelativePath, val to: RelativePath)

    private val linkUpdates = mutableListOf<LinkUpdate>()

    /** A tree scanned just before a rename would bring the old name back until the next change. */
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

    private fun changeDraft(path: RelativePath, change: (RenameDraft) -> RenameDraft?) {
        host.reduce { state ->
            val draft = state.renaming
            if (draft?.path == path) state.copy(renaming = change(draft)) else state
        }
    }

    fun rename(path: RelativePath, name: String) {
        host.launch {
            when (val outcome = renameEntry(vaultPath, path, name)) {
                is Outcome.Failure -> host.reduce { it.copy(actionError = outcome.error) }
                is Outcome.Success -> moved(path, outcome.value)
            }
        }
    }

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

        host.updateTree { reduceReveal(it, to) }
        return true
    }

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

    fun followed(from: RelativePath, to: RelativePath) {
        shownAt(from, to)?.let { templates.fill(it) }
    }

    private fun shownAt(from: RelativePath, to: RelativePath): RelativePath? {
        val named = host.state.value.renaming
            ?.path
            ?.takeIf { it.isWithin(from) }
        host.updateTree { reduceRenamed(it, from, to) }
        templates.moved(from, to)
        renames++

        // An entry renamed back really exists again, so no tree showing it is stale.
        pending.removeAll { it.first == to }
        pending += from to to
        return named?.rebased(from, to)
    }

    suspend fun awaitLinks() = updatingLinks.withLock { }

    fun cancel() {
        val draft = host.state.value.renaming

        host.reduce { it.copy(renaming = null) }

        left(draft)
    }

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

    /** Later renames may move notes mid-pass, so the vault is gone through again, skipping notes already rewritten. */
    private suspend fun linksUpdated(update: LinkUpdate): LinkUpdateResult? {
        val settled = mutableSetOf<RelativePath>()

        while (true) {
            val seen = renames
            val later = linkUpdates.dropWhile { it !== update }.drop(1)
            val undone = (listOf(update) + later).asReversed()
            val tree = host.state.value.tree

            fun placeNow(path: RelativePath): RelativePath =
                later.fold(path) { current, rename -> current.rebased(rename.from, rename.to) }

            // Attachments too: a renamed folder of pictures takes the links into it along.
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
