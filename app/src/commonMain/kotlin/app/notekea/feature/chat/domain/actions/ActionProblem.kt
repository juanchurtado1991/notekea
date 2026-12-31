package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.ChatError
import app.notekea.feature.chat.domain.writing.SectionAsked

sealed interface ActionProblem {
    data class UnknownNote(val name: String) : ActionProblem

    data class NotTrashed(val name: String) : ActionProblem

    data object VaultUnread : ActionProblem

    data class UnknownFolder(val name: String) : ActionProblem

    data class SharedName(val name: String, val paths: List<String>) : ActionProblem

    data class PageUnread(val url: String) : ActionProblem

    data class Missing(val kind: ActionKind, val field: ActionField) : ActionProblem

    data class TooManyNotes(val count: Int, val most: Int = CheckPlanUseCase.MAX_NOTES) : ActionProblem

    data class DayUnclear(val day: CalendarDate, val notes: List<RelativePath>) : ActionProblem

    data class Exists(val path: RelativePath) : ActionProblem

    data class UnknownTask(val text: String) : ActionProblem

    data class UnknownLine(val text: String) : ActionProblem

    data class UnknownQuery(val property: String?) : ActionProblem

    data class TextTooLong(val words: Int) : ActionProblem

    data object NotesUnread : ActionProblem

    data class Failed(val error: ChatError) : ActionProblem

    data object AgentStopped : ActionProblem

    data object NoCards : ActionProblem

    data class NothingToRead(val names: List<String>) : ActionProblem

    data object NotInNotes : ActionProblem

    data object LinkToItself : ActionProblem

    data class DayUnasked(val days: List<String>) : ActionProblem

    data class HourUnkept(val time: String) : ActionProblem

    data object NoReminders : ActionProblem

    data object MemoryFull : ActionProblem

    data class NotesUnasked(val names: List<String>) : ActionProblem

    data object NotesUnreviewed : ActionProblem

    data object MembersUnread : ActionProblem

    data object EndedEarly : ActionProblem

    data object NotBacked : ActionProblem

    data object NotKept : ActionProblem

    data class NoteChanged(val name: String) : ActionProblem

    data class PropertyChanged(val name: String, val property: String) : ActionProblem

    data class NotWritten(val name: String) : ActionProblem

    /** A change of the card that a new one took the place of, which the new one does not hold as it was. */
    data class NotCarried(val step: ActionStep) : ActionProblem

    data class NotMade(val name: String) : ActionProblem

    data class TagsUnreadable(val name: String) : ActionProblem

    data object CannotUndo : ActionProblem

    data object Broken : ActionProblem

    /** [changed] could not be put back after [reason], nor [trashed] taken out of the trash. */
    data class PartStayed(
        val changed: List<String>,
        val trashed: List<String>,
        val reason: ActionProblem
    ) : ActionProblem

    data class PageFailed(val reason: PageProblem, val url: String? = null) : ActionProblem

    data class SectionAsked(val section: app.notekea.feature.chat.domain.writing.SectionAsked) : ActionProblem
}
