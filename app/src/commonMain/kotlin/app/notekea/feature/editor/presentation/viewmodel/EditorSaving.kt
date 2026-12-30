package app.notekea.feature.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import app.notekea.core.common.Outcome
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.core.notes.domain.text.TextEdit
import app.notekea.feature.editor.domain.editing.CarriedEdit
import app.notekea.feature.editor.domain.note.SaveNoteUseCase
import app.notekea.feature.editor.presentation.model.EditorConflict
import app.notekea.feature.editor.presentation.model.EditorState
import app.notekea.feature.editor.presentation.model.SaveStatus
import app.notekea.feature.editor.presentation.noteinfo.EditorNoteInfo
import app.notekea.feature.editor.presentation.properties.PropertyEditing
import co.touchlab.kermit.Logger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class EditorSaving(
    private val host: EditorHost,
    private val vaultPath: String,
    private val saveNote: SaveNoteUseCase,
    private val noteInfo: EditorNoteInfo,
    private val dates: EditorDates,
    val onBehind: () -> Unit,
    private val onSettled: suspend () -> Unit
) {
    var opened: NoteDocument? = null
        private set

    var onDisk: String? = null
        private set

    private val frontmatterReader = FrontmatterReader()
    private val lock = Mutex()
    private val logger = Logger.withTag(LOG_TAG)

    fun runSave(action: suspend () -> Unit) = host.launch {
        alone(action)
    }

    suspend fun alone(action: suspend () -> Unit) = lock.withLock {
        action()
        onSettled()
    }

    fun hasEdits(): Boolean = host.buffer.text.toString() != opened?.body

    /** Fails if the file no longer holds `expectedOnDisk`; null writes whatever it holds. */
    suspend fun write(
        path: RelativePath,
        document: NoteDocument,
        expectedOnDisk: String? = onDisk
    ) {
        when (val outcome = saveNote(vaultPath, path, document, expectedOnDisk)) {
            is Outcome.Success -> onWritten(document, outcome.value)
            is Outcome.Failure -> reduceFailure(outcome.error)
        }
    }

    private fun onWritten(document: NoteDocument, written: String) {
        val isCurrent = host.buffer.text.toString() == document.body

        // A body without line breaks keeps the file's old ones, so a Windows note does not turn to `\n`.
        val reread = NoteDocument.fromText(text = written).let {
            if (NEW_LINE_CHAR in it.body) it else it.copy(usesCrLf = document.usesCrLf)
        }

        val isSplitMoved = reread.body != document.body
        // Text typed during the write keeps its own split, so the next save does not write moved lines twice.
        val saved = if (isSplitMoved && !isCurrent) document else reread
        opened = saved
        onDisk = written

        if (isSplitMoved && isCurrent) {
            ontoFile { replaceBuffer(reread.body, false) }
        }

        host.reduce {
            describeFile(state = it, document = saved).copy(
                info = it.info.copy(modifiedAt = dates.now()),
                saveStatus = if (isCurrent) SaveStatus.SAVED else SaveStatus.UNSAVED,
                saveError = null,
                conflict = null,
                isDeleted = false
            )
        }

        // An edit undone to the pre-write text schedules no save by itself, so one is requested here.
        if (!isCurrent) onBehind()
    }

    fun carry(document: NoteDocument, edit: TextEdit) {
        val isSameText = document.body == opened?.body
        rebase(document)
        if (isSameText) return

        ontoFile {
            host.buffer.edit { replace(edit.start, edit.end, edit.replacement) }
        }
    }

    private fun rebase(document: NoteDocument) {
        opened = document
        onDisk = document.toText()
        host.reduce { describeFile(it, document) }
    }

    fun show(document: NoteDocument, isNewNote: Boolean) {
        rebase(document)
        noteInfo.readTimes()
        ontoFile { replaceBuffer(document.body, isNewNote) }
    }

    /** No undo across it: undo would bring back stale text that the next save writes with no conflict. */
    @OptIn(ExperimentalFoundationApi::class)
    private fun ontoFile(change: () -> Unit) {
        change()
        host.buffer.undoState.clearHistory()
    }

    fun forget() {
        opened = null
        onDisk = null
    }

    @OptIn(ExperimentalFoundationApi::class)
    fun replaceBuffer(body: String, isNewNote: Boolean) {
        val buffer = host.buffer

        val cursor = if (isNewNote) {
            0
        } else {
            CarriedEdit.offsetAfter(
                buffer.selection.start,
                buffer.text.toString(),
                body
            )
        }

        buffer.edit {
            replace(0, length, body)
            placeCursorBeforeCharAt(cursor)
        }

        if (isNewNote) buffer.undoState.clearHistory()
    }

    private fun describeFile(state: EditorState, document: NoteDocument): EditorState = state.copy(
        properties = frontmatterReader.read(document.header),
        propertiesSource = PropertyEditing.sourceOf(document.header),
        bodyStartLine = document.header.count { it == NEW_LINE_CHAR },
        today = dates.today()
    )

    private fun reduceFailure(error: NotesError) {
        logger.w {
            SAVE_FAILED_MESSAGE + error::class.simpleName
        }

        host.reduce {
            when (error) {
                is NotesError.ChangedOnDisk -> it.copy(conflict = EditorConflict())
                is NotesError.EntryMissing -> it.copy(isDeleted = true)
                else -> it.copy(saveError = error)
            }
        }
    }

    companion object {
        private const val LOG_TAG = "EditorSaving"
        private const val SAVE_FAILED_MESSAGE = "Note save failed: "
    }
}
