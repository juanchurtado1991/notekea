package app.notekea.feature.meetings.presentation

import app.notekea.core.common.time.LocalMoment
import app.notekea.core.common.time.twoDigits
import app.notekea.feature.meetings.domain.MeetingVoice
import app.notekea.feature.meetings.domain.MeetingWords
import app.notekea.resources.Res
import app.notekea.resources.meetings_folder
import app.notekea.resources.meetings_not_understood
import app.notekea.resources.meetings_note_title
import app.notekea.resources.meetings_others
import app.notekea.resources.meetings_you
import org.jetbrains.compose.resources.getString

internal suspend fun meetingWordsOf(startedAt: LocalMoment): MeetingWords = MeetingWords(
    getString(Res.string.meetings_folder),
    getString(
        Res.string.meetings_note_title,
        startedAt.date.iso,
        startedAt.hour.twoDigits(),
        startedAt.minute.twoDigits()
    ),
    mapOf(
        MeetingVoice.OTHERS to getString(Res.string.meetings_others),
        MeetingVoice.YOU to getString(Res.string.meetings_you)
    ),
    getString(Res.string.meetings_not_understood)
)
