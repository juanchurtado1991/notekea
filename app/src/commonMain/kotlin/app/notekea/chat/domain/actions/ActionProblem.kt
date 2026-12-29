package app.notekea.chat.domain.actions

import app.notekea.chat.domain.ChatError
import app.notekea.chat.domain.writing.SectionAsked
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.web.domain.PageProblem

/** Why a plan cannot be done as asked, said in the chat instead of guessing. */
sealed interface ActionProblem {
    data class UnknownNote(val name: String) : ActionProblem

    data class UnknownFolder(val name: String) : ActionProblem

    /** A name several notes or folders share, those at [paths]: which one is meant is asked, never the first taken. */
    data class SharedName(
        val name: String,
        val paths: List<String>
    ) : ActionProblem

    /** A web page named as a note's source that the turn did not read: a note is never written from an address. */
    data class PageUnread(val url: String) : ActionProblem

    data class Missing(
        val kind: ActionKind,
        val field: ActionField
    ) : ActionProblem

    data class TooManyNotes(
        val count: Int,
        val most: Int = CheckPlanUseCase.MAX_NOTES
    ) : ActionProblem

    /**
     * One of [notes] may be that of [day], today when it was asked, its date not read for certain: which one takes the
     * change is asked first.
     */
    data class DayUnclear(
        val day: CalendarDate,
        val notes: List<RelativePath>
    ) : ActionProblem

    /** A note the plan would create is already there. */
    data class Exists(val path: RelativePath) : ActionProblem

    /** No open task of the note reads like [text]. */
    data class UnknownTask(val text: String) : ActionProblem

    /** No line of the note, or several alike, reads like [text]. */
    data class UnknownLine(val text: String) : ActionProblem

    /** The request in plain words could not be turned into a query of the vault's properties. */
    data class UnknownQuery(val property: String?) : ActionProblem

    /** A pasted text longer than the notes it can become ([words] in it). */
    data class TextTooLong(val words: Int) : ActionProblem

    /** A part of a pasted text could not be made into notes: none is made, as they would not hold the whole text. */
    data object NotesUnread : ActionProblem

    /** The model or the notes failed while the step's text was written. */
    data class Failed(val error: ChatError) : ActionProblem

    /** Agent mode ran out of moves or time, or its model failed, before it could propose or finish. */
    data object AgentStopped : ActionProblem

    /** No study card could be made from the note: the note backs none the model proposed. */
    data object NoCards : ActionProblem

    /** The notes to write from hold no text Notekea can read (a scanned PDF): nothing is written, not a guess. */
    data class NothingToRead(val names: List<String>) : ActionProblem

    /**
     * The notes to write from say nothing of what the note is about: the model wrote only that they lack it, which
     * is no note to keep.
     */
    data object NotInNotes : ActionProblem

    /** A link between notes whose meaning is not related: left out of the card. */
    data object Unrelated : ActionProblem

    /** The due [days] the person did not ask for, nor did a line read write beside the task: it is added with none. */
    data class DayUnasked(val days: List<String>) : ActionProblem

    /** The words of the request, [time], give the task an hour: it keeps only its day, and no alert comes at one. */
    data class HourUnkept(val time: String) : ActionProblem

    /** A reminder was asked for, and the app sends none: the task on the card is what it can add. */
    data object NoReminders : ActionProblem

    /** The line is kept, and the memory is now longer than a turn is given: some of its lines are not read. */
    data object MemoryFull : ActionProblem

    /** The notes [names] taken out of the changes, as the request does not seem to ask for them. */
    data class NotesUnasked(val names: List<String>) : ActionProblem

    /** The [figures] the card's answer, or the text it adds, gives with nothing behind them. */
    data class FiguresUnbacked(val figures: List<String>) : ActionProblem

    /** The turn was cut short with changes added, out of steps or time: there may be more to change. */
    data object EndedEarly : ActionProblem

    /** The text written twice held placeholders in place of what the notes say: it is not shown as their content. */
    data object NotBacked : ActionProblem

    /** A note written again lost something of its own (a link, an image, a block's id) or gained a figure. */
    data object NotKept : ActionProblem

    /** The note [name] changed since its card was made: written again from the old text, it would lose that. */
    data class NoteChanged(val name: String) : ActionProblem

    /** The note [name] was as read, but writing it failed on disk: it was left as it was. */
    data class NotWritten(val name: String) : ActionProblem

    /** The note [name] writes its tags in a way that cannot be read: a tag added would take their place. */
    data class TagsUnreadable(val name: String) : ActionProblem

    /** What was done can no longer be taken back: the app was closed since, or a step of the undo failed. */
    data object CannotUndo : ActionProblem

    /** A web page could not be clipped, for [reason]; no note was written of it, named by its [url]. */
    data class PageFailed(
        val reason: PageProblem,
        val url: String? = null
    ) : ActionProblem

    /** A pasted page links pages under its path: the chat asks whether to clip only it or them too; nothing written. */
    data class SectionAsked(
        val section: app.notekea.chat.domain.writing.SectionAsked
    ) : ActionProblem
}
