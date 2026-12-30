package app.notekea.feature.meetings.presentation

import app.notekea.core.common.files.RelativePath

sealed interface MeetingsEffect {
    data class OpenNote(val note: RelativePath) : MeetingsEffect
}
