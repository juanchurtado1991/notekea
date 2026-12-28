package app.notekea.core.data

import app.notekea.core.domain.time.CalendarLanguages
import app.notekea.core.domain.time.CalendarNames
import app.notekea.core.platform.ComputerLocale
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

/**
 * [CalendarLanguages] from the JDK's Unicode data, which the installers carry in the `jdk.localedata` module: without
 * it Java knows English alone. Each language twice where it names a month otherwise beside a day ("23 декабря",
 * "декабрь 2026"). A country's own names are only known for the computer's.
 */
class JvmCalendarLanguages(
    private val computerLocale: Locale = ComputerLocale.value
) : CalendarLanguages {
    private val languages by lazy {
        (listOf(computerLocale) + languagesAlone()).map { waysOf(it) }.distinct()
    }

    private fun waysOf(locale: Locale): List<CalendarNames> {
        val inDate = namesOf(locale, TextStyle.FULL, TextStyle.SHORT)
        val alone = namesOf(locale, TextStyle.FULL_STANDALONE, TextStyle.SHORT_STANDALONE)

        return setOf(inDate, alone).filter { locale.language.isNotEmpty() && it.hasNames }
    }

    // Java answers with bare numbers for a language it has no names of that kind for.
    private val CalendarNames.hasNames: Boolean
        get() =
            (months + shortMonths + weekdays + shortWeekdays).none { name -> name.all { it.isDigit() } } &&
                months.distinct().size == months.size &&
                weekdays.distinct().size == weekdays.size

    override fun all(): List<List<CalendarNames>> = languages

    // In a fixed order: where two languages read a vault alike, the same one names its new notes every time.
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
