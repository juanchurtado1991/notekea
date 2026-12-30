package app.notekea.core.notes.domain.templates

import app.notekea.core.common.files.RelativePath
import app.notekea.core.common.files.nameKeyOf
import app.notekea.core.common.time.CalendarDate
import app.notekea.core.common.time.CalendarNames
import app.notekea.core.common.time.LocalMoment
import app.notekea.core.common.time.MomentFormat

class DailyNotes {
    private val formats = mutableMapOf<CalendarNames, MomentFormat>()

    fun pathOf(date: CalendarDate, settings: DailyNoteSettings): RelativePath =
        pathIn(writersOf(date, settings).first(), date, settings)

    fun writersOf(date: CalendarDate, settings: DailyNoteSettings): List<CalendarNames> = settings.writers
        .takeIf { writers -> writers.distinctBy { nameKeyOf(pathIn(it, date, settings).value) }.size == 1 }
        ?: listOf(CalendarNames.ENGLISH)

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

    fun dateOf(path: RelativePath, settings: DailyNoteSettings): CalendarDate? {
        if (!path.isMarkdown) return null
        val inside = path.insideNamed(RelativePath(settings.folder)) ?: return null
        val name = RelativePath.withoutMarkdownExtension(inside)
        return settings.languages.firstNotNullOfOrNull { formatIn(it).parseDate(name, settings.format) }
    }

    private fun formatIn(language: CalendarNames): MomentFormat = formats.getOrPut(language) { MomentFormat(language) }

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
