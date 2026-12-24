package app.notekea.core.domain.time

/** The languages a test gives, one of them the [computer]'s or none, and how often they were asked for. */
class FakeCalendarLanguages(
    private val languages: List<CalendarNames>,
    var computer: CalendarNames? = null
) : CalendarLanguages {
    var askedCount = 0

    override fun all(): List<List<CalendarNames>> {
        askedCount++
        return listOf(listOfNotNull(computer)) + languages.map { listOf(it) }
    }

    companion object {
        val FRENCH = CalendarNames(
            listOf(
                "janvier",
                "février",
                "mars",
                "avril",
                "mai",
                "juin",
                "juillet",
                "août",
                "septembre",
                "octobre",
                "novembre",
                "décembre"
            ),
            listOf(
                "janv.",
                "févr.",
                "mars",
                "avr.",
                "mai",
                "juin",
                "juil.",
                "août",
                "sept.",
                "oct.",
                "nov.",
                "déc."
            ),
            listOf("lundi", "mardi", "mercredi", "jeudi", "vendredi", "samedi", "dimanche"),
            listOf("lun.", "mar.", "mer.", "jeu.", "ven.", "sam.", "dim."),
            null
        )

        /** Its November is English's. */
        val GERMAN = CalendarNames(
            listOf(
                "Januar",
                "Februar",
                "März",
                "April",
                "Mai",
                "Juni",
                "Juli",
                "August",
                "September",
                "Oktober",
                "November",
                "Dezember"
            ),
            listOf("Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sept.", "Okt.", "Nov.", "Dez."),
            listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag"),
            listOf("Mo.", "Di.", "Mi.", "Do.", "Fr.", "Sa.", "So."),
            null
        )

        /** October is "octubre" in both, and November is not. */
        val SPANISH = CalendarNames(
            listOf(
                "enero",
                "febrero",
                "marzo",
                "abril",
                "mayo",
                "junio",
                "julio",
                "agosto",
                "septiembre",
                "octubre",
                "noviembre",
                "diciembre"
            ),
            listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sept", "oct", "nov", "dic"),
            listOf("lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"),
            listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom"),
            null
        )

        val CATALAN = CalendarNames(
            listOf(
                "gener",
                "febrer",
                "març",
                "abril",
                "maig",
                "juny",
                "juliol",
                "agost",
                "setembre",
                "octubre",
                "novembre",
                "desembre"
            ),
            listOf("gen.", "febr.", "març", "abr.", "maig", "juny", "jul.", "ag.", "set.", "oct.", "nov.", "des."),
            listOf("dilluns", "dimarts", "dimecres", "dijous", "divendres", "dissabte", "diumenge"),
            listOf("dl.", "dt.", "dc.", "dj.", "dv.", "ds.", "dg."),
            null
        )

        /** Its October is the name of November in [POLISH]. */
        val CROATIAN = CalendarNames(
            listOf(
                "siječanj",
                "veljača",
                "ožujak",
                "travanj",
                "svibanj",
                "lipanj",
                "srpanj",
                "kolovoz",
                "rujan",
                "listopad",
                "studeni",
                "prosinac"
            ),
            listOf("sij", "velj", "ožu", "tra", "svi", "lip", "srp", "kol", "ruj", "lis", "stu", "pro"),
            listOf("ponedjeljak", "utorak", "srijeda", "četvrtak", "petak", "subota", "nedjelja"),
            listOf("pon", "uto", "sri", "čet", "pet", "sub", "ned"),
            null
        )

        val POLISH = CalendarNames(
            listOf(
                "styczeń",
                "luty",
                "marzec",
                "kwiecień",
                "maj",
                "czerwiec",
                "lipiec",
                "sierpień",
                "wrzesień",
                "październik",
                "listopad",
                "grudzień"
            ),
            listOf("sty", "lut", "mar", "kwi", "maj", "cze", "lip", "sie", "wrz", "paź", "lis", "gru"),
            listOf("poniedziałek", "wtorek", "środa", "czwartek", "piątek", "sobota", "niedziela"),
            listOf("pon", "wto", "śro", "czw", "pią", "sob", "nie"),
            null
        )
    }
}
