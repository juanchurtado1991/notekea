package app.notekea.feature.meetings.domain

import kotlinx.coroutines.flow.StateFlow

/** Writes the meetings one after the other, whatever screen or vault is open. */
interface MeetingWriter {
    /** Where each meeting asked for is, by its id. */
    val steps: StateFlow<Map<String, WritingStep>>

    fun write(meeting: Meeting, words: MeetingWords)

    fun cancel(id: String)
}
