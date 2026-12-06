package app.notekea.suggestions.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.suggestions.domain.SuggestionKind

/**
 * Something found in the person's notes, named by the note it comes from ([path]), the [line] there (1 for the note
 * as a whole) and its [place] in the note's body, to show it. Its [id] stays the same while what it says does, so a
 * "don't suggest this again" holds.
 */
sealed interface Suggestion {
    val id: String
    val kind: SuggestionKind
    val path: RelativePath
    val line: Int
    val place: IntRange

    /** The open [tasks] of the daily note of [date], a week or less ago. */
    data class TasksLeft(
        override val path: RelativePath,
        val date: CalendarDate,
        val tasks: List<NoteTask>,
        override val line: Int,
        override val place: IntRange
    ) : Suggestion {
        override val id: String get() = "tasks|${path.value}"
        override val kind: SuggestionKind get() = SuggestionKind.TASKS_LEFT
    }

    /** A [date] written on the [line] whose text is [words], coming within a month. */
    data class DateComing(
        override val path: RelativePath,
        override val line: Int,
        val words: String,
        val date: CalendarDate,
        override val place: IntRange
    ) : Suggestion {
        override val id: String get() = ID_PREFIX + path.value + SEPARATOR + date.iso
        override val kind: SuggestionKind get() = SuggestionKind.DATES_COMING

        companion object {
            private const val ID_PREFIX = "date|"
            private const val SEPARATOR = "|"

            /** The date a date's [id] names; null for another kind's. */
            fun dateOf(id: String): CalendarDate? = id
                .takeIf { it.startsWith(prefix = ID_PREFIX) }
                ?.let { CalendarDate.ofIso(text = it.substringAfterLast(delimiter = SEPARATOR)) }
        }
    }

    /** A `[[target]]` written on the [line], to a note that does not exist. */
    data class BrokenLink(
        override val path: RelativePath,
        override val line: Int,
        val target: String,
        override val place: IntRange
    ) : Suggestion {
        override val id: String get() = "link|${path.value}|${target.lowercase()}"
        override val kind: SuggestionKind get() = SuggestionKind.BROKEN_LINKS
    }

    /** The note at [path] writes the names of the notes [named] without linking them, each where it first does. */
    data class Mentions(
        override val path: RelativePath,
        val named: Map<RelativePath, IntRange>,
        override val line: Int,
        override val place: IntRange
    ) : Suggestion {
        val targets: List<RelativePath> get() = named.keys.toList()
        override val id: String get() =
            "mentions|${path.value}|" + targets.joinToString(separator = ",") { it.value }
        override val kind: SuggestionKind get() = SuggestionKind.MENTIONS
    }

    /** The [words] the note at [path] writes of [target], on its [line], tell a fact differently from [target]. */
    data class Contradiction(
        override val path: RelativePath,
        val target: RelativePath,
        val words: String,
        override val line: Int,
        override val place: IntRange
    ) : Suggestion {
        override val id: String get() = "fact|${path.value}|${target.value}|$words"
        override val kind: SuggestionKind get() = SuggestionKind.CONTRADICTIONS
    }

    /** The note at [path], at the vault's root, belongs in [folder], where the notes like it are. */
    data class Folder(
        override val path: RelativePath,
        val folder: RelativePath
    ) : Suggestion {
        override val id: String get() = "folder|${path.value}|${folder.value}"
        override val kind: SuggestionKind get() = SuggestionKind.FOLDERS
        override val line: Int get() = 1
        override val place: IntRange get() = 0..0
    }

    /** The note at [path] has no study cards, though most notes of its [folder] have them. */
    data class NoCards(
        override val path: RelativePath,
        val folder: RelativePath
    ) : Suggestion {
        override val id: String get() = "cards|${path.value}"
        override val kind: SuggestionKind get() = SuggestionKind.CARDS
        override val line: Int get() = 1
        override val place: IntRange get() = 0..0
    }

    /** The note at [path] and its [copy], almost the same. */
    data class Duplicate(
        override val path: RelativePath,
        val copy: RelativePath
    ) : Suggestion {
        override val id: String get() = "copy|${path.value}|${copy.value}"
        override val kind: SuggestionKind get() = SuggestionKind.DUPLICATES
        override val line: Int get() = 1
        override val place: IntRange get() = 0..0
    }
}
