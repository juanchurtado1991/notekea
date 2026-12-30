package app.notekea.feature.meetings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.feature.meetings.domain.EndedRecording
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingRecorder
import app.notekea.feature.meetings.domain.MeetingSound
import app.notekea.feature.meetings.domain.MeetingStore
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.RecordingSession
import app.notekea.feature.meetings.domain.SoundFrames
import kotlin.concurrent.atomics.AtomicLong
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalAtomicApi::class)
class CoroutineMeetingRecorder(
    private val sound: MeetingSound,
    private val store: MeetingStore,
    dispatchers: AppDispatchers,
    private val clock: Clock,
    private val timeSource: TimeSource
) : MeetingRecorder {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val current = MutableStateFlow<RecordingSession?>(null)
    private val endings = Channel<EndedRecording>(Channel.UNLIMITED)
    private var job: Job? = null

    override val session: StateFlow<RecordingSession?> = current.asStateFlow()
    override val ended: Flow<EndedRecording> = endings.receiveAsFlow()

    override fun start(vaultPath: String, voices: Set<MeetingVoice>) {
        if (job?.isActive == true) return

        job = scope.launch {
            when (val created = store.create(vaultPath, clock.now())) {
                is Outcome.Failure -> endings.send(EndedRecording(null, created.error))
                is Outcome.Success -> record(created.value, voices)
            }
        }
    }

    override fun stop() {
        job?.cancel()
    }

    fun close() = scope.cancel()

    private suspend fun record(meeting: Meeting, voices: Set<MeetingVoice>) {
        current.value = RecordingSession(meeting)
        val start = timeSource.markNow()
        val written = AtomicLong(0)

        try {
            coroutineScope {
                val clock = launch { count(start) }

                voices
                    .map { voice ->
                        launch {
                            // A full disk ends it for both. With one voice gone, the other one goes on.
                            if (follow(meeting.id, voice, voices, start, written) == MeetingError.Storage) {
                                this@coroutineScope.cancel()
                            }
                        }
                    }.joinAll()

                clock.cancel()
            }
        } finally {
            withContext(NonCancellable) { finish(meeting) }
        }
    }

    private suspend fun count(start: TimeMark) {
        while (true) {
            delay(TICK)
            current.update { it?.copy(elapsed = start.elapsedNow()) }
        }
    }

    /** A device may come, or open once the person allows it. It gives up only when no voice has one to wait for. */
    private suspend fun follow(
        id: String,
        voice: MeetingVoice,
        voices: Set<MeetingVoice>,
        start: TimeMark,
        written: AtomicLong
    ): MeetingError {
        val track = Track(id, voice, start, written)

        while (true) {
            val problem = track.listen()
            val session = current.updateAndGet { it?.copy(problems = it.problems + (voice to problem)) }
            val problems = session?.problems.orEmpty()
            val isWaiting = problem is MeetingError.NotOpen || problem is MeetingError.NoDevice
            val isHopeless = problems.keys == voices && problems.values.none { it is MeetingError.NotOpen }
            if (!isWaiting || (isHopeless && written.load() == 0L)) return problem
            delay(TRY_AGAIN)
        }
    }

    private suspend fun finish(meeting: Meeting) {
        val problems = current.value
            ?.problems
            .orEmpty()
            .values
        val kept = store.all().firstOrNull { it.id == meeting.id && it.sizeBytes > 0 }
        if (kept == null) store.delete(meeting.id)
        val error = MeetingError.Storage.takeIf { it in problems } ?: problems.firstOrNull().takeIf { kept == null }

        current.value = null
        endings.send(EndedRecording(kept, error))
    }

    private inner class Track(
        private val id: String,
        private val voice: MeetingVoice,
        private val start: TimeMark,
        private val writtenInAll: AtomicLong
    ) {
        private var written = 0L

        suspend fun listen(): MeetingError = try {
            sound.listen(voice) { samples ->
                fillGap(samples.size)
                append(samples)
                show(samples)
            }
        } catch (exception: NotKeptException) {
            exception.error
        }

        /**
         * Windows gives nothing while nothing sounds, and a new device takes a while to open: that time is kept as
         * silence, or the two voices would no longer go together.
         */
        private suspend fun fillGap(coming: Int) {
            var missing = bytesIn(start.elapsedNow()) - written - coming
            if (missing <= SLACK_BYTES) return

            while (missing > 0) {
                val part = minOf(missing, SoundFrames.BYTES_PER_SECOND.toLong()).toInt()
                append(ByteArray(part))
                missing -= part
            }
        }

        private suspend fun append(samples: ByteArray) {
            store.append(id, voice, samples).errorOrNull()?.let { throw NotKeptException(it) }
            written += samples.size
            writtenInAll.addAndFetch(samples.size.toLong())
        }

        private fun show(samples: ByteArray) = current.update { session ->
            session?.copy(
                levels = session.levels + (voice to SoundLevel.of(samples)),
                heard = if (samples.any { it != 0.toByte() }) session.heard + voice else session.heard,
                problems = session.problems - voice
            )
        }

        private fun bytesIn(elapsed: Duration): Long =
            (elapsed.toDouble(DurationUnit.SECONDS) * SoundFrames.SAMPLES_PER_SECOND).toLong() *
                SoundFrames.BYTES_PER_SAMPLE
    }

    private class NotKeptException(val error: MeetingError) : Exception()

    private companion object {
        const val SLACK_BYTES = SoundFrames.BYTES_PER_SECOND
        val TICK = 1.seconds
        val TRY_AGAIN = 2.seconds
    }
}
