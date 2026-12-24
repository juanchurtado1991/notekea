package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath

/**
 * A date's note is its name in the settings' format plus `.md`, in the settings' folder; a note is a daily note when
 * its path reads back as a date.
 */
class DailyNotes {
    private val formats = mutableMapOf<CalendarNames, MomentFormat>()

    /** The path a new note of [date] gets. */
    fun pathOf(date: CalendarDate, settings: DailyNoteSettings): RelativePath =
        pathIn(settings.languages.first(), date, settings)

    /** Every path the vault may have [date]'s note at, one per language its notes are named in, [pathOf]'s first. */
    fun pathsOf(date: CalendarDate, settings: DailyNoteSettings): List<RelativePath> = settings.languages
        .map { pathIn(it, date, settings) }
        // One language's October may be the name of another's November.
        .filter { dateOf(it, settings) == date }
        .plus(pathOf(date, settings))
        .distinct()

    private fun pathIn(language: CalendarNames, date: CalendarDate, settings: DailyNoteSettings): RelativePath {
        val name = formatIn(language).format(LocalMoment(date), settings.format)

        val inFolder = listOf(settings.folder, name + RelativePath.MARKDOWN_EXTENSION).filter {
            it.isNotEmpty()
        }

        return RelativePath(inFolder.joinToString(RelativePath.SEPARATOR))
    }

    /** Null when [path] is not a daily note. */
    fun dateOf(path: RelativePath, settings: DailyNoteSettings): CalendarDate? {
        if (!path.isMarkdown) return null
        val inside = path.insideNamed(RelativePath(settings.folder)) ?: return null
        val name = RelativePath.withoutMarkdownExtension(inside)
        return settings.languages.firstNotNullOfOrNull { formatIn(it).parseDate(name, settings.format) }
    }

    private fun formatIn(language: CalendarNames): MomentFormat = formats.getOrPut(language) { MomentFormat(language) }

    /** Null when [path] is not a daily note. */
    fun neighborsOf(
        path: RelativePath,
        notes: Collection<RelativePath>,
        settings: DailyNoteSettings
    ): DayNeighbors? {
        val date = dateOf(path, settings) ?: return null

        val dated = notes.mapNotNull { note ->
            dateOf(note, settings)?.let {
                it to note
            }
        }

        return DayNeighbors(
            date,
            dated
                .filter { it.first < date }
                .maxByOrNull { it.first }
                ?.second,
            dated
                .filter { it.first > date }
                .minByOrNull { it.first }
                ?.second
        )
    }
}
