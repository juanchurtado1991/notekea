package app.notekea.feature.meetings.domain

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.feature.meetings.data.OkioMeetingStore
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class HearAgainUseCaseTest {
    private val waits = mutableListOf<Boolean>()

    @Test
    fun `what is loud among turns with words is not heard again`() = runTest {
        val reader = FakeSpeechReader(emptyList())
        assertEquals(Outcome.Success(turns("One", "Two", "Three")), heard(reader, "One", "Two", "Three"))
        assertEquals(emptyList(), reader.sounds)
    }

    @Test
    fun `whoever hardly spoke is heard again, however loud`() = runTest {
        val expected = turns("", "Yes.", "", "").toMutableList().apply { this[3] = this[3].copy(isDoubtful = true) }
        val reader = FakeSpeechReader(listOf("yes", "nothing alike", "Yes!"))

        assertEquals(Outcome.Success(expected), heard(reader, "", "Yes.", "", "Hmm"))
        assertEquals(3, reader.sounds.size)
    }

    @Test
    fun `a turn with no other to compare it with is heard again`() = runTest {
        val expected = listOf(turns("").single().copy(isDoubtful = true))
        assertEquals(Outcome.Success(expected), heard(FakeSpeechReader(listOf("")), "Hmm"))
    }

    @Test
    fun `a wait ends when the model reads again`() = runTest {
        heard(FakeSpeechReader(listOf("Yes", "Yes"), waitsAt = 1), "Yes")
        assertEquals(listOf(false, false, true, false), waits)
    }

    @Test
    fun `a model that fails is told`() = runTest {
        val reader = FakeSpeechReader(emptyList(), MeetingError.ModelFailed)
        assertEquals(Outcome.Failure(MeetingError.ModelFailed), heard(reader, "Yes"))
    }

    /** Turns of one second, all as loud, with a second of quiet after each. */
    private suspend fun TestScope.heard(
        reader: SpeechReader,
        vararg texts: String
    ): Outcome<List<TurnWords>, MeetingError> {
        val dispatchers = FakeAppDispatchers(StandardTestDispatcher(testScheduler))
        val store = OkioMeetingStore(FakeFileSystem(), "/recordings".toPath(), dispatchers)
        val meeting = (store.create("/vault", Instant.fromEpochMilliseconds(0)) as Outcome.Success).value
        store.append(meeting.id, MeetingVoice.YOU, ByteArray(2 * texts.size * SoundFrames.BYTES_PER_SECOND))

        val track = FloatArray(2 * texts.size * SECOND) { if (it / SECOND % 2 == 0) 1_000f else 1f }
        var progress = WritingProgress(mapOf(MeetingVoice.YOU to track))

        return HearAgainUseCase(store, reader)(meeting.id, track, turns(*texts)) { next ->
            progress = next(progress)
            waits += progress.step.isPaused
        }
    }

    private fun turns(vararg texts: String) = texts.mapIndexed { index, text ->
        val start = 2 * index * SECOND
        TurnWords(SpeechTurn(MeetingVoice.YOU, start until start + SECOND), text)
    }

    private companion object {
        const val SECOND = SoundFrames.FRAMES_PER_SECOND
    }
}
