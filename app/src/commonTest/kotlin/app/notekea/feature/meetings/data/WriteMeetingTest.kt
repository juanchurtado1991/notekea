package app.notekea.feature.meetings.data

import app.notekea.core.common.FakeAppDispatchers
import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.FakeNoteContentStore
import app.notekea.core.notes.domain.files.FakeNoteFileOperations
import app.notekea.feature.meetings.domain.FakeSpeechReader
import app.notekea.feature.meetings.domain.HearAgainUseCase
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.feature.meetings.domain.PlanTurnsUseCase
import app.notekea.feature.meetings.domain.SoundFrames
import app.notekea.feature.meetings.domain.WriteMeetingUseCase
import app.notekea.feature.meetings.domain.WritingStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem

class WriteMeetingTest {
    private val files = FakeFileSystem()
    private val operations = FakeNoteFileOperations()
    private val notes = FakeNoteContentStore()

    @Test
    fun `what each one said is written as it was, in order and with its time`() = runTest {
        val store = store()
        val meeting = recorded(store, others = listOf(2..5, 310..312), you = listOf(8..9))
        val reader = FakeSpeechReader(listOf(" Yes. ", "Yes", "yes", "Hello, shall we start?", "Bye."))

        val steps = writer(store, reader)(meeting, WORDS).toList()

        val note = RelativePath("Meetings/Meeting.md")
        assertEquals(WritingStep.Done(note), steps.last())
        assertEquals(
            "## 00:00\n\n**Others** (00:02): Hello, shall we start?\n\n**You** (00:08): Yes.\n\n" +
                "## 05:00\n\n**Others** (05:10): Bye.\n",
            notes.read(VAULT, note)
        )
        assertEquals(note, store.all().single().note)
    }

    @Test
    fun `what one says while the other goes on talking is in its place`() = runTest {
        val store = store()
        val meeting = recorded(store, others = listOf(0..59), you = listOf(10..11))
        val reader = FakeSpeechReader(listOf("Wait.", "Wait", "wait", "One", "two", "three"))

        val note = assertIs<WritingStep.Done>(writer(store, reader)(meeting, WORDS).toList().last()).note

        assertEquals(
            "## 00:00\n\n**Others** (00:00): One\n\n**You** (00:10): Wait.\n\n**Others** (00:15): two three\n",
            notes.read(VAULT, note)
        )
    }

    @Test
    fun `a noise of the microphone does not cut what the others say`() = runTest {
        val store = store()
        val meeting = recorded(store, others = listOf(2..5, 8..9), you = listOf(6..6))
        val reader = FakeSpeechReader(listOf(" . ") + List(3) { "Shall we start with the budget?" })

        val steps = writer(store, reader)(meeting, WORDS).toList()

        assertIs<WritingStep.Done>(steps.last())
        assertEquals(listOf(SECOND, 8 * SECOND), reader.sounds.take(2).map { it.size - HEADER })
    }

    @Test
    fun `what the model makes up of a noise is marked and not written, and a low voice is written`() = runTest {
        val texts = listOf("Hello", "Ou seja, a gente tem", "Yes, I am here.")
        val again = listOf("Agora é a hora", "Yes I am here", "yes, I'm here")
        val store = store()
        val meeting = recorded(store, others = emptyList(), you = listOf(2..5, 100..101, 200..201), low = 100)
        val reader = FakeSpeechReader(texts + again)

        val note = assertIs<WritingStep.Done>(writer(store, reader)(meeting, WORDS).toList().last()).note

        assertEquals(
            "## 00:00\n\n**You** (00:02): Hello [01:40, not understood] Yes, I am here.\n",
            notes.read(VAULT, note)
        )
        assertEquals(List(3) { 5 * SECOND / 2 }, reader.sounds.drop(3).map { it.size - HEADER })
        assertEquals(listOf(true, false), reader.sounds.takeLast(2).map { it.isQuietAt(HEADER) })
    }

    @Test
    fun `the progress never goes back and is full only when nothing is left to hear`() = runTest {
        val store = store()
        val others = listOf(2..5, 8..9, 150..151)
        val meeting = recorded(store, others, you = listOf(6..6, 100..101, 200..201), low = 100)
        val reader = FakeSpeechReader(listOf("Yes.", "", "Hmm", "yes", "no, never", "yes") + List(5) { "Hello" })

        val steps = writer(store, reader)(meeting, WORDS).toList()

        val shown = steps.filterIsInstance<WritingStep.Writing>().map { it.fraction }
        assertIs<WritingStep.Done>(steps.last())
        assertEquals(11, reader.sounds.size)
        assertEquals(shown.sorted(), shown)
        assertEquals(listOf(shown.lastIndex), shown.indices.filter { shown[it] == 1f })
    }

    @Test
    fun `a track left empty by a crash does not take the other one with it`() = runTest {
        val store = store()
        val meeting = recorded(store, others = listOf(2..5), you = emptyList())
        files.write("/data/recordings".toPath() / meeting.id / "you.wav") { }

        val steps = writer(store, FakeSpeechReader(List(3) { "Hello" }))(meeting, WORDS).toList()

        assertIs<WritingStep.Done>(steps.last())
    }

    @Test
    fun `when the model fails nothing is written and the sound is still there to try again`() = runTest {
        val store = store()
        val meeting = recorded(store, others = listOf(2..5), you = listOf(8..9))

        val failed = writer(store, FakeSpeechReader(List(3) { "Hello" }))(meeting, WORDS).toList().last()
        assertEquals(WritingStep.Failed(MeetingError.ModelFailed), failed)
        assertEquals(emptySet(), operations.existing)
        assertNull(store.all().single().note)

        val again = writer(store, FakeSpeechReader(List(6) { "Hi" }))(store.all().single(), WORDS).toList().last()
        assertEquals(WritingStep.Done(RelativePath("Meetings/Meeting.md")), again)
    }

    @Test
    fun `while the chat has the memory it says that it waits, and goes on where it was`() = runTest {
        val store = store()
        val meeting = recorded(store, others = listOf(2..5), you = listOf(8..9))

        val steps = writer(store, FakeSpeechReader(List(6) { "Hi" }, waitsAt = 3))(meeting, WORDS).toList()

        val writing = steps.filterIsInstance<WritingStep.Writing>()
        assertEquals(listOf(4), writing.indices.filter { writing[it].isPaused })
        assertEquals(writing[3].done, writing[4].done)
        assertEquals(WritingStep.Done(RelativePath("Meetings/Meeting.md")), steps.last())
    }

    @Test
    fun `a silent meeting says that nobody was heard and loads no model`() = runTest {
        val store = store()
        val reader = FakeSpeechReader(emptyList())

        val last = writer(store, reader)(recorded(store, emptyList(), emptyList()), WORDS).toList().last()

        assertEquals(WritingStep.Failed(MeetingError.NoSpeech), last)
        assertEquals(emptyList(), reader.sounds)
    }

    @Test
    fun `a recording cut short by a crash is found up to where it got`() = runTest {
        recorded(store(), others = listOf(2..5), you = listOf(8..9))

        val found = store().all().single()

        assertEquals(listOf(VAULT, SECONDS.seconds), listOf(found.vaultPath, found.length))
        assertNotNull(store().energies(found.id).valueOrNull())
    }

    private fun ByteArray.isQuietAt(byte: Int) = this[byte] == 0.toByte()

    /** From second [low] on, what sounds is quiet. */
    private suspend fun recorded(
        store: OkioMeetingStore,
        others: List<IntRange>,
        you: List<IntRange>,
        low: Int = SECONDS
    ): Meeting {
        val meeting = assertNotNull(store.create(VAULT, Instant.fromEpochMilliseconds(1_798_650_000_000)).valueOrNull())

        mapOf(MeetingVoice.OTHERS to others, MeetingVoice.YOU to you).forEach { (voice, speech) ->
            repeat(SECONDS) { second ->
                val loudness = if (second < low) LOUD else LOW
                val value = if (speech.any { second in it }) loudness else 0
                store.append(meeting.id, voice, ByteArray(SoundFrames.BYTES_PER_SECOND) { value })
            }
        }

        return meeting
    }

    private fun writer(store: OkioMeetingStore, reader: FakeSpeechReader) =
        WriteMeetingUseCase(store, PlanTurnsUseCase(), reader, HearAgainUseCase(store, reader), operations, notes)

    private fun TestScope.store() =
        OkioMeetingStore(files, "/data/recordings".toPath(), FakeAppDispatchers(StandardTestDispatcher(testScheduler)))

    private companion object {
        const val VAULT = "/vault"
        const val SECONDS = 315
        const val LOUD: Byte = 20
        const val LOW: Byte = 1
        const val SECOND = SoundFrames.BYTES_PER_SECOND
        const val HEADER = 44
        val WORDS = MeetingWords(
            "Meetings",
            "Meeting",
            mapOf(MeetingVoice.OTHERS to "Others", MeetingVoice.YOU to "You"),
            "not understood"
        )
    }
}
