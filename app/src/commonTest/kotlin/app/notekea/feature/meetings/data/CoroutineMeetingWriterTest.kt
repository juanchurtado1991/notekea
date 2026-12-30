package app.notekea.feature.meetings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.feature.meetings.domain.FakeSpeechReader
import app.notekea.feature.meetings.domain.HearAgainUseCase
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.feature.meetings.domain.PlanTurnsUseCase
import app.notekea.feature.meetings.domain.SoundFrames
import app.notekea.feature.meetings.domain.WriteMeetingUseCase
import app.notekea.feature.meetings.domain.WritingStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

@OptIn(ExperimentalCoroutinesApi::class)
class CoroutineMeetingWriterTest {
    private val files = FakeFileSystem()

    @Test
    fun `two meetings are written one after the other`() = runTest {
        val writer = writer()
        val (first, second) = listOf(recorded(1), recorded(2))

        writer.write(first, WORDS)
        writer.write(second, WORDS)
        advanceTimeBy(3_500.milliseconds)

        assertEquals(
            mapOf(first.id to WritingStep.Done(RelativePath("Meetings/Meeting.md")), second.id to WAITING),
            writer.steps.value
        )

        advanceUntilIdle()
        assertEquals(WritingStep.Done(RelativePath("Meetings/Meeting 1.md")), writer.steps.value[second.id])
    }

    @Test
    fun `one cancelled leaves nothing written, and can be asked for again`() = runTest {
        val writer = writer()
        val meeting = recorded(1)

        writer.write(meeting, WORDS)
        advanceTimeBy(500.milliseconds)
        writer.cancel(meeting.id)
        advanceUntilIdle()

        assertEquals(emptyMap(), writer.steps.value)
        assertNull(store().all().single().note)

        writer.write(meeting, WORDS)
        advanceUntilIdle()
        assertEquals(WritingStep.Done(RelativePath("Meetings/Meeting.md")), writer.steps.value[meeting.id])
    }

    private suspend fun TestScope.recorded(at: Long): Meeting {
        val meeting = assertNotNull(store().create("/vault", Instant.fromEpochMilliseconds(at)).valueOrNull())
        val quiet = ByteArray(SoundFrames.BYTES_PER_SECOND)
        val loud = ByteArray(SoundFrames.BYTES_PER_SECOND) { 20 }
        listOf(quiet, loud, loud, quiet).forEach { store().append(meeting.id, MeetingVoice.OTHERS, it) }
        return meeting
    }

    private fun TestScope.writer(): CoroutineMeetingWriter {
        val reader = FakeSpeechReader(List(6) { "Hello" })

        val writeMeeting = WriteMeetingUseCase(
            store(),
            PlanTurnsUseCase(),
            reader,
            HearAgainUseCase(store(), reader),
            FakeNoteFileOperations(),
            FakeNoteContentStore()
        )

        return CoroutineMeetingWriter(writeMeeting, dispatchers())
    }

    private fun TestScope.store() = OkioMeetingStore(files, "/recordings".toPath(), dispatchers())

    private fun TestScope.dispatchers() = FakeAppDispatchers(StandardTestDispatcher(testScheduler))

    private companion object {
        val WAITING = WritingStep.Writing(0, 0)
        val WORDS = MeetingWords("Meetings", "Meeting", mapOf(MeetingVoice.OTHERS to "Others"), "")
    }
}
