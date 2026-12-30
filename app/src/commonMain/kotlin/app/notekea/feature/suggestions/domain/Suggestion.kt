package app.notekea.feature.suggestions.domain

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.tasks.NoteTask
import app.notekea.core.suggestions.domain.SuggestionKind

/** The `id` stays the same while what it says does, so "don't suggest again" holds. */
sealed interface Suggestion {
    val id: String
    val kind: SuggestionKind
    val path: RelativePath
    val line: Int
    val place: IntRange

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

            fun dateOf(id: String): CalendarDate? = id
                .takeIf { it.startsWith(ID_PREFIX) }
                ?.let { CalendarDate.ofIso(it.substringAfterLast(SEPARATOR)) }
        }
    }

    data class BrokenLink(
        override val path: RelativePath,
        override val line: Int,
        val target: String,
        override val place: IntRange
    ) : Suggestion {
        override val id: String get() = "link|${path.value}|${nameKeyOf(target)}"
        override val kind: SuggestionKind get() = SuggestionKind.BROKEN_LINKS
    }

    data class Mentions(
        override val path: RelativePath,
        val named: Map<RelativePath, IntRange>,
        override val line: Int,
        override val place: IntRange
    ) : Suggestion {
        val targets: List<RelativePath> get() = named.keys.toList()
        override val id: String get() = "mentions|${path.value}|" + targets.joinToString(",") { it.value }
        override val kind: SuggestionKind get() = SuggestionKind.MENTIONS
    }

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

    data class Folder(override val path: RelativePath, val folder: RelativePath) : Suggestion {
        override val id: String get() = "folder|${path.value}|${folder.value}"
        override val kind: SuggestionKind get() = SuggestionKind.FOLDERS
        override val line: Int get() = 1
        override val place: IntRange get() = 0..0
    }

    data class NoCards(override val path: RelativePath, val folder: RelativePath) : Suggestion {
        override val id: String get() = "cards|${path.value}"
        override val kind: SuggestionKind get() = SuggestionKind.CARDS
        override val line: Int get() = 1
        override val place: IntRange get() = 0..0
    }

    data class Duplicate(override val path: RelativePath, val copy: RelativePath) : Suggestion {
        override val id: String get() = "copy|${path.value}|${copy.value}"
        override val kind: SuggestionKind get() = SuggestionKind.DUPLICATES
        override val line: Int get() = 1
        override val place: IntRange get() = 0..0
    }
}
