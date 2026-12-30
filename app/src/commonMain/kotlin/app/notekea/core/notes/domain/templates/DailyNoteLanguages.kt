package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarLanguages
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.domain.time.PossibleDays
import app.notekea.core.notes.domain.RelativePath

/** Obsidian writes date names and digits in its own language without saying which, so they are learned from notes. */
class DailyNoteLanguages(private val calendarLanguages: CalendarLanguages) {
    fun of(notes: Collection<RelativePath>, settings: DailyNoteSettings): DailyNoteSettings {
        val format = settings.format
        val names = namesOf(notes, settings.folder)
        val anyText = MomentFormat.shapeOf(format)
        val shaped = names.filterKeys { anyText.fits(it) }
        val anyDay = PossibleDays(format)
        val possible = names.filterKeys { anyDay.of(it).isNotEmpty() }
        if (shaped.isEmpty() && possible.isEmpty()) return settings

        val platform = if (MomentFormat.isOfLanguage(format)) platformReaders(format) else emptyList()
        val learned = learnedFrom(shaped, settings, platform)
        val certain = learned.days.values.toSet()

        return learned.copy(unclear = unclearIn(possible.filterValues { it !in certain }, format, platform.flatten()))
    }

    private fun unclearIn(
        names: Map<String, RelativePath>,
        format: String,
        platform: List<DatedNames>
    ): Map<CalendarDate, List<RelativePath>> {
        if (names.isEmpty()) return emptyMap()
        val possibleDays = PossibleDays(format, platform.map { it.language } + CalendarNames.ENGLISH)

        return names
            .flatMap { (name, path) -> possibleDays.of(name).map { it to path } }
            .groupBy({ it.first }, { it.second })
    }

    private fun learnedFrom(
        shaped: Map<String, RelativePath>,
        settings: DailyNoteSettings,
        platform: List<List<DatedNames>>
    ): DailyNoteSettings {
        val format = settings.format
        val english = DatedNames(CalendarNames.ENGLISH, format)

        val known = MomentFormat.shapeOf(format, (platform.flatten() + english).map { it.language })
        val paths = shaped.filterKeys { known.fits(it) }
        val names = paths.keys.toList()
        if (names.isEmpty()) return settings
        val unread = names.filterNot { english.reads(it) }

        val found = if (unread.isEmpty()) {
            val computers = computersReaderOf(names, english, platform.firstOrNull().orEmpty())
            listOfNotNull(computers?.let { listOf(it) }, listOf(english))
        } else {
            (listOf(listOf(english)) + readersOf(unread, names, platform))
                .sortedByDescending { group -> names.count { group.first().reads(it) } }
        }

        val groups = found.map { group -> group.map { it.learnedFrom(names) } }

        val readers = groups.flatten()

        return settings.copy(
            languages = readers.map { it.language }.distinct(),
            writers = groups.first().map { it.language },
            days = daysOf(paths, readers, platform.flatten())
        )
    }

    private fun namesOf(notes: Collection<RelativePath>, folder: String): Map<String, RelativePath> = notes
        .filter { it.isMarkdown }
        .sortedByDescending { it.value }
        .mapNotNull { path ->
            path.insideNamed(RelativePath(folder))?.let { RelativePath.withoutMarkdownExtension(it) to path }
        }.toMap()

    private fun platformReaders(format: String): List<List<DatedNames>> = calendarLanguages.all().map { ways ->
        ways
            .flatMap { if (MomentFormat.hasShortNames(format)) it.spellings() else listOf(it) }
            .distinct()
            .map { DatedNames(it, format) }
    }

    private fun computersReaderOf(names: List<String>, english: DatedNames, ways: List<DatedNames>): DatedNames? = ways
        .filter { it.language.months != english.language.months }
        .firstOrNull { reader -> names.all { reader.writes(it) && reader.dateOf(it) == english.dateOf(it) } }

    private fun readersOf(
        unread: List<String>,
        names: List<String>,
        platform: List<List<DatedNames>>
    ): List<List<DatedNames>> {
        val chosen = mutableListOf<List<DatedNames>>()
        var left = unread

        while (left.isNotEmpty()) {
            val alike = bestReadersOf(left.first(), names, platform)
            if (alike.isNotEmpty()) chosen += alike
            left = left.drop(1).filterNot { name -> alike.any { it.reads(name) } }
        }

        return chosen
    }

    private fun bestReadersOf(
        name: String,
        names: List<String>,
        platform: List<List<DatedNames>>
    ): List<DatedNames> {
        fun countOf(reader: DatedNames): Int = names.count { reader.reads(it) }

        val readers = platform.map { ways -> ways.filter { it.reads(name) }.maxByOrNull { countOf(it) } }
        val most = readers.filterNotNull().maxOfOrNull { countOf(it) } ?: return emptyList()
        val computers = readers.first()?.takeIf { countOf(it) == most }
        if (computers != null) return listOf(computers)

        val alike = readers.filterNotNull().filter { countOf(it) == most }
        val isClear = names.all { read -> datesOf(read, alike.filter { it.reads(read) }).size <= 1 }
        return if (isClear) alike else emptyList()
    }

    private fun daysOf(
        paths: Map<String, RelativePath>,
        readers: List<DatedNames>,
        platform: List<DatedNames>
    ): Map<CalendarDate, RelativePath> {
        val byReader = paths.entries.groupBy { (name) -> readers.firstOrNull { it.reads(name) } }

        val dated = readers.reversed().fold(datedIn(byReader[null].orEmpty(), platform)) { days, reader ->
            days + datedIn(byReader[reader].orEmpty().sortedBy { (name) -> reader.writesAsIs(name) }, listOf(reader))
        }

        return dated.toMap()
    }

    private fun datedIn(
        notes: List<Map.Entry<String, RelativePath>>,
        readers: List<DatedNames>
    ): List<Pair<CalendarDate, RelativePath>> = notes.mapNotNull { (name, path) ->
        datesOf(name, readers).singleOrNull()?.let { it to path }
    }

    private fun datesOf(name: String, readers: List<DatedNames>): Set<CalendarDate> =
        readers.mapNotNull { it.dateOf(name) }.toSet()
}
