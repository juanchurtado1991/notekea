package app.notekea.feature.chat.domain.tools.app

import app.notekea.core.common.time.CalendarDate
import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.preferences.domain.AppLanguage
import app.notekea.feature.chat.domain.language.ReplyLanguage
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.tools.replyOf
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class DatePhrasesTest {
    @Test
    fun `a count beyond any calendar is no day, and one within it still is`() {
        val today = CalendarDate(2026, 12, 8)

        assertEquals(
            listOf(
                null,
                null,
                CalendarDate(2300, 12, 8),
                CalendarDate(2026, 11, 8)
            ),
            listOf(
                "in 99999999999 days",
                "99999999999 years ago",
                "in 274 years",
                "1 month ago"
            ).map { DatePhrases.spokenIn(null).of(it, today) }
        )
    }

    @Test
    fun `a period named by itself is all its days, and a weekday alone the last one or the coming one`() {
        val today = CalendarDate(2026, 11, 28)
        val friday = CalendarDate(2026, 12, 4)
        val lastFriday = CalendarDate(2026, 11, 27)

        assertEquals(
            listOf(
                listOf(CalendarDate(2026, 11, 30)..CalendarDate(2026, 12, 6)),
                listOf(CalendarDate(2026, 12, 1)..CalendarDate(2026, 12, 31)),
                listOf(CalendarDate(2027, 1, 1)..CalendarDate(2027, 12, 31)),
                listOf(friday..friday),
                listOf(lastFriday..lastFriday, friday..friday),
                emptyList()
            ),
            listOf("next week", "el mes que viene", "next year", "friday next week", "the friday visit", "the visit")
                .map { DatePhrases.spokenIn(null).spansOf(it, today) }
        )
    }

    @Test
    fun `days are read in the language of the turn, with its accents or without, and in English beside it`() {
        val today = CalendarDate(2026, 12, 22)

        assertEquals(
            listOf("2027-01-05", "2026-02-05", "2026-03-05", "2026-01-05", "2026-12-25", "2026-09-05", "2026-12-25"),
            listOf(
                "German" to "5. Januar 2027",
                "French" to "5 fevrier",
                "Portuguese" to "5 de março",
                "Italian" to "5 gennaio",
                "Italian" to "venerdì",
                "Spanish" to "5 de setiembre",
                "French" to "next Friday"
            ).map { (language, said) -> DatePhrases.spokenIn(language).whole(said, today)?.iso }
        )
    }

    @Test
    fun `a weekday is read with its ending, by day or by many`() {
        val today = CalendarDate(2026, 12, 22)

        assertEquals(
            listOf("2026-12-25", "2026-12-26", "2026-12-28", "2026-12-29"),
            listOf(
                "English" to "what I do on Fridays",
                "Spanish" to "las notas de los sábados",
                "German" to "die Notiz vom Montagabend",
                "French" to "les notes des mardis"
            ).map { (language, said) -> DatePhrases.spokenIn(language).of(said, today)?.iso }
        )
    }

    @Test
    fun `a name that is another word, in the turn's language or in another, is no day`() {
        val today = CalendarDate(2026, 12, 22)

        assertEquals(
            listOf(emptySet<Int>(), emptySet(), emptySet(), setOf(3), setOf(3)),
            listOf(
                "Portuguese" to "a nota do Marco",
                "English" to "the photos of Mars and of Mai",
                "German" to "das Foto vom Mars",
                "French" to "les notes de mars",
                "Portuguese" to "o plano de março"
            ).map { (language, said) -> DatePhrases.spokenIn(language).monthsOf(said) }
        )

        assertEquals(
            listOf(null, null),
            listOf(
                "Portuguese" to "a segunda nota",
                "English" to "in version 5. Mai is new"
            ).map { (language, said) -> DatePhrases.spokenIn(language).of(said, today) }
        )
    }

    @Test
    fun `days are read in every language of the app, whatever the turn's, with the phrases that place them`() {
        val today = CalendarDate(2026, 12, 22)

        val said = AppLanguage.entries.flatMap { language ->
            when (language) {
                AppLanguage.SYSTEM -> emptyList()
                AppLanguage.ENGLISH -> listOf("5 January", "Friday", "tomorrow")
                AppLanguage.SPANISH -> listOf("5 de enero", "viernes", "mañana")
            }
        }

        assertEquals(
            ReplyLanguage.entries.associateWith {
                AppLanguage.TRANSLATED.flatMap { listOf("2026-01-05", "2026-12-25", "2026-12-23") }
            },
            ReplyLanguage.entries.associateWith { turn ->
                said.map { DatePhrases.spokenIn(turn.name).whole(it, today)?.iso }
            }
        )
    }

    @Test
    fun `a day beside words that are not read is no day for the tools`() {
        val today = CalendarDate(2026, 12, 22)

        val said = listOf(
            "German" to "letzten Freitag",
            "German" to "Freitag in drei Wochen",
            "German" to "Freitag in 3 Wochen",
            "German" to "3 Wochen nach dem 5. Mai",
            "German" to "zwei Tage vor dem 5. Mai",
            "French" to "3 semaines après le 5 mai",
            "French" to "la veille du 5 mai",
            "Italian" to "venerdì in 3 settimane",
            "Italian" to "3 settimane dopo il 5 maggio",
            "Italian" to "due giorni prima del 5 maggio",
            "German" to "Freitag",
            "German" to "Freitag, 5. Mai",
            "German" to "what I do on Friday"
        )

        assertEquals(
            List(10) { null } + listOf("2026-12-25", "2026-05-05", "2026-12-25"),
            said.map { (language, phrase) -> DatePhrases.spokenIn(language).whole(phrase, today)?.iso }
        )
    }

    @Test
    fun `a count of what is no time is left unread`() {
        val today = CalendarDate(2026, 12, 22)

        assertEquals(
            listOf("§ in 3 notes", "§ §"),
            listOf("Friday in 3 notes", "Friday in 3 weeks").map { DatePhrases.spokenIn(null).unreadOf(it, today) }
        )
    }

    @Test
    fun `the date tool leads with this year's day and says the closer one of another year`() = runTest {
        val said = listOf("March 3", "November 15", "December 28", "January 15, 2026").map { phrase ->
            replyOf(
                DateTool(),
                ToolContext(
                    VAULT,
                    emptyList(),
                    TurnTask("what did I do on $phrase"),
                    null,
                    CalendarDate(2026, 12, 22)
                ),
                "phrase" to phrase
            )
        }

        assertEquals(
            listOf(
                "date \"March 3\": 2026-03-03 (Tuesday). The next one is 2027-03-03 (Wednesday). " +
                    "Today is 2026-12-22 (Tuesday).",
                "date \"November 15\": 2026-11-15 (Sunday). The next one is 2027-11-15 (Monday). " +
                    "Today is 2026-12-22 (Tuesday).",
                "date \"December 28\": 2026-12-28 (Monday). Today is 2026-12-22 (Tuesday).",
                "date \"January 15, 2026\": 2026-01-15 (Thursday). Today is 2026-12-22 (Tuesday)."
            ),
            said
        )
    }
}
