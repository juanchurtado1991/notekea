package app.notekea.feature.meetings.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeMeetingWriter : MeetingWriter {
    val asked = mutableListOf<Pair<String, String>>()

    override val steps = MutableStateFlow(emptyMap<String, WritingStep>())

    override fun write(meeting: Meeting, words: MeetingWords) {
        asked += meeting.id to words.title
    }

    override fun cancel(id: String) = steps.update { it - id }
}
