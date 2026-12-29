package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.createMissingFolders
import app.notekea.editor.domain.CarriedEdit
import app.notekea.editor.domain.ObserveNoteOnDiskUseCase
import app.notekea.editor.presentation.model.EditorConflict
import app.notekea.editor.presentation.model.SaveStatus
import kotlinx.coroutines.Job

/**
 * The open note's file, watched: the editor's own saves are recognized; an outside change reloads a note with nothing
 * unsaved, otherwise asks; a deleted file offers Restore ([onDeleted] stops a pending autosave); a move in Notekea is
 * followed. A file that cannot be read is a failed save, not a deletion.
 */
internal class EditorDisk(
    private val host: EditorHost,
    private val vaultPath: String,
    private val noteContentStore: NoteContentStore,
    private val noteFileOperations: NoteFileOperations,
    private val observeNoteOnDisk: ObserveNoteOnDiskUseCase,
    private val saving: EditorSaving,
    private val hasPendingProperties: () -> Boolean,
    private val onDeleted: () -> Unit
) {
    private var watchJob: Job? = null

    /** The note at [path] as its file holds it now, split into the untouched header and the edited body. */
    suspend fun read(path: RelativePath): Outcome<NoteDocument, NotesError> = noteContentStore
        .readText(vaultPath = vaultPath, path = path)
        .map { NoteDocument.fromText(it) }

    fun watch(path: RelativePath) {
        watchJob?.cancel()

        watchJob = host.launch {
            observeNoteOnDisk(vaultPath = vaultPath, path = path).collect {
                saving.alone { onTouched() }
            }
        }
    }

    fun stop() {
        watchJob?.cancel()
    }

    /** Follows the open note when it was at [from], or in that folder, now [to]. */
    fun followMove(from: RelativePath, to: RelativePath) {
        val open = host.state.value.notePath ?: return
        if (open.isWithin(from)) moveTo(open.rebased(from, to))
    }

    /** Follows the note to [path]; one taken for deleted at its old path has its edits saved after all. */
    fun moveTo(path: RelativePath) {
        host.reduce { it.copy(path, isDeleted = false) }
        watch(path)
        saving.onBehind()
    }

    /** Overwrites the outside change: the file's current text is what the save expects to replace. */
    suspend fun keepMine() {
        val path = host.state.value.notePath ?: return
        val document = saving.opened ?: return

        val current = read(path)

        if (isUnreadable(current)) return
        val expected = current.valueOrNull()?.toText()

        host.reduce { it.copy(conflict = null) }

        saving.write(
            path,
            document.copy(
                body = host.buffer.text.toString()
            ),
            expected
        )
    }

    suspend fun loadTheirs() {
        val path = host.state.value.notePath ?: return

        val outcome = read(path)

        if (isUnreadable(outcome)) return

        when (outcome) {
            is Outcome.Failure -> {
                host.reduce { it.copy(conflict = null, isDeleted = true) }
            }

            is Outcome.Success -> {
                saving.show(outcome.value, false)

                host.reduce {
                    it.copy(conflict = null, saveStatus = SaveStatus.NONE, saveError = null)
                }
            }
        }
    }

    /**
     * Notekea itself rewrote the open note at [path]: the editor takes the new text, or keeps its edits on top of it,
     * so the next save is no conflict.
     */
    suspend fun followRewrite(path: RelativePath) {
        if (host.state.value.notePath != path) return

        val document = read(path).valueOrNull() ?: return
        val fileText = document.toText()

        val isOtherConflict = host.state.value.conflict
            .let { it != null && it.fileText != fileText }
        // An outside change is still waiting for an answer: taking the rewrite would drop it unseen, and the
        // next save would undo both, so the question stays.
        if (isOtherConflict) return

        // The question is about a draft kept over an older text: the editor holds this file already.
        val isDraftAsked = host.state.value.hasConflict && fileText == saving.onDisk
        if (isDraftAsked) return

        val isTaken = carry(document)
        host.reduce { it.copy(conflict = if (isTaken) null else EditorConflict(fileText), isDeleted = false) }
        saving.onBehind()
    }

    /**
     * Takes [document], the file now, under the unsaved work, which is redone on it: everything that changed since the
     * editor last saw the file, an outside change it had not noticed too. False, nothing taken, when both changed the
     * same part: the person's text is never dropped and the change never silently undone.
     */
    private fun carry(document: NoteDocument): Boolean {
        val base = saving.opened ?: return false
        val isHeaderInBoth = hasPendingProperties() && document.header != base.header
        if (isHeaderInBoth) return false

        if (!saving.hasEdits()) {
            saving.show(document, false)
            return true
        }

        val edit = CarriedEdit.of(
            base.body,
            document.body,
            host.buffer.text.toString()
        ) ?: return false

        saving.carry(document, edit)
        return true
    }

    /**
     * Brings back a file that is gone, with its folders if they are gone too; one that came back meanwhile is replaced
     * only if it holds what was last seen.
     */
    suspend fun restore() {
        val path = host.state.value.notePath ?: return
        val document = saving.opened ?: return

        val current = read(path)

        if (isUnreadable(current)) return
        val isBack = current is Outcome.Success

        if (isBack) {
            host.reduce { it.copy(isDeleted = false) }
        } else {
            val refused = createMissingFolders(noteFileOperations, vaultPath, path.folder)
            if (refused != null) return host.reduce { it.copy(saveError = refused.error) }
        }

        saving.write(
            path,
            document.copy(
                body = host.buffer.text.toString()
            ),
            if (isBack) saving.onDisk else null
        )

        // The watch knows the file as gone: gone again before its next look, it would tell nothing.
        watch(path)
    }

    /** Whether [outcome] failed with the file still there, shown as a failed save. */
    private fun isUnreadable(outcome: Outcome<NoteDocument, NotesError>): Boolean {
        val error = outcome.errorOrNull()
        if (error == null || error is NotesError.EntryMissing) return false
        host.reduce { it.copy(saveError = error) }
        return true
    }

    /**
     * The file changed or is gone. It is read here, alone with the saves, so one that holds the last save is the
     * editor's own and is ignored; anything else reloads or asks.
     */
    suspend fun onTouched() {
        val path = host.state.value.notePath ?: return
        val current = read(path)
        if (isUnreadable(current)) return
        val document = current.valueOrNull()

        if (document == null) {
            onDeleted()
            host.reduce { it.copy(isDeleted = true) }
            return
        }

        val state = host.state.value
        val text = document.toText()

        if (text == saving.onDisk) {
            // Gone and back as it was: only what was typed meanwhile is left to save.
            if (state.isDeleted) {
                host.reduce { it.copy(isDeleted = false) }
                saving.onBehind()
            }

            return
        }

        // YAML typed in the properties' source and not written yet is unsaved work too: reloading under it would let
        // its write replace the outside change to the frontmatter unasked.
        val hasUnsavedWork =
            saving.hasEdits() || hasPendingProperties() || state.hasConflict

        if (hasUnsavedWork) {
            val firstSeen = state.conflict?.fileText ?: text
            host.reduce { it.copy(conflict = EditorConflict(firstSeen), isDeleted = false) }
        } else {
            saving.show(document, false)
            host.reduce { it.copy(isDeleted = false, saveError = null) }
        }
    }
}
