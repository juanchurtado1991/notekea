package app.notekea.feature.meetings.domain

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow

class FakeMeetingRecorder : MeetingRecorder {
    val started = mutableListOf<Pair<String, Set<MeetingVoice>>>()
    val endings = Channel<EndedRecording>(Channel.UNLIMITED)

    override val session = MutableStateFlow<RecordingSession?>(null)
    override val ended = endings.receiveAsFlow()

    override fun start(vaultPath: String, voices: Set<MeetingVoice>) {
        started += vaultPath to voices
    }

    override fun stop() {
        session.value = null
    }
}
