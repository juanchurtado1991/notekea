package app.notekea.feature.meetings.presentation

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.FakeLocalCalendar
import app.notekea.core.ui.mvi.ViewModelTestBase
import app.notekea.feature.meetings.data.OkioMeetingStore
import app.notekea.feature.meetings.domain.EndedRecording
import app.notekea.feature.meetings.domain.FakeMeetingRecorder
import app.notekea.feature.meetings.domain.FakeMeetingWriter
import app.notekea.feature.meetings.domain.FakeSpeechModelInstaller
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.feature.meetings.domain.WritingStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

@OptIn(ExperimentalCoroutinesApi::class)
class MeetingsViewModelTest : ViewModelTestBase() {
    private val store = OkioMeetingStore(FakeFileSystem(), "/recordings".toPath(), FakeAppDispatchers(testDispatcher))
    private val recorder = FakeMeetingRecorder()
    private val writer = FakeMeetingWriter()
    private val installer = FakeSpeechModelInstaller()

    private val viewModel by lazy {
        MeetingsViewModel(
            VAULT,
            recorder,
            writer,
            store,
            installer,
            FakeLocalCalendar(),
            { MeetingWords("Meetings", it.date.iso, emptyMap(), "") }
        )
    }

    @Test
    fun `records the chosen voices, and one is always chosen`() = runViewModelTest({ viewModel }) {
        viewModel.onIntent(MeetingsIntent.OnVoiceToggle(MeetingVoice.YOU))
        viewModel.onIntent(MeetingsIntent.OnVoiceToggle(MeetingVoice.OTHERS))
        viewModel.onIntent(MeetingsIntent.OnRecord)
        advanceUntilIdle()

        assertEquals(listOf(VAULT to setOf(MeetingVoice.OTHERS)), recorder.started)
    }

    @Test
    fun `a recording that ends is listed and written`() = runViewModelTest({ viewModel }) {
        viewModel.onIntent(MeetingsIntent.OnNotesChange(emptySet()))
        advanceUntilIdle()

        recorder.endings.send(EndedRecording(meeting()))
        advanceUntilIdle()

        assertEquals(listOf("0" to "1970-01-01"), writer.asked)
        assertEquals(
            listOf("0"),
            viewModel.state.value.rows
                .map { it.meeting.id }
        )
    }

    @Test
    fun `what waited for the model is written once it is here`() = runViewModelTest({ viewModel }) {
        meeting(0)
        meeting(1)
        writer.steps.value = mapOf(
            "0" to WritingStep.Failed(MeetingError.NoModel),
            "1" to WritingStep.Failed(MeetingError.NoSpeech)
        )

        viewModel.onIntent(MeetingsIntent.OnModelInstall)
        advanceUntilIdle()

        assertEquals(listOf("0"), writer.asked.map { it.first })
    }

    @Test
    fun `a note is offered while the vault has it, wherever it is moved`() = runViewModelTest({ viewModel }) {
        val meeting = meeting()
        viewModel.onIntent(MeetingsIntent.OnNotesChange(emptySet()))
        advanceUntilIdle()

        store.saveNote(meeting.id, NOTE)
        writer.steps.value = mapOf(meeting.id to WritingStep.Done(NOTE))
        advanceUntilIdle()
        assertEquals(NOTE, noteShown())

        viewModel.onIntent(MeetingsIntent.OnNotesChange(setOf(NOTE)))
        advanceUntilIdle()
        assertEquals(NOTE, noteShown())

        val moved = RelativePath("Work/Meeting.md")
        viewModel.onIntent(MeetingsIntent.OnRenamed(RelativePath("Meetings"), RelativePath("Work")))
        viewModel.onIntent(MeetingsIntent.OnNotesChange(setOf(moved)))
        advanceUntilIdle()
        assertEquals(moved, noteShown())

        viewModel.onIntent(MeetingsIntent.OnNoteOpen(moved))
        assertEquals(MeetingsEffect.OpenNote(moved), viewModel.effects.first())

        viewModel.onIntent(MeetingsIntent.OnNotesChange(emptySet()))
        advanceUntilIdle()
        assertNull(noteShown())
    }

    @Test
    fun `a note listed as soon as it is written is offered too`() = runViewModelTest({ viewModel }) {
        val meeting = meeting()
        viewModel.onIntent(MeetingsIntent.OnErrorDismiss)
        advanceUntilIdle()

        store.saveNote(meeting.id, NOTE)
        writer.steps.value = mapOf(meeting.id to WritingStep.Done(NOTE))
        viewModel.onIntent(MeetingsIntent.OnNotesChange(setOf(NOTE)))
        advanceUntilIdle()

        assertEquals(NOTE, noteShown())
    }

    @Test
    fun `the sound is deleted only after asking`() = runViewModelTest({ viewModel }) {
        val asked = MeetingsIntent.OnDeleteAsk(MeetingsQuestion.DeleteMeeting(meeting().id))

        viewModel.onIntent(asked)
        viewModel.onIntent(MeetingsIntent.OnDeleteDismiss)
        viewModel.onIntent(MeetingsIntent.OnDeleteConfirm)
        advanceUntilIdle()
        assertEquals(1, store.all().size)

        viewModel.onIntent(asked)
        viewModel.onIntent(MeetingsIntent.OnDeleteConfirm)
        advanceUntilIdle()
        assertEquals(listOf(emptyList<Any>(), emptyList()), listOf(store.all(), viewModel.state.value.rows))
    }

    private fun noteShown(): RelativePath? = viewModel.state.value.let { it.noteOf(it.rows.single().meeting) }

    private suspend fun meeting(at: Long = 0): Meeting =
        assertNotNull(store.create(VAULT, Instant.fromEpochMilliseconds(at)).valueOrNull())

    private companion object {
        const val VAULT = "/vaults/Work"
        val NOTE = RelativePath("Meetings/Meeting.md")
    }
}
