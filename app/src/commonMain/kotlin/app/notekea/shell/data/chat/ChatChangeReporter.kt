package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.shell.domain.ChatVaultChange
import app.notekea.shell.domain.ChatVaultChanges
import app.notekea.tree.domain.BookmarkStore
import app.notekea.tree.domain.Bookmarks

/**
 * What the chat's steps change beyond the files: the saved bookmarks follow an entry moved or trashed, as the tree's
 * own moves make them, and the window is told ([ChatVaultChanges]) so its tabs, editors and bookmarks follow too. The
 * chat wrote the bookmarks behind the tree's back, which then saved its own copy over them (code review 2026-12-11).
 */
internal class ChatChangeReporter(
    private val bookmarkStore: BookmarkStore,
    private val changes: ChatVaultChanges
) {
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
                links?.updated.orEmpty(),
                links?.originals.orEmpty()
            )
        )
    }

    suspend fun trashed(vaultPath: String, path: RelativePath) {
        bookmarks(vaultPath) { it.deleted(path) }
        changes.report(ChatVaultChange.Trashed(vaultPath, path))
    }

    /** The BOOKMARK step: the step's entries bookmarked; Undo takes back only those it added. */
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

        journal.undoSteps += { path ->
            bookmarks(path) { Bookmarks(it.paths - added) }
        }

        return Outcome.Success(Unit)
    }

    // The saved bookmarks changed as [transform] says, and the window told when they did; returns them as they were.
    private suspend fun bookmarks(
        vaultPath: String,
        transform: (Bookmarks) -> Bookmarks
    ): Bookmarks {
        val before = bookmarkStore.read(vaultPath)
        val after = transform(before)

        if (after != before) {
            bookmarkStore.write(vaultPath, after)
            changes.report(ChatVaultChange.BookmarksChanged(vaultPath))
        }

        return before
    }
}
