package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.ExperimentalFoundationApi
import app.notekea.core.domain.Outcome
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.editor.domain.SaveNoteUseCase
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.SaveStatus
import app.notekea.editor.presentation.noteinfo.EditorNoteInfo
import app.notekea.editor.presentation.properties.PropertyEditing
import co.touchlab.kermit.Logger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The open note as it is on disk, and the one way to write it: [opened] is the note as last read or written (its header
 * kept apart), [onDisk] what its file holds, so a save never replaces an outside change; saves, loads and answers to a
 * conflict run one at a time ([runSave]). [onBehind] asks for another save when a write ends behind the text.
 */
internal class EditorSaving(
    private val host: EditorHost,
    private val vaultPath: String,
    private val saveNote: SaveNoteUseCase,
    private val noteInfo: EditorNoteInfo,
    private val dates: EditorDates,
    private val onBehind: () -> Unit
) {
    var opened: NoteDocument? = null
        private set

    var onDisk: String? = null
        private set

    private val frontmatterReader = FrontmatterReader()
    private val lock = Mutex()
    private val logger = Logger.withTag(tag = LOG_TAG)

    /** Runs [action] alone: saves, loads and answers to a conflict never interleave. */
    fun runSave(action: suspend () -> Unit) = host.launch {
        lock.withLock { action() }
    }

    /** Runs [action] alone from a coroutine already started (an autosave, a change on disk). */
    suspend fun alone(action: suspend () -> Unit) = lock.withLock { action() }

    /** Whether the text holds edits the file does not. */
    fun hasEdits(): Boolean = host.buffer.text.toString() != opened?.body

    /**
     * Writes [document] to [path] unless the file no longer holds [expectedOnDisk], by default what it held when last
     * read or written; null writes whatever it holds.
     */
    suspend fun write(
        path: RelativePath,
        document: NoteDocument,
        expectedOnDisk: String? = onDisk
    ) {
        when (val outcome = saveNote(vaultPath, path, document, expectedOnDisk)) {
            is Outcome.Success -> onWritten(document = document, written = outcome.value)
            is Outcome.Failure -> reduceFailure(error = outcome.error)
        }
    }

    /**
     * Takes the file as [written] from [document]: it is split again, as the next read would split it, so frontmatter
     * typed at the top of the body, or a `---` typed in the properties' source, moves between header and body once.
     */
    private fun onWritten(document: NoteDocument, written: String) {
        val isCurrent = host.buffer.text.toString() == document.body

        val reread = NoteDocument.fromText(text = written)
        val isSplitMoved = reread.body != document.body
        // Text typed during the write is kept on the split it was typed against, so the next save does not write
        // the moved lines twice; that save is current and splits the file again.
        val saved = if (isSplitMoved && !isCurrent) document else reread
        // Note info counts the properties' tags: a save that changed them counts again; the text's own
        // changes are counted as they are typed.
        val isHeaderChanged = opened?.header != saved.header

        opened = saved
        onDisk = written

        if (isSplitMoved && isCurrent) {
            replaceBuffer(body = reread.body, isNewNote = false)
        }

        host.reduce {
            describeFile(state = it, document = saved).copy(
                info = it.info.copy(modifiedAt = dates.now()),
                saveStatus = if (isCurrent) SaveStatus.SAVED else SaveStatus.UNSAVED,
                saveError = null,
                hasConflict = false,
                isDeleted = false
            )
        }

        // A deck tagged or untagged in the properties shows its cards as cards, or as text, at once.
        if (isHeaderChanged) {
            val body = host.buffer.text.toString()
            noteInfo.updateStats(body = body)
            noteInfo.updateOutline(body = body)
        }

        // Text that changed during the write is saved again: an edit undone back to the text from before the write
        // sends no change that differs from it, so nothing else would schedule that save.
        if (!isCurrent) onBehind()
    }

    /** Takes [document] as what the file holds now, the text in the editor staying as it is. */
    fun rebase(document: NoteDocument) {
        opened = document
        onDisk = document.toText()
        host.reduce { describeFile(state = it, document = document) }
    }

    /** Shows [document] as the saved state of the note; a new note starts at the top with a fresh undo history. */
    fun show(document: NoteDocument, isNewNote: Boolean) {
        rebase(document = document)
        noteInfo.readTimes()
        replaceBuffer(body = document.body, isNewNote = isNewNote)
    }

    /** Forgets the open note's file before another opens. */
    fun forget() {
        opened = null
        onDisk = null
    }

    // Clearing the undo history is still experimental; without it, Undo would bring back the previous note's text.
    @OptIn(ExperimentalFoundationApi::class)
    fun replaceBuffer(body: String, isNewNote: Boolean) {
        val buffer = host.buffer

        val cursor = buffer.selection.start.coerceAtMost(maximumValue = body.length)

        buffer.edit {
            replace(start = 0, end = length, text = body)

            if (isNewNote) {
                placeCursorBeforeCharAt(
                    index = 0
                )
            } else {
                placeCursorBeforeCharAt(index = cursor)
            }
        }

        if (isNewNote) buffer.undoState.clearHistory()
    }

    /** What [state] says about the file of [document]: its properties, where its text starts, today. */
    private fun describeFile(state: EditorState, document: NoteDocument): EditorState = state.copy(
        properties = frontmatterReader.read(header = document.header),
        propertiesSource = PropertyEditing.sourceOf(header = document.header),
        bodyStartLine = document.header.count { it == NEW_LINE_CHAR },
        today = dates.today()
    )

    private fun reduceFailure(error: NotesError) {
        logger.w {
            SAVE_FAILED_MESSAGE + error::class.simpleName
        }

        host.reduce {
            when (error) {
                is NotesError.ChangedOnDisk -> it.copy(hasConflict = true)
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
