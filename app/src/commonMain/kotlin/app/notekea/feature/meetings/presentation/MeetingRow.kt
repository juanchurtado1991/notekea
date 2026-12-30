package app.notekea.feature.meetings.presentation

import app.notekea.core.common.time.LocalMoment
import app.notekea.feature.meetings.domain.Meeting

data class MeetingRow(val meeting: Meeting, val startedAt: LocalMoment)
