package app.notekea.editor.presentation.viewmodel

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import app.notekea.core.domain.Outcome
import app.notekea.core.notes.domain.KeepUnsavedTextUseCase
import app.notekea.core.notes.domain.NoteContentStore
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteFileOperations
import app.notekea.core.notes.domain.NotesError
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase
import app.notekea.core.notes.domain.templates.FillTemplateUseCase
import app.notekea.core.presentation.BaseViewModel
import app.notekea.core.presentation.ViewModelHost
import app.notekea.editor.domain.HandCards
import app.notekea.editor.domain.ObserveNoteOnDiskUseCase
import app.notekea.editor.domain.SaveNoteUseCase
import app.notekea.editor.domain.UnsavedDraftStore
import app.notekea.editor.presentation.attachments.AttachmentTools
import app.notekea.editor.presentation.find.EditorFind
import app.notekea.editor.presentation.find.FindState
import app.notekea.editor.presentation.model.EditorEffect
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.EditorVaultEffect
import app.notekea.editor.presentation.model.PickerPurpose
import app.notekea.editor.presentation.model.PropertyIntent
import app.notekea.editor.presentation.model.SaveStatus
import app.notekea.editor.presentation.noteinfo.EditorNoteInfo
import app.notekea.editor.presentation.noteinfo.NoteInfoTools
import app.notekea.editor.presentation.properties.EditorProperties
import app.notekea.editor.presentation.properties.PropertyTools
import app.notekea.editor.presentation.reading.ReadLink
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlin.time.Duration.Companion.seconds

/**
 * The note editor. The text field edits [buffer] directly; an edit saves [AUTOSAVE_DELAY] after the last keystroke, or
 * first when another note opens or the window closes.
 */
class EditorViewModel(
    private val vaultPath: String,
    noteContentStore: NoteContentStore,
    noteFileOperations: NoteFileOperations,
    saveNote: SaveNoteUseCase,
    observeNoteOnDisk: ObserveNoteOnDiskUseCase,
    renameEntry: RenameEntryUseCase,
    attachmentTools: AttachmentTools,
    fillTemplate: FillTemplateUseCase,
    propertyTools: PropertyTools,
    noteInfoTools: NoteInfoTools,
    keepUnsavedText: KeepUnsavedTextUseCase,
    draftStore: UnsavedDraftStore,
    handCards: HandCards
) : BaseViewModel<EditorState, EditorIntent, EditorEffect>(EditorState()) {
    val buffer = TextFieldState()

    private val vaultEffectChannel = Channel<EditorVaultEffect>(Channel.BUFFERED)

    /** What happened to the note's file, for the window: it is told even with no note in the editor's pane. */
    val vaultEffects: Flow<EditorVaultEffect> = vaultEffectChannel.receiveAsFlow()

    private val host = object :
        EditorHost,
        ViewModelHost<EditorState, EditorEffect> by hostOf(::showUnexpectedError) {
        override val buffer: TextFieldState get() = this@EditorViewModel.buffer

        override fun emitToVault(effect: EditorVaultEffect) {
            vaultEffectChannel.trySend(effect)
        }
    }
    private val find = EditorFind(host)
    private val textEdits = EditorTextEdits(host)
    private val dates = EditorDates(propertyTools.localCalendar, propertyTools.clock)
    private val noteInfo = EditorNoteInfo(host, vaultPath, noteInfoTools, dates)
    private val videos: EditorVideos = EditorVideos(host, attachmentTools, textEdits) {
        readings.readAgain()
    }
    private val files: EditorFiles = EditorFiles(host, vaultPath, attachmentTools, textEdits, videos, ::dismissPicker)
    private val readings: EditorReadings = EditorReadings(
        host,
        noteInfo,
        files
    )
    private val saving = EditorSaving(
        host,
        vaultPath,
        saveNote,
        noteInfo,
        dates,
        ::saveAgainSoon,
        ::keepDraftWhileRefused
    )
    private val unsaved = EditorUnsaved(
        host,
        vaultPath,
        keepUnsavedText,
        draftStore
    )
    private val properties = EditorProperties(host, saving, dates, propertyTools.preferences)
    private val disk = EditorDisk(
        host,
        vaultPath,
        noteContentStore,
        noteFileOperations,
        observeNoteOnDisk,
        saving,
        properties::hasPending
    ) { autosaveJob?.cancel() }
    private val renaming = EditorRenaming(host, vaultPath, renameEntry, disk, unsaved, ::saveNow)
    private val templates = EditorTemplates(host, vaultPath, fillTemplate, saving, properties, textEdits)
    private val focus = EditorFocus(host, textEdits)
    private val pieces = EditorPieces(host, textEdits, videos)
    private val cards = EditorCards(host, textEdits, handCards)

    private var autosaveJob: Job? = null

    init {
        launchGuarded(::showUnexpectedError) { properties.watchPreferences() }
        launchGuarded(::showUnexpectedError) { readings.readOnPause() }

        launchGuarded(::showUnexpectedError) {
            snapshotFlow { buffer.text.toString() }
                .collect { onBufferChanged(it) }
        }
    }

    override fun handleIntent(intent: EditorIntent) {
        when (intent) {
            is EditorIntent.Edit -> onEditIntent(intent)
            is EditorIntent.Card -> cards.on(intent)
            is EditorIntent.Piece -> pieces.on(intent)
            is EditorIntent.Find -> onFindIntent(intent)
            is EditorIntent.Note -> onNoteIntent(intent)
            is EditorIntent.Navigation -> onNavigationIntent(intent)
            is EditorIntent.Attachment -> files.onIntent(intent)
            is EditorIntent.ChartPicking -> files.onChart(intent)
            is PropertyIntent -> properties.onIntent(intent)
        }
    }

    private fun onEditIntent(intent: EditorIntent.Edit) {
        when (intent) {
            is EditorIntent.OnTaskToggle -> {
                textEdits.toggleTask(intent.stateIndex)
            }

            EditorIntent.OnTaskToggleShortcut -> {
                textEdits.toggleTaskAtCursor()
            }

            is EditorIntent.OnFormat -> {
                textEdits.format(intent.action)
            }

            is EditorIntent.OnNotePicked -> {
                pieces.takeNote(intent.link)
            }

            EditorIntent.OnPickerDismissed -> {
                dismissPicker()
            }

            is EditorIntent.OnListKey -> {
                textEdits.editList(intent.edit)
            }

            is EditorIntent.OnTableEdit -> {
                textEdits.editTable(intent.action)
            }

            EditorIntent.OnNoteLinkRequest -> {
                textEdits.requestPicker(
                    EditorEffect.RequestNoteLink,
                    PickerPurpose.NOTE_LINK
                )
            }

            EditorIntent.OnTagRequest -> {
                textEdits.requestPicker(
                    EditorEffect.RequestTag(textEdits.selectedForTag())
                )
            }

            EditorIntent.OnTemplateRequest -> {
                templates.request()
            }

            is EditorIntent.OnTemplateInsert -> {
                saving.runSave { templates.insert(intent.template) }
            }
        }
    }

    private fun onFindIntent(intent: EditorIntent.Find) {
        when (intent) {
            EditorIntent.OnFindClose -> {
                find.close()
            }

            EditorIntent.OnFindNext -> {
                find.moveToMatch(1)
            }

            EditorIntent.OnFindOpen -> {
                reduce {
                    it.copy(
                        isRevealing = false,
                        find = it.find ?: FindState()
                    )
                }
            }

            EditorIntent.OnFindPrevious -> {
                find.moveToMatch(-1)
            }

            is EditorIntent.OnFindQueryChange -> {
                find.search(intent.query)
            }
        }
    }

    private fun onNoteIntent(intent: EditorIntent.Note) {
        when (intent) {
            is EditorIntent.OnOpen -> {
                saving.runSave { open(intent.path) }
            }

            EditorIntent.OnRetryOpen -> {
                saving.runSave { open(state.value.notePath) }
            }

            is EditorIntent.OnFlushRequest -> {
                // A failure on the way leaves it false, and closing asks; an editor already gone has nothing to ask.
                var isKept = false

                saving
                    .runSave {
                        saveNow()
                        keepWhatWasNotSaved()
                        isKept = unsaved.isAllKept()
                    }.invokeOnCompletion { gone -> intent.done.complete(isKept || gone != null) }
            }

            is EditorIntent.OnHandOver -> {
                saving.runSave { saveNow() }.invokeOnCompletion { intent.done.complete(Unit) }
            }

            EditorIntent.OnFocusLost, EditorIntent.OnSaveShortcut -> {
                saving.runSave { saveNow() }
            }

            EditorIntent.OnKeepMine -> {
                saving.runSave {
                    disk.keepMine().also { properties.writePending() }
                }
            }

            EditorIntent.OnLoadTheirs -> {
                saving.runSave {
                    disk.loadTheirs()
                    if (!state.value.isSaveBlocked) properties.cancelPending()
                }
            }

            EditorIntent.OnRestore -> {
                saving.runSave {
                    disk.restore().also { properties.writePending() }
                }
            }

            EditorIntent.OnCloseDeleted -> {
                saving.runSave { closeDeleted() }
            }

            is EditorIntent.OnNoteMoved -> {
                // After a save to the old path still running, whose failure would mark the note deleted at its new
                // one and block every later save.
                saving.runSave {
                    unsaved.follow(intent.from, intent.to)
                    disk.followMove(intent.from, intent.to)
                }
            }

            is EditorIntent.OnNoteRewritten -> {
                saving.runSave { disk.followRewrite(intent.path) }
            }

            is EditorIntent.OnTitleCommit -> {
                saving.runSave { renaming.rename(intent) }
            }

            EditorIntent.OnTitleErrorDismiss -> {
                reduce { it.copy(titleError = null) }
            }

            EditorIntent.OnSourceModeToggle -> {
                reduce { it.copy(isSourceMode = !it.isSourceMode) }
            }
        }
    }

    private fun onNavigationIntent(intent: EditorIntent.Navigation) {
        when (intent) {
            is EditorIntent.OnLinkClick -> {
                openLink(intent.link, intent.inBackground)
            }

            is EditorIntent.OnTagClick -> {
                emit(EditorEffect.SearchTag(intent.tag))
            }

            is EditorIntent.OnFocusRequest -> {
                focus.request(intent.path)
            }

            EditorIntent.OnBookmarkToggle -> {
                state.value.notePath?.let { emit(EditorEffect.ToggleBookmark(it)) }
            }

            EditorIntent.OnFolderReveal -> {
                revealFolder()
            }

            is EditorIntent.OnHeadingClick -> {
                focus.revealHeading(intent.index)
            }

            is EditorIntent.OnRevealRequest -> {
                focus.reveal(
                    intent.path,
                    intent.range,
                    intent.isShownOnly
                )
            }

            is EditorIntent.OnDayStep -> {
                emit(EditorEffect.DayStep(intent.step))
            }
        }
    }

    /**
     * A picker closed with nothing chosen: the piece dialog it came from reopens, or the text gets the keyboard and its
     * earlier selection.
     */
    private fun dismissPicker() {
        if (pieces.resumeDialog()) return
        textEdits.releasePickerSelection(true)
        focus.request(null)
    }

    /** Asks the panes around the editor to open the note a link leads to. */
    private fun openLink(link: ReadLink.Note, inBackground: Boolean) {
        val source = state.value.notePath ?: return

        emit(
            EditorEffect.OpenLink(
                source,
                link.target,
                link.kind,
                inBackground
            )
        )
    }

    /** Shows the note's folder in the tree. */
    private fun revealFolder() {
        val folder = state.value.notePath
            ?.parent
            ?.takeUnless { it.isRoot } ?: return
        emit(EditorEffect.RevealFolder(folder))
    }

    private fun onBufferChanged(body: String) {
        textEdits.follow(body)

        state.value.find?.let {
            find.updateMatches(it.query, body, true)
        }

        val document = saving.opened ?: return
        autosaveJob?.cancel()

        reduce {
            when {
                body != document.body -> it.copy(saveStatus = SaveStatus.UNSAVED)
                it.saveStatus == SaveStatus.UNSAVED -> it.copy(saveStatus = SaveStatus.NONE)
                else -> it
            }
        }

        // Back to the saved text too: the draft kept of what was typed goes then.
        scheduleAutosave()
    }

    /** A write ended behind the text: it is saved after the usual wait, unless a save is waiting already. */
    private fun saveAgainSoon() {
        val isWaiting = autosaveJob?.isActive == true
        if (!isWaiting) scheduleAutosave()
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()

        autosaveJob = launchGuarded(::showUnexpectedError) {
            delay(AUTOSAVE_DELAY)
            // From here the save runs to its end: a keystroke during the write schedules the next autosave instead of
            // cancelling this one, which would stop it at the disk with nothing written.
            autosaveJob = null
            saving.alone { saveNow() }
        }
    }

    private suspend fun open(path: RelativePath?) {
        // The note held from before may be another by now: deleted, and a new one made with its name.
        val isHeld = path == state.value.notePath && state.value.loadError == null
        if (isHeld) return disk.onTouched()

        files.forgetFiles()
        saveNow()
        keepWhatWasNotSaved()
        properties.cancelPending()
        disk.stop()
        saving.forget()
        focus.leave(path)

        // Settings → Properties are the app's, not the note's: they stay when another note opens.
        reduce {
            EditorState(
                path,
                path != null,
                propertyPreferences = it.propertyPreferences,
                visit = it.visit + 1
            )
        }

        // A note that fails to open must not keep the text of the note before it.
        saving.replaceBuffer("", true)

        if (path == null) return

        when (val outcome = disk.read(path)) {
            is Outcome.Failure -> {
                reduce { it.copy(isLoading = false, loadError = outcome.error) }
            }

            is Outcome.Success -> {
                saving.show(outcome.value, true)

                focus.arrive(path)

                reduce { it.copy(isLoading = false) }

                unsaved.draftOf(path, saving.onDisk)?.let {
                    val draft = NoteDocument.fromText(it)
                    saving.replaceBuffer(draft.body, false)
                    properties.restoreSource(path, draft.header)
                }

                focus.onShown(path)
                disk.watch(path)
            }
        }
    }

    /** Saves the edits, unless there is nothing new or a question must be answered first. */
    private suspend fun saveNow() {
        properties.writePending()
        val path = state.value.notePath ?: return
        val document = saving.opened ?: return
        val body = buffer.text.toString()
        val isNothingToSave = body == document.body || state.value.isSaveBlocked
        if (isNothingToSave) return

        saving.write(
            path,
            document.copy(body = body)
        )
    }

    /** After [saveNow], keeps whatever the file still does not hold, never dropping it. */
    private suspend fun keepWhatWasNotSaved() {
        val path = state.value.notePath ?: return
        val document = saving.opened ?: return
        if (isSaved(document)) return unsaved.forget()

        unsaved.keep(
            path,
            unsavedDocument(document),
            saving.onDisk
        )
    }

    private fun unsavedDocument(document: NoteDocument): NoteDocument = document.copy(
        properties.headerWithPending(document),
        buffer.text.toString()
    )

    /**
     * What the file refuses is on the disk as a draft at the pace of an autosave, in case the app never gets to leave
     * the note. One left behind once its note is saved would come back over newer text after a crash.
     */
    private suspend fun keepDraftWhileRefused() {
        val path = state.value.notePath ?: return
        val document = saving.opened ?: return
        val isRefused = state.value.isSaveBlocked || state.value.saveError != null

        when {
            isSaved(document) -> unsaved.forget()
            isRefused -> unsaved.keepAsDraft(path, unsavedDocument(document), saving.onDisk)
        }
    }

    private fun isSaved(document: NoteDocument): Boolean =
        !saving.hasEdits() && properties.headerWithPending(document) == document.header

    private suspend fun closeDeleted() {
        open(null)
        emit(EditorEffect.Closed)
    }

    private fun showUnexpectedError(throwable: Throwable) {
        logger.e(throwable) { UNEXPECTED_ERROR_MESSAGE }

        val error = NotesError.OperationFailed(
            state.value.notePath
                ?.value
                .orEmpty()
        )

        reduce {
            if (it.isLoading) {
                it.copy(isLoading = false, loadError = error)
            } else {
                it.copy(saveError = error)
            }
        }
    }

    companion object {
        val AUTOSAVE_DELAY = 1.seconds
        private const val UNEXPECTED_ERROR_MESSAGE = "Unexpected error in the note editor"
    }
}
