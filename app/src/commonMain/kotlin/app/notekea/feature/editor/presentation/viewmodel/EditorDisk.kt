package app.notekea.feature.editor.presentation.viewmodel

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.files.NoteContentStore
import app.notekea.core.notes.domain.files.NoteFileOperations
import app.notekea.core.notes.domain.files.createMissingFolders
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.feature.editor.domain.editing.CarriedEdit
import app.notekea.feature.editor.domain.note.ObserveNoteOnDiskUseCase
import app.notekea.feature.editor.presentation.model.EditorConflict
import app.notekea.feature.editor.presentation.model.SaveStatus
import kotlinx.coroutines.Job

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

    fun followMove(from: RelativePath, to: RelativePath) {
        val open = host.state.value.notePath ?: return
        if (open.isWithin(from)) moveTo(open.rebased(from, to))
    }

    fun moveTo(path: RelativePath) {
        host.reduce { it.copy(path, isDeleted = false) }
        watch(path)
        saving.onBehind()
    }

    suspend fun keepMine() {
        val path = host.state.value.notePath ?: return
        val document = saving.opened ?: return

        val current = read(path)

        if (isUnreadable(current)) return
        val expected = current.valueOrNull()?.toText()

        host.reduce { it.copy(conflict = null) }

        saving.write(
            path,
            document.copy(body = host.buffer.text.toString()),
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

    suspend fun followRewrite(path: RelativePath) {
        if (host.state.value.notePath != path) return

        val document = read(path).valueOrNull() ?: return
        val fileText = document.toText()

        val isOtherConflict = host.state.value.conflict
            .let { it != null && it.fileText != fileText }
        // With an outside change unanswered, taking the rewrite would let the next save undo both, so keep asking.
        if (isOtherConflict) return

        val isDraftAsked = host.state.value.hasConflict && fileText == saving.onDisk
        if (isDraftAsked) return

        val isTaken = carry(document)
        host.reduce { it.copy(conflict = if (isTaken) null else EditorConflict(fileText), isDeleted = false) }
        saving.onBehind()
    }

    /** False, taking nothing, when file and unsaved work changed the same part. */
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
            document.copy(body = host.buffer.text.toString()),
            if (isBack) saving.onDisk else null
        )

        // The watch holds the file as gone, so restart it or a second deletion goes unnoticed.
        watch(path)
    }

    private var readError: NotesError? = null

    private fun isUnreadable(outcome: Outcome<NoteDocument, NotesError>): Boolean {
        val error = outcome.errorOrNull()
        if (error == null || error is NotesError.EntryMissing) return false
        host.reduce { it.copy(saveError = error) }
        readError = error
        return true
    }

    // Only the error a read gave: one a save gave stays until a save works.
    private fun forgetReadError() {
        host.reduce { if (it.saveError === readError) it.copy(saveError = null) else it }
        readError = null
    }

    suspend fun onTouched() {
        val path = host.state.value.notePath ?: return
        val current = read(path)
        if (isUnreadable(current)) return
        forgetReadError()
        val document = current.valueOrNull()

        if (document == null) {
            onDeleted()
            host.reduce { it.copy(isDeleted = true) }
            return
        }

        val state = host.state.value
        val text = document.toText()

        if (text == saving.onDisk) {
            // A conflict with this same text is a kept draft asking about it, not an outside change.
            val isUndoneOutside = state.conflict != null && state.conflict.fileText != text

            if (state.isDeleted || isUndoneOutside) {
                host.reduce { it.copy(conflict = it.conflict.takeUnless { isUndoneOutside }, isDeleted = false) }
                saving.onBehind()
            }

            return
        }

        // Unwritten property-source YAML is unsaved work: reloading under it would later overwrite the outside
        // frontmatter change unasked.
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
