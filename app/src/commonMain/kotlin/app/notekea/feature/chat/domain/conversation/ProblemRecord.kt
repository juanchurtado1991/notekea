package app.notekea.feature.chat.domain.conversation

import app.notekea.core.web.domain.PageProblem
import app.notekea.feature.chat.domain.actions.ActionProblem

/** Why a change was not done, as the next turn's record says it. */
internal object ProblemRecord {
    private const val IN_TRASH = " (now in the trash)"

    fun of(problem: ActionProblem): String = when (problem) {
        is ActionProblem.UnknownNote -> "there is no note called \"${problem.name}\""
        is ActionProblem.UnknownFolder -> "there is no folder called \"${problem.name}\""
        is ActionProblem.SharedName -> "\"${problem.name}\" names several: ${problem.paths.joinToString("; ")}"
        is ActionProblem.PageUnread -> "the page ${problem.url} was not read"
        is ActionProblem.Missing -> "its ${problem.field.written} was not given"
        is ActionProblem.TooManyNotes -> "it was for ${problem.count} notes, and ${problem.most} at most go at once"
        is ActionProblem.DayUnclear -> "today's note may be any of: ${problem.notes.joinToString("; ") { it.bare() }}"
        is ActionProblem.Exists -> "a note \"${problem.path.bare()}\" is already there"
        is ActionProblem.UnknownTask -> "the note has no open task like \"${problem.text}\""
        is ActionProblem.UnknownLine -> "the note has no one line like \"${problem.text}\""
        is ActionProblem.UnknownQuery -> queryOf(problem.property)
        is ActionProblem.TextTooLong -> "the text has ${problem.words} words, too many to turn into notes at once"
        ActionProblem.NotesUnread -> "a part of the text could not be turned into notes"
        is ActionProblem.Failed -> "the AI model stopped before it was done"
        ActionProblem.AgentStopped -> "the work took too long or the AI model failed"
        ActionProblem.NoCards -> "no study card could be made that the note backs"
        is ActionProblem.NothingToRead -> "no text could be read in ${problem.names.joinToString("; ")}"
        ActionProblem.NotInNotes -> "the notes say nothing about it"
        ActionProblem.LinkToItself -> "it would link a note to itself"
        is ActionProblem.DayUnasked -> "nothing gives the task the due day ${problem.days.joinToString()}"
        is ActionProblem.HourUnkept -> "a task keeps only its day, not the hour in \"${problem.time}\""
        ActionProblem.NoReminders -> "the app cannot remind of anything"
        ActionProblem.MemoryFull -> "the memory is full"
        is ActionProblem.NotesUnasked -> "the request does not ask for: ${problem.names.joinToString("; ")}"
        ActionProblem.NotesUnreviewed -> "its notes are too many to check one by one"
        ActionProblem.MembersUnread -> "the folder has more notes than could be read"
        ActionProblem.EndedEarly -> "the work stopped before its end"
        ActionProblem.NotBacked -> "it could not be written from what the notes say alone"
        ActionProblem.NotKept -> "the note could not be written again with all it holds"
        is ActionProblem.NoteChanged -> "\"${problem.name}\" changed after the card was made"
        is ActionProblem.PropertyChanged -> "${problem.property} of \"${problem.name}\" changed after the card was made"
        is ActionProblem.NotTrashed -> "\"${problem.name}\" could not be put in the trash"
        ActionProblem.VaultUnread -> "the notes could not be read"
        is ActionProblem.NotWritten -> "\"${problem.name}\" could not be saved"
        is ActionProblem.NotCarried -> "the card before it also held: ${problem.step.kind.written}"
        is ActionProblem.NotMade -> "the note \"${problem.name}\" could not be made"
        is ActionProblem.TagsUnreadable -> "the tags of \"${problem.name}\" could not be read"
        ActionProblem.CannotUndo -> "not all of it could be undone"
        ActionProblem.Broken -> "something in the app broke, and nothing was changed"
        is ActionProblem.PartStayed -> (problem.changed + problem.trashed.map { "$it$IN_TRASH" }).joinToString("; ")
        is ActionProblem.PageFailed -> pageOf(problem.reason, problem.url)
        is ActionProblem.SectionAsked -> "the page is one of ${problem.section.count}, and which to save was asked"
    }

    private fun queryOf(property: String?): String =
        property?.let { "the notes have no property \"$it\"" } ?: "it could not be turned into a search of the notes"

    private fun pageOf(reason: PageProblem, url: String?): String {
        val page = listOfNotNull("the page", url).joinToString(" ")
        return "$page could not be read (${reason.name.lowercase().replace('_', ' ')})"
    }
}
