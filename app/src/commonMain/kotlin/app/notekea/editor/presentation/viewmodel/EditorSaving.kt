package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.TextEdit
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.editor.domain.CarriedEdit
import app.notekea.editor.domain.SaveNoteUseCase
import app.notekea.editor.presentation.model.EditorConflict
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.SaveStatus
import app.notekea.editor.presentation.noteinfo.EditorNoteInfo
import app.notekea.editor.presentation.properties.PropertyEditing
import co.touchlab.kermit.Logger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The open note as it is on disk, and the one way to write it: [opened] is the note as last read or written (header
 * kept apart), [onDisk] what its file holds, so a save never replaces an outside change. [onBehind] asks for another
 * save when the file may be behind the text; [onSettled] follows every save, load and answer.
 */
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

    /** Runs [action] alone: saves, loads and answers to a conflict never interleave. */
    fun runSave(action: suspend () -> Unit) = host.launch {
        alone(action)
    }

    /** Runs [action] alone from a coroutine already started. */
    suspend fun alone(action: suspend () -> Unit) = lock.withLock {
        action()
        onSettled()
    }

    fun hasEdits(): Boolean = host.buffer.text.toString() != opened?.body

    /**
     * Writes [document] to [path] unless the file no longer holds [expectedOnDisk] (default: what it held when last
     * read or written); null writes whatever it holds.
     */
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

    /**
     * Takes the file as [written] from [document], split again as the next read would, so frontmatter typed at the top
     * of the body or a `---` typed in the properties moves between header and body once.
     */
    private fun onWritten(document: NoteDocument, written: String) {
        val isCurrent = host.buffer.text.toString() == document.body

        // A body with no line break left says nothing of the file's breaks, so it keeps the ones it was written
        // with: a Windows note does not turn to `\n` on the next line typed.
        val reread = NoteDocument.fromText(text = written).let {
            if (NEW_LINE_CHAR in it.body) it else it.copy(usesCrLf = document.usesCrLf)
        }

        val isSplitMoved = reread.body != document.body
        // Text typed during the write is kept on the split it was typed against, so the next save does not write
        // the moved lines twice; that save is current and splits the file again.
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

        // Text that changed during the write is saved again: an edit undone back to the text from before the write
        // sends no change that differs from it, so nothing else would schedule that save.
        if (!isCurrent) onBehind()
    }

    /** Takes [document] as what the file holds now under the unsaved text, which [edit] redoes on it. */
    fun carry(document: NoteDocument, edit: TextEdit) {
        val isSameText = document.body == opened?.body
        rebase(document)
        if (isSameText) return

        ontoFile {
            host.buffer.edit { replace(edit.start, edit.end, edit.replacement) }
        }
    }

    // [document] as what the file holds now, leaving the editor's text as it is.
    private fun rebase(document: NoteDocument) {
        opened = document
        onDisk = document.toText()
        host.reduce { describeFile(it, document) }
    }

    /** Shows [document] as the note's saved state with a fresh undo history; a new note starts at the top. */
    fun show(document: NoteDocument, isNewNote: Boolean) {
        rebase(document)
        noteInfo.readTimes()
        ontoFile { replaceBuffer(document.body, isNewNote) }
    }

    /**
     * [change] puts the buffer onto the file's own text, with no undo across it: one would bring back the text of
     * another split or from before the file changed, and the next save would write it with no conflict.
     */
    @OptIn(ExperimentalFoundationApi::class)
    private fun ontoFile(change: () -> Unit) {
        change()
        host.buffer.undoState.clearHistory()
    }

    fun forget() {
        opened = null
        onDisk = null
    }

    // Clearing the undo history is still experimental; without it, Undo would bring back the previous note's text.
    @OptIn(ExperimentalFoundationApi::class)
    fun replaceBuffer(body: String, isNewNote: Boolean) {
        val buffer = host.buffer

        // The cursor follows the change, so text added above it does not move it into another word.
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

    /** [state] with the file facts of [document]: its properties, where its text starts, today. */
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
