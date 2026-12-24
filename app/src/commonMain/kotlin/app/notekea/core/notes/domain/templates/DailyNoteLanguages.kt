package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarLanguages
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath

/**
 * The languages a vault's daily notes are named in, learned from the notes themselves: Obsidian writes a date's names
 * in its own language and does not say which. "mercredi 23 décembre 2026" is read by French alone, so today's note is
 * named in French too, and never a second time in English.
 */
class DailyNoteLanguages(private val calendarLanguages: CalendarLanguages) {
    /**
     * The language that reads most of [notes] first, English on a tie and when none is needed. The platform's languages
     * are only asked for when a note looks like a date English cannot read.
     */
    fun of(notes: Collection<RelativePath>, settings: DailyNoteSettings): List<CalendarNames> {
        val format = settings.format
        val english = DatedNames(CalendarNames.ENGLISH, format)
        if (!MomentFormat.hasNames(format)) return listOf(english.language)

        val names = notes
            .filter { it.isMarkdown }
            .mapNotNull { it.insideNamed(RelativePath(settings.folder)) }
            .map { RelativePath.withoutMarkdownExtension(it) }
            .filter { english.mayRead(it) }

        val unread = names.filterNot { english.reads(it) }
        if (unread.isEmpty()) return listOf(english.language)

        return (listOf(english) + readersOf(unread, format))
            .sortedByDescending { reader -> names.count { reader.reads(it) } }
            .map { it.learnedFrom(names) }
    }

    /** The fewest languages that read what can be read of [unread]: each is the one that reads most of what is left. */
    private fun readersOf(unread: List<String>, format: String): List<DatedNames> {
        val candidates = calendarLanguages
            .all()
            .flatMap { if (MomentFormat.hasShortNames(format)) it.spellings() else listOf(it) }
            .distinct()
            .map { DatedNames(it, format) }

        val chosen = mutableListOf<DatedNames>()
        var left = unread

        while (left.isNotEmpty()) {
            val best = candidates
                .filter { it.reads(left.first()) }
                .maxByOrNull { reader -> left.count { reader.reads(it) } }

            if (best != null) chosen += best
            left = left.drop(1).filterNot { best?.reads(it) == true }
        }

        return chosen
    }

    /** What [language] makes of names in [format]. */
    private class DatedNames(val language: CalendarNames, private val format: String) {
        private val momentFormat = MomentFormat(language)

        fun mayRead(name: String): Boolean = momentFormat.mayBeDate(name, format)

        /** A day written `3rd` is English, and no word of a language whose own ordinals are not known. */
        fun reads(name: String): Boolean {
            if (momentFormat.parseDate(name, format) == null) return false
            if (language.ordinals != null) return true
            val ordinal = momentFormat.ordinalIn(name, format) ?: return true
            return ordinal !in CalendarNames.ENGLISH.ordinals.orEmpty()
        }

        /** [language] with its ordinals as [names] write them: the same day's, or the mark most days have. */
        fun learnedFrom(names: List<String>): CalendarNames {
            if (language.ordinals != null) return language
            val written = names.mapNotNull { momentFormat.ordinalIn(it, format) }
            if (written.isEmpty()) return language

            val byDay = written.groupBy { ordinal -> ordinal.takeWhile { it.isDigit() } }
            val mark = mostCommon(written.map { ordinal -> ordinal.dropWhile { it.isDigit() } })

            return language.copy(
                ordinals = (1..CalendarNames.DAYS_IN_LONGEST_MONTH).map { day ->
                    byDay[day.toString()]?.let { mostCommon(it) } ?: (day.toString() + mark)
                }
            )
        }

        private fun mostCommon(written: List<String>): String = written
            .groupingBy { it }
            .eachCount()
            .maxBy { it.value }
            .key
    }
}
