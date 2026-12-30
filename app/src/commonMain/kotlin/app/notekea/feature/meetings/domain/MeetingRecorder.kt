package app.notekea.feature.meetings.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Records one meeting at a time, whatever screen or vault is open. */
interface MeetingRecorder {
    val session: StateFlow<RecordingSession?>

    /** The recordings that ended, by [stop] or on their own with the reason. */
    val ended: Flow<EndedRecording>

    fun start(vaultPath: String, voices: Set<MeetingVoice>)

    fun stop()
}
