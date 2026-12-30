package app.notekea.feature.meetings.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.LocalMoment
import app.notekea.feature.meetings.domain.Meeting
import app.notekea.feature.meetings.domain.MeetingError
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.RecordingSession
import app.notekea.feature.meetings.domain.SpeechModelState
import app.notekea.feature.meetings.domain.WritingStep
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

internal object MeetingsPreviewData {
    private const val VAULT = "/vaults/Work"
    private const val SIZE = 119_000_000L
    private val NOTE = RelativePath("Meetings/Meeting 2026-12-29 16.30.md")

    val recorded = rowOf("3", 9)
    val written = rowOf("2", 16, NOTE)
    val failed = rowOf("1", 11)

    val idle = MeetingsState(
        VAULT,
        notes = setOf(NOTE),
        rows = listOf(recorded, written, failed),
        steps = mapOf(
            recorded.meeting.id to WritingStep.Writing(400, 1_000),
            failed.meeting.id to WritingStep.Failed(MeetingError.ModelFailed)
        ),
        model = SpeechModelState(1_019_142_080, true)
    )

    val recording = idle.copy(
        session = RecordingSession(
            rowOf("4", 18).meeting,
            12.minutes + 43.seconds,
            mapOf(MeetingVoice.OTHERS to 0.7f, MeetingVoice.YOU to 0.3f),
            MeetingVoice.entries.toSet()
        )
    )

    private fun rowOf(id: String, hour: Int, note: RelativePath? = null) = MeetingRow(
        Meeting(id, VAULT, Instant.fromEpochMilliseconds(0), 31.minutes, SIZE, note),
        LocalMoment(CalendarDate(2026, 12, 29), hour, 30)
    )
}
