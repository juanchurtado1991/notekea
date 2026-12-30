package app.notekea.feature.meetings.presentation

/** What is deleted only after asking. */
sealed interface MeetingsQuestion {
    data class DeleteMeeting(val id: String) : MeetingsQuestion

    data object DeleteModel : MeetingsQuestion
}
