package app.notekea.core.common.time

import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

internal actual fun calendarNamesOf(tag: String): List<CalendarNames> = Locale
    .getAvailableLocales()
    .filter { it.language == tag }
    .flatMap { locale ->
        listOf(
            namesOf(locale, TextStyle.FULL, TextStyle.SHORT),
            namesOf(locale, TextStyle.FULL_STANDALONE, TextStyle.SHORT_STANDALONE)
        )
    }.distinct()

private fun namesOf(locale: Locale, full: TextStyle, short: TextStyle): CalendarNames = CalendarNames(
    Month.entries.map { it.getDisplayName(full, locale) },
    Month.entries.map { it.getDisplayName(short, locale) },
    DayOfWeek.entries.map { it.getDisplayName(full, locale) },
    DayOfWeek.entries.map { it.getDisplayName(short, locale) },
    null
)
