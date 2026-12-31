package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.RenameEntryUseCase
import app.notekea.feature.chat.domain.writing.NoteDraft
import app.notekea.feature.chat.domain.writing.ReadPage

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
    val dropped: List<String> = emptyList(),
    val gone: List<String> = emptyList(),
    val fewerLines: Pair<Int, Int>? = null,
    val isReplaced: Boolean = false,
    val unsaid: List<String> = emptyList(),
    val unbacked: List<String> = emptyList(),
    val isCut: Boolean = false,
    val isGiven: Boolean = false,
    val section: String? = null,
    // The headings its text goes under in each of its [notes], one for each part that goes apart, shown on the card.
    val places: Map<RelativePath, List<String>> = emptyMap(),
    val overwritten: Map<RelativePath, String> = emptyMap(),
    val newDay: CalendarDate? = null,
    // Its text before the app gave it the mark of the list it goes on.
    val unmarked: String? = null
) {
    val isForToday: Boolean
        get() = notes.isEmpty() && kind in ActionKind.INTO_TODAY

    fun onDay(day: CalendarDate, note: RelativePath?): ActionStep = when {
        !isForToday -> this
        note == null -> copy(newDay = day)
        else -> copy(notes = listOf(note))
    }

    /** The folder is checked there, not at the root, or a taken name fails only at Do it. */
    val newNoteFolder: RelativePath?
        get() = folder ?: besideOf(notes = notes).takeIf { kind == ActionKind.WRITE_FROM_NOTES }

    val leftOut: List<String>
        get() = gone + dropped.filter { figure -> gone.none { figure in it } }

    val made: List<RelativePath>
        get() = when {
            kind !in ActionKind.NEW_FILES -> emptyList()
            content.isNotEmpty() -> content.map { it.path } - notes.toSet()
            kind in ActionKind.ONE_NEW_NOTE -> listOf(NoteFileName.pathIn(title, newNoteFolder))
            else -> emptyList()
        }

    val moves: List<Pair<RelativePath, RelativePath>>
        get() = when (kind) {
            ActionKind.MOVE -> target?.let { into -> entries.map { it to into.child(it.name) } }.orEmpty()
            ActionKind.RENAME -> listOfNotNull(renamed?.let { it to RenameEntryUseCase.targetOf(it, title.orEmpty()) })
            else -> emptyList()
        }

    val needed: List<RelativePath>
        get() = notes + listOfNotNull(target.takeIf { kind == ActionKind.LINK_NOTES })

    companion object {
        fun besideOf(notes: List<RelativePath>): RelativePath? = notes.map { it.parent }.distinct().singleOrNull()
    }
}
