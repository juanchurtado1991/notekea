package app.notekea.shell.data.chat

import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NoteScanner
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.VaultListing
import app.notekea.core.notes.domain.links.UpdateLinksAfterRenameUseCase
import app.notekea.editor.domain.RenameAndUpdateLinksUseCase
import app.notekea.tree.domain.MoveEntryUseCase
import app.notekea.tree.domain.Trash

/**
 * The plan's steps that move what is in the vault: renames and moves, which update the links to what moved as the
 * tree does and are taken back by Undo, and trashing, which is not, so the runner trashes last ([TrashLast]).
 */
internal class EntryMoves(
    private val noteFileOperations: NoteFileOperations,
    private val noteScanner: NoteScanner,
    private val renameAndUpdateLinks: RenameAndUpdateLinksUseCase,
    private val updateLinksAfterRename: UpdateLinksAfterRenameUseCase,
    private val moveEntry: MoveEntryUseCase,
    private val trash: Trash
) {
    suspend fun rename(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val from = step.folder ?: step.notes.singleOrNull() ?: return Outcome.Success(value = Unit)
        val newName = step.title.orEmpty()

        // Renamed with its links as the editor's title renames ([RenameAndUpdateLinksUseCase]); its own name again
        // moves nothing, and leaves Undo nothing to move back.
        val renamed = when (
            val result = renameAndUpdateLinks(vaultPath = vaultPath, path = from, newName = newName)
        ) {
            is Outcome.Success -> result.value.path
            is Outcome.Failure -> return Outcome.Failure(ActionProblem.UnknownNote(from.value))
        }

        if (renamed == from) return Outcome.Success(value = Unit)
        journal.moved += from to renamed

        journal.undoSteps += { path -> movedBack(vaultPath = path, from = renamed, to = from) }

        return Outcome.Success(value = Unit)
    }

    suspend fun move(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val folder = step.target ?: return Outcome.Success(value = Unit)

        // "Move it to .." would take the note out of the vault.
        if (!folder.isInside) return Outcome.Failure(ActionProblem.UnknownFolder(folder.value))

        noteFileOperations.createFolder(vaultPath = vaultPath, path = folder)

        listOfNotNull(step.folder).ifEmpty { step.notes }.forEach { from ->
            val moved = moved(
                vaultPath = vaultPath,
                from = from,
                folder = folder,
                journal = journal
            )

            if (moved is Outcome.Failure) return moved
        }

        return Outcome.Success(value = Unit)
    }

    // One entry moved as the tree moves it ([MoveEntryUseCase]); a name in the way or a folder moved into itself
    // fails the plan, as the move said done and moved nothing (A11).
    private suspend fun moved(
        vaultPath: String,
        from: RelativePath,
        folder: RelativePath,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val before = listingOf(vaultPath = vaultPath)

        val to = when (val moved = moveEntry(vaultPath = vaultPath, path = from, folder = folder)) {
            is Outcome.Success -> moved.value
            is Outcome.Failure -> return Outcome.Failure(problemOf(moved.error, from, folder))
        }

        if (to == from) return Outcome.Success(value = Unit)
        updateLinks(vaultPath = vaultPath, before = before, from = from, to = to)
        journal.moved += from to to
        journal.undoSteps += { path -> movedBack(vaultPath = path, from = to, to = from) }
        return Outcome.Success(value = Unit)
    }

    private fun problemOf(
        error: NotesError,
        from: RelativePath,
        folder: RelativePath
    ): ActionProblem = when (error) {
        is NotesError.NameTaken -> ActionProblem.Exists(path = folder.child(name = from.name))
        NotesError.InvalidName -> ActionProblem.UnknownFolder(name = folder.value)
        else -> ActionProblem.UnknownNote(name = from.value)
    }

    // A move back that fails is a step of Undo not done, and counted as one.
    private suspend fun movedBack(vaultPath: String, from: RelativePath, to: RelativePath) {
        val before = listingOf(vaultPath = vaultPath)
        val moved = noteFileOperations.move(vaultPath = vaultPath, from = from, to = to)
        if (moved is Outcome.Failure) throw UndoFailed()
        updateLinks(vaultPath = vaultPath, before = before, from = from, to = to)
    }

    // A note the trash refuses fails the plan, as it was said trashed (A11). The trash cannot be taken back, so
    // every entry is checked first: one missing fails the step before anything went to the trash.
    suspend fun trashed(
        vaultPath: String,
        step: ActionStep,
        journal: ActionJournal
    ): Outcome<Unit, ActionProblem> {
        val paths = listOfNotNull(step.folder).ifEmpty { step.notes }

        val missing = paths.firstOrNull { path ->
            !noteFileOperations.exists(vaultPath = vaultPath, path = path)
        }

        val unknown = missing?.let { ActionProblem.UnknownNote(name = it.value) }
        if (unknown != null) return Outcome.Failure(error = unknown)

        paths.forEach { path ->
            val moved = trash.moveToTrash(vaultPath = vaultPath, path = path)
            val refused = ActionProblem.UnknownNote(name = path.value)
            if (moved is Outcome.Failure) return Outcome.Failure(error = refused)
            journal.trashed += path
        }

        return Outcome.Success(value = Unit)
    }

    // The vault's attachments go along with its notes, so links to pictures and files follow a move too (A5).
    private suspend fun updateLinks(
        vaultPath: String,
        before: VaultListing,
        from: RelativePath,
        to: RelativePath
    ) {
        updateLinksAfterRename(
            vaultPath = vaultPath,
            notesBefore = before.files.mapTo(destination = HashSet()) { it.path },
            attachmentsBefore = before.attachments.mapTo(destination = HashSet()) { it.path },
            from = from,
            to = to
        )
    }

    // A vault that cannot be listed updates no links, as there is nothing to read them from.
    private suspend fun listingOf(vaultPath: String): VaultListing =
        when (val listing = noteScanner.scan(vaultPath = vaultPath)) {
            is Outcome.Success -> listing.value
            is Outcome.Failure -> VaultListing(folders = emptySet(), files = emptyList())
        }
}
