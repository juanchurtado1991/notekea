package app.notekea.feature.meetings.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.RecordingSession
import app.notekea.feature.meetings.domain.SpeechModelState
import app.notekea.feature.meetings.domain.WritingStep

/** [error] is why the last recording ended on its own, or left nothing. */
data class MeetingsState(
    val vaultPath: String,
    val notes: Set<RelativePath> = emptySet(),
    val voices: Set<MeetingVoice> = MeetingVoice.entries.toSet(),
    val session: RecordingSession? = null,
    val rows: List<MeetingRow> = emptyList(),
    val steps: Map<String, WritingStep> = emptyMap(),
    val model: SpeechModelState = SpeechModelState(0),
    val error: MeetingError? = null,
    val asked: MeetingsQuestion? = null
) {
    val isWriting: Boolean get() = steps.values.any { it is WritingStep.Writing }

    /** The note of [meeting], if this vault still has it. One just written may not be listed yet. */
    fun noteOf(meeting: Meeting): RelativePath? =
        meeting.note?.takeIf { it in notes || steps[meeting.id] == WritingStep.Done(it) }
}
