package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath

/**
 * A date's note is its name in the settings' format plus `.md`, in the settings' folder; a note is a daily note when
 * its path reads back as a date.
 */
class DailyNotes {
    private val momentFormat = MomentFormat()

    fun pathOf(date: CalendarDate, settings: DailyNoteSettings): RelativePath {
        val name = momentFormat.format(LocalMoment(date), settings.format)

        val inFolder = listOf(settings.folder, name + RelativePath.MARKDOWN_EXTENSION).filter {
            it.isNotEmpty()
        }

        return RelativePath(inFolder.joinToString(RelativePath.SEPARATOR))
    }

    /** Null when [path] is not a daily note. */
    fun dateOf(path: RelativePath, settings: DailyNoteSettings): CalendarDate? {
        if (!path.isMarkdown) return null

        val prefix = settings
            .folder
            .takeIf { it.isNotEmpty() }
            ?.let {
                it + RelativePath.SEPARATOR
            }.orEmpty()

        if (!path.value.startsWith(prefix, true)) return null

        val name = path
            .value
            .drop(n = prefix.length)
            .dropLast(RelativePath.MARKDOWN_EXTENSION.length)

        return momentFormat.parseDate(name, settings.format)
    }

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
