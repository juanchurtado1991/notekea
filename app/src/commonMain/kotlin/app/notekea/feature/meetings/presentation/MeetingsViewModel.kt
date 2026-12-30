package app.notekea.feature.meetings.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.LocalCalendar
import app.notekea.core.common.time.LocalMoment
import app.notekea.core.ui.mvi.BaseViewModel
import app.notekea.feature.meetings.domain.EndedRecording
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingRecorder
import app.notekea.feature.meetings.domain.MeetingStore
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.feature.meetings.domain.MeetingWriter
import app.notekea.feature.meetings.domain.SpeechModelInstaller
import app.notekea.feature.meetings.domain.WritingStep
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

class MeetingsViewModel(
    vaultPath: String,
    private val recorder: MeetingRecorder,
    private val writer: MeetingWriter,
    private val store: MeetingStore,
    private val modelInstaller: SpeechModelInstaller,
    private val localCalendar: LocalCalendar,
    private val wordsOf: suspend (LocalMoment) -> MeetingWords = ::meetingWordsOf
) : BaseViewModel<MeetingsState, MeetingsIntent, MeetingsEffect>(MeetingsState(vaultPath)) {
    init {
        launchLogged(UNEXPECTED_ERROR) { refresh() }
        launchLogged(UNEXPECTED_ERROR) { recorder.session.collect { session -> reduce { it.copy(session = session) } } }
        launchLogged(UNEXPECTED_ERROR) { recorder.ended.collect { ended(it) } }
        launchLogged(UNEXPECTED_ERROR) { followWriting() }
        launchLogged(UNEXPECTED_ERROR) { modelInstaller.state.collect { model -> reduce { it.copy(model = model) } } }
        launchLogged(UNEXPECTED_ERROR) { followModel() }
    }

    override fun handleIntent(intent: MeetingsIntent) {
        when (intent) {
            is MeetingsIntent.OnNotesChange -> {
                notesChanged(intent.notes)
            }

            is MeetingsIntent.OnVoiceToggle -> {
                toggle(intent.voice)
            }

            MeetingsIntent.OnRecord -> {
                reduce { it.copy(error = null) }
                recorder.start(state.value.vaultPath, state.value.voices)
            }

            MeetingsIntent.OnStop -> {
                recorder.stop()
            }

            is MeetingsIntent.OnWrite -> {
                write(listOf(intent.id))
            }

            is MeetingsIntent.OnWritingCancel -> {
                writer.cancel(intent.id)
            }

            is MeetingsIntent.OnNoteOpen -> {
                emit(MeetingsEffect.OpenNote(intent.note))
            }

            is MeetingsIntent.OnRenamed -> {
                launchLogged(UNEXPECTED_ERROR) { follow(intent.from, intent.to) }
            }

            is MeetingsIntent.OnDeleteAsk -> {
                reduce { it.copy(asked = intent.question) }
            }

            MeetingsIntent.OnDeleteConfirm -> {
                delete()
            }

            MeetingsIntent.OnDeleteDismiss -> {
                reduce { it.copy(asked = null) }
            }

            MeetingsIntent.OnErrorDismiss -> {
                reduce { it.copy(error = null) }
            }

            MeetingsIntent.OnModelInstall -> {
                modelInstaller.start()
            }

            MeetingsIntent.OnModelPause -> {
                modelInstaller.pause()
            }

            MeetingsIntent.OnModelCancel -> {
                modelInstaller.cancel()
            }
        }
    }

    /** Once the vault lists a note just written, the vault says whether it is still there. */
    private fun notesChanged(notes: Set<RelativePath>) {
        reduce { it.copy(notes = notes) }
        val listed = writer.steps.value
            .filterValues { it is WritingStep.Done && it.note in notes }
            .keys
        if (listed.isEmpty()) return

        listed.forEach(writer::cancel)
        launchLogged(UNEXPECTED_ERROR) { refresh() }
    }

    /** There is always one left: with none there is nothing to record. */
    private fun toggle(voice: MeetingVoice) = reduce {
        val voices = if (voice in it.voices) it.voices - voice else it.voices + voice
        if (voices.isEmpty()) it else it.copy(voices = voices)
    }

    private suspend fun ended(recording: EndedRecording) {
        reduce { it.copy(error = recording.error) }
        refresh()
        recording.meeting?.let { write(listOf(it.id)) }
    }

    private suspend fun refresh() {
        val rows = store.all().map { MeetingRow(it, localCalendar.momentOf(it.startedAt)) }
        reduce { it.copy(rows = rows) }
    }

    private suspend fun followWriting(): Nothing = writer.steps.collect { steps ->
        val isNewlyWritten = steps.any { (id, step) -> step is WritingStep.Done && state.value.steps[id] != step }
        if (isNewlyWritten) refresh()
        reduce { it.copy(steps = steps) }
    }

    /** What waited for the model is written once it is here. */
    private suspend fun followModel() = modelInstaller.state
        .map { it.isInstalled == true }
        .distinctUntilChanged()
        .filter { it }
        .collect {
            write(
                writer.steps.value
                    .filterValues { it == WritingStep.Failed(MeetingError.NoModel) }
                    .keys
            )
        }

    private fun write(ids: Collection<String>) {
        launchLogged(UNEXPECTED_ERROR) {
            store.all().filter { it.id in ids }.forEach {
                writer.write(it, wordsOf(localCalendar.momentOf(it.startedAt)))
            }
        }
    }

    private suspend fun follow(from: RelativePath, to: RelativePath) {
        store.all().filter { it.vaultPath == state.value.vaultPath }.forEach { saveMoved(it, from, to) }
        refresh()
    }

    private suspend fun saveMoved(meeting: Meeting, from: RelativePath, to: RelativePath) {
        val note = meeting.note ?: return
        if (note.isWithin(from)) store.saveNote(meeting.id, note.rebased(from, to))
    }

    private fun delete() {
        val asked = state.value.asked ?: return
        reduce { it.copy(asked = null) }

        when (asked) {
            MeetingsQuestion.DeleteModel -> {
                modelInstaller.delete()
            }

            is MeetingsQuestion.DeleteMeeting -> {
                launchLogged(UNEXPECTED_ERROR) {
                    writer.cancel(asked.id)
                    val error = store.delete(asked.id).errorOrNull()
                    reduce { it.copy(error = error) }
                    refresh()
                }
            }
        }
    }

    private companion object {
        const val UNEXPECTED_ERROR = "Unexpected meetings failure"
    }
}
