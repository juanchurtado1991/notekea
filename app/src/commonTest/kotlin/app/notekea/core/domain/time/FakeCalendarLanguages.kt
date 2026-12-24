package app.notekea.core.domain.time

/** The languages a test gives, and how often they were asked for. */
class FakeCalendarLanguages(private val languages: List<CalendarNames>) : CalendarLanguages {
    var askedCount = 0

    override fun all(): List<CalendarNames> {
        askedCount++
        return languages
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
