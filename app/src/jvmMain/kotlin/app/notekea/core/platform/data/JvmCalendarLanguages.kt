package app.notekea.core.platform.data

import app.notekea.core.common.time.CalendarLanguages
import app.notekea.core.common.time.CalendarNames
import app.notekea.core.common.time.waysOf
import app.notekea.core.platform.ComputerLocale
import java.util.Locale

class JvmCalendarLanguages(private val computerLocale: Locale = ComputerLocale.value) : CalendarLanguages {
    private val languages by lazy {
        (listOf(computerLocale) + languagesAlone())
            .map { locale ->
                waysOf(locale).filter { locale.language.isNotEmpty() && it.hasNames }
            }.distinct()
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
}
