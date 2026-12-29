package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.RenameEntryUseCase

/**
 * A planned step checked against the vault: its [notes], found by their names, the fields as written ([line] a line or
 * a note as it is now, [text] as it will be), the [pages] read that a note is written from, and [content], the text it
 * will write, prepared before the card so the person confirms it.
 */
data class ActionStep(
    val kind: ActionKind,
    val notes: List<RelativePath> = emptyList(),
    val folder: RelativePath? = null,
    val target: RelativePath? = null,
    val template: RelativePath? = null,
    val title: String? = null,
    val text: String? = null,
    val line: String? = null,
    val property: String? = null,
    val value: String? = null,
    val tag: String? = null,
    val due: String? = null,
    val panel: String? = null,
    val theme: String? = null,
    val request: String? = null,
    val url: String? = null,
    val pages: List<ReadPage> = emptyList(),
    val content: List<NoteDraft> = emptyList(),
    // The figures a note written again no longer holds, or the notes made from a text left out, shown on the card.
    val dropped: List<String> = emptyList(),
    // The lines a note written again no longer says, and, when they cannot be compared, how many it had and has.
    val gone: List<String> = emptyList(),
    val fewerLines: Pair<Int, Int>? = null,
    // Whether the text written again is in other words, so that no line tells what it leaves out.
    val isReplaced: Boolean = false,
    // The lines of the text it was first to add there that this one no longer says ([PlannedStep.unsaid]).
    val unsaid: List<String> = emptyList(),
    // The figures of [content] that nothing it was written from holds, shown on the card.
    val unbacked: List<String> = emptyList(),
    // Whether [content] is the person's own text, dictated or pasted, and none of the model's.
    val isGiven: Boolean = false,
    // The headings its [line] or task is under, when the note writes it under others too.
    val section: String? = null,
    // The headings its text goes under in each of its [notes], one for each part that goes apart, shown on the card.
    val places: Map<RelativePath, List<String>> = emptyMap(),
    // The day the person wants a new note for, though one the vault has may be it.
    val newDay: CalendarDate? = null
) {
    /** Whether it writes in today's note, as it names none. */
    val isForToday: Boolean
        get() = notes.isEmpty() && kind in ActionKind.INTO_TODAY

    /** The step with the [note] the person says is [day]'s, or a new one when null; as it is when it needs none. */
    fun onDay(day: CalendarDate, note: RelativePath?): ActionStep = when {
        !isForToday -> this
        note == null -> copy(newDay = day)
        else -> copy(notes = listOf(note))
    }

    /**
     * The folder the note a new note's step writes goes to: the one asked for, else, written from notes, beside them
     * when they share one; null is the root. The name is checked there, not at the root, or a taken one fails only
     * at Do it.
     */
    val newNoteFolder: RelativePath?
        get() = folder ?: besideOf(notes = notes).takeIf { kind == ActionKind.WRITE_FROM_NOTES }

    /** What its text leaves out of the one it is made from: the lines, and the figures none of them says. */
    val leftOut: List<String>
        get() = gone + dropped.filter { figure -> gone.none { figure in it } }

    /** The new files it writes: where its text is written out to, or, with no text, where its title puts its note. */
    val made: List<RelativePath>
        get() = when {
            kind !in ActionKind.NEW_FILES -> emptyList()

            // A chart drawn again in its place is no new file.
            content.isNotEmpty() -> content.map { it.path } - notes.toSet()

            kind in ActionKind.ONE_NEW_NOTE -> listOf(NoteFileName.pathIn(title, newNoteFolder))

            else -> emptyList()
        }

    /** Where a move or a rename takes each entry it acts on, by where it was; none for any other step. */
    val moves: List<Pair<RelativePath, RelativePath>>
        get() = when (kind) {
            ActionKind.MOVE -> target?.let { into -> entries.map { it to into.child(it.name) } }.orEmpty()
            ActionKind.RENAME -> listOfNotNull(renamed?.let { it to RenameEntryUseCase.targetOf(it, title.orEmpty()) })
            else -> emptyList()
        }

    /** The files that must be there for it: the notes it acts on or is written from, and what it links to. */
    val needed: List<RelativePath>
        get() = notes + listOfNotNull(target.takeIf { kind == ActionKind.LINK_NOTES })

    companion object {
        /** The folder [notes] share, where a note written from them goes; null when they share none. */
        fun besideOf(notes: List<RelativePath>): RelativePath? = notes.map { it.parent }.distinct().singleOrNull()
    }
}
