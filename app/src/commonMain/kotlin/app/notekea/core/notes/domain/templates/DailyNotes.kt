package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.nameKeyOf

/**
 * A date's note is its name in the settings' format plus `.md`, in the settings' folder; a note is a daily note when
 * its path reads back as a date.
 */
class DailyNotes {
    private val formats = mutableMapOf<CalendarNames, MomentFormat>()

    /** The path a new note of [date] gets. */
    fun pathOf(date: CalendarDate, settings: DailyNoteSettings): RelativePath =
        pathIn(writersOf(date, settings).first(), date, settings)

    /** The languages a new note of [date] is in: the settings' writers when they name it alike, English when not. */
    fun writersOf(date: CalendarDate, settings: DailyNoteSettings): List<CalendarNames> = settings.writers
        .takeIf { writers -> writers.distinctBy { nameKeyOf(pathIn(it, date, settings).value) }.size == 1 }
        ?: listOf(CalendarNames.ENGLISH)

    /** Every path the vault may have [date]'s note at: the note known to be its, then one per language it may be in. */
    fun pathsOf(date: CalendarDate, settings: DailyNoteSettings): List<RelativePath> {
        val named = settings.languages
            .map { pathIn(it, date, settings) }
            // One language's October may be the name of another's November.
            .filter { dateOf(it, settings) == date }

        return (listOfNotNull(settings.days[date], pathOf(date, settings)) + named).distinct()
    }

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
