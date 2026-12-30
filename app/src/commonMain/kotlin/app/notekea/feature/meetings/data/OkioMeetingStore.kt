package app.notekea.feature.meetings.data

import app.notekea.core.common.AppDispatchers
import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import app.notekea.core.platform.data.jsonOrNull
import app.notekea.core.platform.data.writeWhole
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingStore
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.SoundFrames
import app.notekea.feature.meetings.domain.SpeechTurn
import co.touchlab.kermit.Logger
import com.ghost.serialization.Ghost
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okio.Buffer
import okio.BufferedSource
import okio.FileSystem
import okio.IOException
import okio.Path
import okio.buffer
import okio.use

/** A folder for each meeting: a WAV file for each voice, written as it is heard, and what the meeting is. */
class OkioMeetingStore(
    private val fileSystem: FileSystem,
    private val root: Path,
    private val dispatchers: AppDispatchers
) : MeetingStore {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun all(): List<Meeting> = withContext(dispatchers.io) {
        fileSystem
            .listOrNull(root)
            .orEmpty()
            .mapNotNull(::meetingIn)
            .sortedByDescending { it.startedAt }
    }

    override suspend fun create(vaultPath: String, startedAt: Instant): Outcome<Meeting, MeetingError> = onDisk {
        val id = startedAt.toEpochMilliseconds().toString()
        fileSystem.createDirectories(root / id)
        save(id, StoredMeeting(vaultPath, startedAt.toEpochMilliseconds()))
        Meeting(id, vaultPath, startedAt, 0.milliseconds, 0)
    }

    // The header is rewritten each time: a crash then leaves a file any player opens, up to where it got.
    override suspend fun append(id: String, voice: MeetingVoice, samples: ByteArray): Outcome<Unit, MeetingError> =
        onDisk {
            fileSystem.openReadWrite(trackOf(id, voice)).use { track ->
                val end = maxOf(track.size(), WaveHeader.BYTES)
                track.write(end, Buffer().write(samples), samples.size.toLong())
                val header = WaveHeader.of(end + samples.size - WaveHeader.BYTES)
                track.write(0, header, header.size)
            }
        }

    override suspend fun energies(id: String): Outcome<Map<MeetingVoice, FloatArray>, MeetingError> = onDisk {
        MeetingVoice.entries.filter { soundBytesOf(id, it) > 0 }.associateWith { voice ->
            fileSystem.source(trackOf(id, voice)).buffer().use { track ->
                track.skip(WaveHeader.BYTES)

                FloatArray((soundBytesOf(id, voice) / SoundFrames.BYTES_PER_FRAME).toInt()) {
                    currentCoroutineContext().ensureActive()
                    energyOfNextFrame(track)
                }
            }
        }
    }

    override suspend fun soundOf(
        id: String,
        turn: SpeechTurn,
        before: Int,
        after: Int
    ): Outcome<ByteArray, MeetingError> = onDisk {
        val size = turn.length.toLong() * SoundFrames.BYTES_PER_FRAME
        val sound = WaveHeader.of(size + (before + after) * SoundFrames.BYTES_PER_FRAME)
        sound.write(ByteArray(before * SoundFrames.BYTES_PER_FRAME))

        fileSystem.openReadOnly(trackOf(id, turn.voice)).use { track ->
            val start = WaveHeader.BYTES + turn.frames.first.toLong() * SoundFrames.BYTES_PER_FRAME
            track.source(start).buffer().use { it.readFully(sound, size) }
        }

        sound.write(ByteArray(after * SoundFrames.BYTES_PER_FRAME))
        sound.readByteArray()
    }

    override suspend fun saveNote(id: String, note: RelativePath): Outcome<Unit, MeetingError> = onDisk {
        val stored = storedIn(root / id) ?: throw IOException(GONE)
        save(id, stored.copy(note = note.value))
    }

    override suspend fun delete(id: String): Outcome<Unit, MeetingError> = onDisk {
        fileSystem.deleteRecursively(root / id)
    }

    private fun meetingIn(folder: Path): Meeting? {
        val stored = storedIn(folder) ?: return null
        val tracks = MeetingVoice.entries.map { soundBytesOf(folder.name, it) }

        return Meeting(
            folder.name,
            stored.vaultPath,
            Instant.fromEpochMilliseconds(stored.startedAtMillis),
            (tracks.max() * MILLIS_PER_SECOND / SoundFrames.BYTES_PER_SECOND).milliseconds,
            tracks.sum(),
            stored.note?.let(::RelativePath)
        )
    }

    private fun storedIn(folder: Path): StoredMeeting? = try {
        val json = fileSystem.read(folder / MEETING_FILE) { readUtf8() }
        jsonOrNull { Ghost.deserialize<StoredMeeting>(json) }
    } catch (_: IOException) {
        null
    }

    private suspend fun save(id: String, meeting: StoredMeeting) =
        fileSystem.writeWhole(root / id / MEETING_FILE, Ghost.serialize(meeting))

    private fun soundBytesOf(id: String, voice: MeetingVoice): Long =
        ((fileSystem.metadataOrNull(trackOf(id, voice))?.size ?: 0) - WaveHeader.BYTES).coerceAtLeast(0)

    private fun energyOfNextFrame(track: BufferedSource): Float {
        var sum = 0.0

        repeat(SoundFrames.SAMPLES_PER_FRAME) {
            val sample = track.readShortLe().toDouble()
            sum += sample * sample
        }

        return (sum / SoundFrames.SAMPLES_PER_FRAME).toFloat()
    }

    private fun trackOf(id: String, voice: MeetingVoice): Path = root / id / when (voice) {
        MeetingVoice.OTHERS -> OTHERS_FILE
        MeetingVoice.YOU -> YOUR_FILE
    }

    private suspend fun <T> onDisk(block: suspend () -> T): Outcome<T, MeetingError> = withContext(dispatchers.io) {
        try {
            Outcome.Success(block())
        } catch (exception: IOException) {
            logger.w(exception) { NOT_DONE }
            Outcome.Failure(MeetingError.Storage)
        }
    }

    private companion object {
        const val LOG_TAG = "OkioMeetingStore"
        const val GONE = "The meeting is gone"
        const val NOT_DONE = "A meeting could not be read or written"
        const val MEETING_FILE = "meeting.json"
        const val OTHERS_FILE = "others.wav"
        const val YOUR_FILE = "you.wav"
        const val MILLIS_PER_SECOND = 1_000L
    }
}
