package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.tree.domain.bookmarks.BookmarkStore
import app.notekea.feature.tree.domain.bookmarks.Bookmarks
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.shell.domain.ChatVaultChanges

internal class ChatChangeReporter(private val bookmarkStore: BookmarkStore, private val changes: ChatVaultChanges) {
    suspend fun moved(
        vaultPath: String,
        from: RelativePath,
        to: RelativePath,
        links: LinkUpdateResult?
    ) {
        bookmarks(vaultPath) { it.renamed(from, to) }

        changes.report(
            ChatVaultChange.Moved(
                vaultPath,
                from,
                to,
                links?.updated.orEmpty()
            )
        )
    }

    suspend fun rewritten(vaultPath: String, path: RelativePath) {
        changes.report(ChatVaultChange.Rewritten(vaultPath, path))
    }

    suspend fun trashed(vaultPath: String, path: RelativePath) {
        bookmarks(vaultPath) { it.deleted(path) }
        changes.report(ChatVaultChange.Trashed(vaultPath, path))
    }

    suspend fun bookmarked(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val marks = step.notes + listOfNotNull(step.folder)

        val before = bookmarks(vaultPath) {
            Bookmarks((it.paths + marks).distinct())
        }

        val added = marks
            .filterNot {
                it in before
            }.toSet()

        if (added.isNotEmpty()) {
            journal.undoable(marks.joinToString { it.bare() }) { path ->
                bookmarks(path) { Bookmarks(it.paths - added) }
                true
            }
        }

        return Outcome.Success(Unit)
    }

    private suspend fun bookmarks(vaultPath: String, transform: (Bookmarks) -> Bookmarks): Bookmarks {
        var before = Bookmarks()

        val after = bookmarkStore.update(vaultPath) { saved ->
            before = saved
            transform(saved)
        }

        if (after != before) {
            changes.report(ChatVaultChange.BookmarksChanged(vaultPath))
        }

        return before
    }
}
