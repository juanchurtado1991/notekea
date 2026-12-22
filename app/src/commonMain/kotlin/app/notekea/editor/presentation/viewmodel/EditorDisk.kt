package app.notekea.editor.presentation.viewmodel

import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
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

    fun moveTo(path: RelativePath) {
        if (host.state.value.notePath == null) return
        host.reduce { it.copy(path, isDeleted = false) }
        watch(path)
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
     * Notekea itself rewrote the open note at [path] from [original] (null when unknown): the editor takes the new
     * text, or keeps its edits on top of it, so the next save is no conflict.
     */
    suspend fun followRewrite(path: RelativePath, original: String? = null) {
        if (host.state.value.notePath != path) return

        val document = read(path).valueOrNull() ?: return

        val isOtherConflict = host.state.value.conflict
            .let { it != null && it.fileText != document.toText() }
        // An outside change is still waiting for an answer: taking the rewrite would drop it unseen, and the
        // next save would undo both, so the question stays.
        if (isOtherConflict) return

        // The edits were made on the text the rewrite started from, so the rewrite can be made on them too.
        val base = original?.takeIf {
            saving.hasEdits() && it == saving.onDisk
        }

        when {
            base != null -> {
                val isCarried = carryRewrite(base, document)
                if (!isCarried) return
            }

            saving.hasEdits() -> {
                saving.rebase(document)
            }

            else -> {
                saving.show(document, false)
            }
        }

        host.reduce { it.copy(conflict = null) }
    }

    /**
     * Applies the rewrite from [original] to [document] to the unsaved text too, or asks when the person edited the
     * same part: their text is never dropped and the rewrite never silently undone.
     */
    private fun carryRewrite(original: String, document: NoteDocument): Boolean {
        val edit = CarriedEdit.of(
            NoteDocument.fromText(original).body,
            document.body,
            host.buffer.text.toString()
        )

        if (edit == null) {
            host.reduce { it.copy(conflict = EditorConflict(document.toText()), isDeleted = false) }
            return false
        }

        saving.rebase(document)

        host.buffer.edit { replace(edit.start, edit.end, edit.replacement) }

        return true
    }

    /**
     * Brings back a file that is gone; one that came back meanwhile is replaced only if it holds what was last seen.
     */
    suspend fun restore() {
        val path = host.state.value.notePath ?: return
        val document = saving.opened ?: return

        val current = read(path)

        if (isUnreadable(current)) return
        val isBack = current is Outcome.Success

        if (isBack) {
            host.reduce { it.copy(isDeleted = false) }
        }

        saving.write(
            path,
            document.copy(
                body = host.buffer.text.toString()
            ),
            if (isBack) saving.onDisk else null
        )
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
    private suspend fun onTouched() {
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
        val isLastSave = text == saving.onDisk && !state.isDeleted
        if (isLastSave) return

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
