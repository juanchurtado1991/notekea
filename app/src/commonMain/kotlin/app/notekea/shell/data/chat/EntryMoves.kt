package app.notekea.shell.data.chat

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.NoteScanner
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.core.notes.domain.files.VaultListing
import app.notekea.core.notes.domain.links.LinkUpdateResult
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.feature.chat.domain.actions.ActionProblem
import app.notekea.feature.chat.domain.actions.ActionStep
import app.notekea.feature.chat.domain.actions.entries
import app.notekea.feature.chat.domain.actions.renamed
import app.notekea.feature.tree.domain.files.MoveEntryUseCase
import app.notekea.feature.tree.domain.files.Trash

internal class EntryMoves(
    private val noteFileOperations: NoteFileOperations,
    private val noteScanner: NoteScanner,
    private val renameEntry: RenameEntryUseCase,
    private val updateLinksAfterRename: UpdateLinksAfterRenameUseCase,
    private val moveEntry: MoveEntryUseCase,
    private val trash: Trash,
    private val reporter: ChatChangeReporter
) {
    suspend fun rename(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val from = step.renamed ?: return Outcome.Success(Unit)

        val before = when (val listing = noteScanner.scan(vaultPath)) {
            is Outcome.Success -> listing.value
            is Outcome.Failure -> return Outcome.Failure(renameProblemOf(from, listing.error))
        }

        val renamed = when (val result = renameEntry(vaultPath, from, step.title.orEmpty())) {
            is Outcome.Success -> result.value
            is Outcome.Failure -> return Outcome.Failure(renameProblemOf(from, result.error))
        }

        followed(vaultPath, before, from, renamed, journal)
        return Outcome.Success(Unit)
    }

    suspend fun move(
        vaultPath: String,
        step: ActionStep,
        writer: NoteWriter
    ): Outcome<Unit, ActionProblem> {
        val folder = step.target ?: return Outcome.Success(Unit)
        val journal = writer.journal

        // A folder ".." would take the note out of the vault; createFolder refuses it.
        val made = if (folder.isRoot) null else writer.createFolder(folder)
        if (made is Outcome.Failure) return made

        step.entries.forEach { from ->
            val moved = moved(
                vaultPath,
                from,
                folder,
                journal
            )

            if (moved is Outcome.Failure) return moved
        }

        return Outcome.Success(Unit)
    }

    private suspend fun moved(
        vaultPath: String,
        from: RelativePath,
        folder: RelativePath,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        // Moved without knowing the vault's notes, every link to it would break unseen.
        val before = listingOf(vaultPath) ?: return Outcome.Failure(ActionProblem.VaultUnread)

        val to = when (val moved = moveEntry(vaultPath, from, folder)) {
            is Outcome.Success -> moved.value
            is Outcome.Failure -> return Outcome.Failure(problemOf(moved.error, from, folder))
        }

        followed(vaultPath, before, from, to, journal)
        return Outcome.Success(Unit)
    }

    // Kept before the links are updated, so a break there is taken back with the move.
    private suspend fun followed(
        vaultPath: String,
        before: VaultListing,
        from: RelativePath,
        to: RelativePath,
        journal: ActionJournal
    ) {
        if (to == from) return
        journal.recordMove(from, to)
        journal.undoable(to.bare()) { path -> movedBack(path, to, from) }
        val links = updateLinks(vaultPath, before, from, to)
        reporter.moved(vaultPath, from, to, links)
    }

    private fun problemOf(
        error: NotesError,
        from: RelativePath,
        folder: RelativePath
    ): ActionProblem = when (error) {
        is NotesError.NameTaken -> ActionProblem.Exists(folder.child(from.name))
        NotesError.InvalidName -> ActionProblem.UnknownFolder(folder.value)
        is NotesError.OperationFailed, is NotesError.PermissionDenied -> ActionProblem.NotWritten(from.bare())
        else -> ActionProblem.UnknownNote(from.value)
    }

    private fun renameProblemOf(from: RelativePath, error: NotesError): ActionProblem = when (error) {
        is NotesError.NameTaken -> ActionProblem.Exists(from.folder.child(error.name))
        is NotesError.OperationFailed, is NotesError.PermissionDenied -> ActionProblem.NotWritten(from.bare())
        else -> ActionProblem.UnknownNote(from.value)
    }

    private suspend fun movedBack(vaultPath: String, from: RelativePath, to: RelativePath): Boolean {
        val before = listingOf(vaultPath) ?: return false
        val moved = noteFileOperations.move(vaultPath, from, to)
        if (moved is Outcome.Failure) return false
        val links = updateLinks(vaultPath, before, from, to)
        reporter.moved(vaultPath, from, to, links)
        return true
    }

    // Trashing cannot be undone, so every entry is checked before anything goes to the trash.
    suspend fun trashed(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val paths = step.entries

        val missing = paths.firstOrNull { path ->
            !noteFileOperations.exists(vaultPath, path)
        }

        val unknown = missing?.let { ActionProblem.UnknownNote(it.value) }
        if (unknown != null) return Outcome.Failure(unknown)

        paths.forEach { path ->
            val moved = trash.moveToTrash(vaultPath, path)
            val refused = ActionProblem.NotTrashed(path.value)
            if (moved is Outcome.Failure) return Outcome.Failure(refused)
            journal.trashed += path
            reporter.trashed(vaultPath, path)
        }

        return Outcome.Success(Unit)
    }

    private suspend fun updateLinks(
        vaultPath: String,
        before: VaultListing,
        from: RelativePath,
        to: RelativePath
    ): LinkUpdateResult? = updateLinksAfterRename(
        vaultPath,
        before.files.mapTo(HashSet()) { it.path },
        before.attachments.mapTo(HashSet()) { it.path },
        from,
        to
    )

    private suspend fun listingOf(vaultPath: String): VaultListing? = noteScanner.scan(vaultPath).valueOrNull()
}
