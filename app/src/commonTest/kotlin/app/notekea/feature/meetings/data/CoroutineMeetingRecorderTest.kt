package app.notekea.feature.meetings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.feature.meetings.domain.EndedRecording
import app.notekea.feature.meetings.domain.FakeMeetingSound
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingStore
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.SoundFrames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

@OptIn(ExperimentalCoroutinesApi::class)
class CoroutineMeetingRecorderTest {
    private val sound = FakeMeetingSound()
    private val files = FakeFileSystem()

    @Test
    fun `what was heard is kept when the person stops`() = runTest {
        sound.pieces[MeetingVoice.OTHERS] = List(3) { 1.seconds to SECOND }
        sound.pieces[MeetingVoice.YOU] = List(3) { 1.seconds to SECOND }
        val recorder = recorder()

        recorder.start(VAULT, MeetingVoice.entries.toSet())
        advanceTimeBy(3_500.milliseconds)
        assertEquals(3.seconds, recorder.session.value?.elapsed)
        recorder.stop()

        val ended = recorder.ended.first()
        assertNull(ended.error)

        assertEquals(
            listOf(VAULT, 3.seconds, 6L * SECOND.size),
            ended.meeting?.let { listOf(it.vaultPath, it.length, it.sizeBytes) }
        )

        assertNull(recorder.session.value)
    }

    @Test
    fun `a voice that gives nothing for a while keeps its place beside the other`() = runTest {
        sound.pieces[MeetingVoice.OTHERS] = listOf(1.seconds to SECOND, 9.seconds to SECOND)
        val recorder = recorder()

        recorder.start(VAULT, setOf(MeetingVoice.OTHERS))
        advanceTimeBy(11.seconds)
        recorder.stop()

        assertEquals(
            10.seconds,
            recorder.ended
                .first()
                .meeting
                ?.length
        )
        val energies = store().energies(ID).valueOrNull()?.get(MeetingVoice.OTHERS)
        assertEquals(
            (0..3) + (36..39),
            assertNotNull(energies).withIndex().filter { it.value > 0 }.map { it.index }
        )
    }

    @Test
    fun `with no microphone the others are still recorded and it is told`() = runTest {
        sound.pieces[MeetingVoice.OTHERS] = List(2) { 1.seconds to SECOND }
        sound.problems[MeetingVoice.YOU] = MeetingError.NoDevice(MeetingVoice.YOU)
        val recorder = recorder()

        recorder.start(VAULT, MeetingVoice.entries.toSet())
        advanceTimeBy(2_500.milliseconds)

        assertEquals(
            mapOf<MeetingVoice, MeetingError>(MeetingVoice.YOU to MeetingError.NoDevice(MeetingVoice.YOU)),
            recorder.session.value?.problems
        )

        recorder.stop()
        val ended = recorder.ended.first()
        assertEquals(listOf(2.seconds, null), listOf(ended.meeting?.length, ended.error))
    }

    @Test
    fun `a microphone that comes later is recorded from then on, in its place`() = runTest {
        sound.pieces[MeetingVoice.OTHERS] = List(6) { 1.seconds to SECOND }
        sound.absences[MeetingVoice.YOU] = 2
        sound.pieces[MeetingVoice.YOU] = listOf(1.seconds to SECOND)
        val recorder = recorder()

        recorder.start(VAULT, MeetingVoice.entries.toSet())
        advanceTimeBy(5_500.milliseconds)
        assertEquals(emptyMap(), recorder.session.value?.problems)
        recorder.stop()
        recorder.ended.first()

        val energies = assertNotNull(store().energies(ID).valueOrNull()?.get(MeetingVoice.YOU))
        assertEquals((16..19).toList(), energies.withIndex().filter { it.value > 0 }.map { it.index })
    }

    @Test
    fun `while the system asks the person for permission it goes on trying, though nothing else is heard`() = runTest {
        sound.refusals[MeetingVoice.OTHERS] = 3
        sound.pieces[MeetingVoice.OTHERS] = listOf(1.seconds to SECOND)
        val recorder = recorder()

        recorder.start(VAULT, setOf(MeetingVoice.OTHERS))
        advanceTimeBy(5.seconds)
        assertEquals(
            mapOf<MeetingVoice, MeetingError>(MeetingVoice.OTHERS to MeetingError.NotOpen(MeetingVoice.OTHERS)),
            recorder.session.value?.problems
        )
        advanceTimeBy(3.seconds)
        recorder.stop()

        val ended = recorder.ended.first()
        assertEquals(listOf(7.seconds, null), listOf(ended.meeting?.length, ended.error))
    }

    @Test
    fun `with nothing to listen to it ends, says why and leaves nothing behind`() = runTest {
        MeetingVoice.entries.forEach { sound.problems[it] = MeetingError.NoDevice(it) }
        val recorder = recorder()

        recorder.start(VAULT, MeetingVoice.entries.toSet())

        assertEquals(EndedRecording(null, MeetingError.NoDevice(MeetingVoice.OTHERS)), recorder.ended.first())
        assertEquals(emptyList(), store().all())
    }

    @Test
    fun `a disk that fills ends the recording and keeps what there was`() = runTest {
        sound.pieces[MeetingVoice.OTHERS] = List(9) { 1.seconds to SECOND }
        sound.pieces[MeetingVoice.YOU] = List(9) { 1.seconds to SECOND }
        val store = FullDiskStore(store(), fullAfter = 4)
        val recorder = recorder(store)

        recorder.start(VAULT, MeetingVoice.entries.toSet())

        val ended = recorder.ended.first()
        assertEquals(listOf(MeetingError.Storage, 2.seconds), listOf(ended.error, ended.meeting?.length))
    }

    @Test
    fun `a second start does not cut the first`() = runTest {
        sound.pieces[MeetingVoice.OTHERS] = List(5) { 1.seconds to SECOND }
        val recorder = recorder()

        recorder.start(VAULT, setOf(MeetingVoice.OTHERS))
        runCurrent()
        recorder.start("/other", setOf(MeetingVoice.OTHERS))
        advanceTimeBy(1_500.milliseconds)

        assertEquals(
            VAULT,
            recorder.session.value
                ?.meeting
                ?.vaultPath
        )
        recorder.stop()
    }

    private fun TestScope.store() =
        OkioMeetingStore(files, "/data/recordings".toPath(), FakeAppDispatchers(StandardTestDispatcher(testScheduler)))

    private fun TestScope.recorder(
        store: MeetingStore = store()
    ) = CoroutineMeetingRecorder(
        sound,
        store,
        FakeAppDispatchers(StandardTestDispatcher(testScheduler)),
        object : Clock {
            override fun now() = Instant.fromEpochMilliseconds(ID.toLong())
        },
        testTimeSource
    )

    private companion object {
        const val VAULT = "/vault"
        const val ID = "1798650000000"
        val SECOND = ByteArray(SoundFrames.BYTES_PER_SECOND) { 9 }
    }
}
