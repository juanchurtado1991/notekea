package app.notekea.core.platform.data

import app.notekea.core.common.time.CalendarLanguages
import app.notekea.core.common.time.CalendarNames
import app.notekea.core.platform.ComputerLocale
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

class JvmCalendarLanguages(private val computerLocale: Locale = ComputerLocale.value) : CalendarLanguages {
    private val languages by lazy {
        (listOf(computerLocale) + languagesAlone()).map { waysOf(it) }.distinct()
    }

    private fun waysOf(locale: Locale): List<CalendarNames> {
        val inDate = namesOf(locale, TextStyle.FULL, TextStyle.SHORT)
        val alone = namesOf(locale, TextStyle.FULL_STANDALONE, TextStyle.SHORT_STANDALONE)

        return setOf(inDate, alone).filter { locale.language.isNotEmpty() && it.hasNames }
    }

    private val CalendarNames.hasNames: Boolean
        get() =
            (months + shortMonths + weekdays + shortWeekdays).none { name -> name.all { it.isDigit() } } &&
                months.distinct().size == months.size &&
                weekdays.distinct().size == weekdays.size

    override fun all(): List<List<CalendarNames>> = languages

    private fun languagesAlone(): List<Locale> = Locale
        .getAvailableLocales()
        .filter { it.country.isEmpty() && it.variant.isEmpty() }
        .sortedBy { it.toLanguageTag() }

    private fun namesOf(locale: Locale, full: TextStyle, short: TextStyle): CalendarNames = CalendarNames(
        Month.entries.map { it.getDisplayName(full, locale) },
        Month.entries.map { it.getDisplayName(short, locale) },
        DayOfWeek.entries.map { it.getDisplayName(full, locale) },
        DayOfWeek.entries.map { it.getDisplayName(short, locale) },
        null
    )
}
