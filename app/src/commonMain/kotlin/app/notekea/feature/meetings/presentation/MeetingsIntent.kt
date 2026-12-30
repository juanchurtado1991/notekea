package app.notekea.feature.meetings.presentation

import app.notekea.core.common.files.RelativePath
import app.notekea.feature.meetings.domain.MeetingVoice

sealed interface MeetingsIntent {
    data class OnNotesChange(val notes: Set<RelativePath>) : MeetingsIntent

    data class OnVoiceToggle(val voice: MeetingVoice) : MeetingsIntent

    data object OnRecord : MeetingsIntent

    data object OnStop : MeetingsIntent

    data class OnWrite(val id: String) : MeetingsIntent

    data class OnWritingCancel(val id: String) : MeetingsIntent

    data class OnNoteOpen(val note: RelativePath) : MeetingsIntent

    /** A note or a folder of this vault has another place. */
    data class OnRenamed(val from: RelativePath, val to: RelativePath) : MeetingsIntent

    data class OnDeleteAsk(val question: MeetingsQuestion) : MeetingsIntent

    data object OnDeleteConfirm : MeetingsIntent

    data object OnDeleteDismiss : MeetingsIntent

    data object OnErrorDismiss : MeetingsIntent

    data object OnModelInstall : MeetingsIntent

    data object OnModelPause : MeetingsIntent

    data object OnModelCancel : MeetingsIntent
}
