package app.notekea.core.notes.domain.templates

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.domain.time.ScriptDigits
import app.notekea.core.platform.composed

/** What [language] makes of names in [format]. */
internal class DatedNames(val language: CalendarNames, private val format: String) {
    private val momentFormat = MomentFormat(language)

    /** The day [name] is, whatever follows its number in a language whose ordinals are not known. */
    fun dateOf(name: String): CalendarDate? = momentFormat.parseDate(name, format)

    /** A day written `3rd` is English, and no word of a language whose own ordinals are not known. */
    fun reads(name: String): Boolean {
        if (dateOf(name) == null) return false
        if (language.ordinals != null) return true
        val ordinal = momentFormat.ordinalIn(name, format) ?: return true
        return ordinal !in CalendarNames.ENGLISH.ordinals.orEmpty()
    }

    /** Whether [name] is written as this language does, capitals included, whatever its punctuation. */
    fun writes(name: String): Boolean = reads(name) &&
        dateOf(name)?.let { MomentFormat.withMarksAlike(written(it)) } == MomentFormat.withMarksAlike(name.composed())

    /** Whether [name] is what this language would write, to the last mark. */
    fun writesAsIs(name: String): Boolean = dateOf(name)?.let { written(it) } == name.composed()

    private fun written(date: CalendarDate): String = momentFormat.format(LocalMoment(date), format)

    /** With the ordinals and the digits of the [names] this language reads. */
    fun learnedFrom(names: List<String>): DatedNames {
        val read = names.filter { reads(it) }
        val ordinals = language.ordinals ?: ordinalsIn(read)
        return DatedNames(language.copy(ordinals = ordinals, zero = zeroIn(read) ?: language.zero), format)
    }

    // The nought of the digits most used in [names]; null when they have none.
    private fun zeroIn(names: List<String>): Char? = names
        .flatMap { name -> name.mapNotNull { ScriptDigits.zeroOf(it) } }
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key

    // A day written in [names] as it is there, and any other with the mark most days have. A mark one day alone has is
    // that day's ("1er"), so the others get their number.
    private fun ordinalsIn(names: List<String>): List<String>? {
        val written = names.mapNotNull { momentFormat.ordinalIn(it, format) }
        if (written.isEmpty()) return null

        val byDay = written.groupBy { numberOf(it) }
        val mark = sharedMark(written.toSet())

        return (1..CalendarNames.DAYS_IN_LONGEST_MONTH).map { day ->
            byDay[day.toString()]?.let { mostCommon(it) } ?: (day.toString() + mark)
        }
    }

    private fun sharedMark(ordinals: Set<String>): String {
        val days = ordinals.groupBy({ it.removePrefix(numberOf(it)) }, { numberOf(it) })
        val most = days.values.maxOf { it.size }
        val mark = days.filterValues { it.size == most }.keys.singleOrNull()
        return mark?.takeIf { most > 1 }.orEmpty()
    }

    private fun numberOf(ordinal: String): String = ordinal.takeWhile { it.isDigit() }

    private fun mostCommon(written: List<String>): String = written
        .groupingBy { it }
        .eachCount()
        .maxBy { it.value }
        .key
}
