package app.notekea.feature.meetings.data

import app.notekea.core.common.Outcome
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingStore
import app.notekea.feature.meetings.domain.MeetingVoice

class FullDiskStore(private val store: MeetingStore, private var fullAfter: Int) : MeetingStore by store {
    override suspend fun append(id: String, voice: MeetingVoice, samples: ByteArray): Outcome<Unit, MeetingError> =
        if (fullAfter-- > 0) store.append(id, voice, samples) else Outcome.Failure(MeetingError.Storage)
}
