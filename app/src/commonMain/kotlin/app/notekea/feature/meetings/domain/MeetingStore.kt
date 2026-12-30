package app.notekea.feature.meetings.domain

import app.notekea.core.common.Outcome
import app.notekea.core.common.files.RelativePath
import kotlin.time.Instant

/** The meetings kept on this computer, out of the vaults: their sound is too large for Git. */
interface MeetingStore {
    /** The newest first. One cut short by a crash is there, up to where it got. */
    suspend fun all(): List<Meeting>

    suspend fun create(vaultPath: String, startedAt: Instant): Outcome<Meeting, MeetingError>

    suspend fun append(id: String, voice: MeetingVoice, samples: ByteArray): Outcome<Unit, MeetingError>

    /** The mean energy of each frame of the tracks there are. */
    suspend fun energies(id: String): Outcome<Map<MeetingVoice, FloatArray>, MeetingError>

    /** The sound of [turn], as a WAV file, with as many frames of silence [before] and [after] it. */
    suspend fun soundOf(
        id: String,
        turn: SpeechTurn,
        before: Int = 0,
        after: Int = 0
    ): Outcome<ByteArray, MeetingError>

    suspend fun saveNote(id: String, note: RelativePath): Outcome<Unit, MeetingError>

    suspend fun delete(id: String): Outcome<Unit, MeetingError>
}
