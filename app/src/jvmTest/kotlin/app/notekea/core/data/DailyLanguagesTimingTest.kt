package app.notekea.core.data

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.domain.time.LocalMoment
import app.notekea.core.domain.time.MomentFormat
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.templates.DailyNoteLanguages
import app.notekea.core.notes.domain.templates.DailyNoteSettings
import java.util.Locale
import kotlin.test.Test
import kotlin.test.fail
import kotlin.time.measureTime
import kotlin.time.measureTimedValue

/** Not to be merged: it always fails, to print how long the languages of a vault's days take. */
class DailyLanguagesTimingTest {
    @Test
    fun `how long the languages of the days take`() {
        val languages = JvmCalendarLanguages(Locale.US)
        val (known, loading) = measureTimedValue { languages.all() }
        val spanish = known.flatten().first { it.months.first() == "enero" }
        val lines = mutableListOf("loading ${known.size} languages, ${known.flatten().size} ways: $loading")
        val days = (0 until 2_000L).map { CalendarDate(2021, 1, 1).plusDays(it) }
        val reader = DailyNoteLanguages(languages)

        listOf("YYYY-MM-DD dddd", "YYYY-MM-DD ddd", "D MMMM YYYY").forEach { format ->
            listOf(100, 500, 2_000).forEach { count ->
                val dated = days.take(count).map { MomentFormat(spanish).format(LocalMoment(it), format) }
                val others = days.take(count).mapIndexed { place, day ->
                    if ("MMMM" in format) "${day.day} Reunión $place ${day.year}" else "${day.iso} Reunión con Ana $place"
                }

                listOf("days" to dated, "others" to others, "both" to dated + others).forEach { (what, names) ->
                    val notes = names.map { RelativePath("$it.md") }
                    val time = measureTime { reader.of(notes, DailyNoteSettings("", format, null)) }
                    lines += "$format, $count $what: $time"
                }
            }
        }

        fail(lines.joinToString("\n", "\nTIMING\n"))
    }
}
