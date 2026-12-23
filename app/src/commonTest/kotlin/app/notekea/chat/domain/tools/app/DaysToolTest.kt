package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.tools.replyOf
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The days between two days, said with which day today is and when a day of an earlier year next comes round. */
class DaysToolTest {
    private fun contextOn(today: CalendarDate) = ToolContext(
        VAULT,
        emptyList(),
        TurnTask("how many days until Andrés's birthday?"),
        null,
        today
    )

    private suspend fun said(
        from: String,
        to: String,
        today: CalendarDate = CalendarDate(2026, 11, 11)
    ): String = replyOf(
        DaysTool(),
        contextOn(today),
        "from" to from,
        "to" to to
    )

    // Dev, 2026-11-25: "days until the ledger cutover" was answered "the notes do not hold today's date".
    @Test
    fun `the days are said with today`() = runTest {
        assertEquals(
            "days: 76 days from 2026-11-11 (Wednesday) to 2027-01-26 (Tuesday). Today is 2026-11-11 " +
                "(Wednesday).",
            said("today", "2027-01-26")
        )
    }

    // Dev, 2026-11-25: a birthday written with its year of birth was counted from that year.
    @Test
    fun `a day of an earlier year says when it next comes round, this year or the next`() = runTest {
        assertEquals(
            listOf(
                "1983-11-25 comes round again on 2026-11-25 (Wednesday), in 14 days.",
                "1990-03-02 comes round again on 2027-03-02 (Tuesday), in 111 days."
            ),
            listOf("1983-11-25", "1990-03-02").map {
                said(from = "today", to = it).substringAfter("(Wednesday). ")
            }
        )
    }

    @Test
    fun `days until a day with no year count to the next one, and say the last one`() = runTest {
        assertEquals(
            "days: 24 days from 2026-12-22 (Tuesday) to 2027-01-15 (Friday). Today is 2026-12-22 (Tuesday). " +
                "The last one, 2026-01-15, was 341 days ago.",
            said("today", "01-15", WINTER)
        )
    }

    @Test
    fun `days since a day with no year count from the last one`() = runTest {
        assertEquals(
            listOf(
                "days: 294 days from 2026-03-03 (Tuesday) to 2026-12-22 (Tuesday)",
                "days: 8 days from 2026-12-28 (Monday) to 2027-01-05 (Tuesday)",
                "days: 5 days from 2027-01-15 (Friday) to 2027-01-20 (Wednesday)"
            ),
            listOf(
                said("03-03", "today", WINTER),
                said("12-28", "today", CalendarDate(2027, 1, 5)),
                said("01-15", "01-20", WINTER)
            ).map { it.substringBefore(". Today") }
        )
    }

    // The review of 2026-12-22: in January, "since July 1" counted to the July to come, -172 days.
    @Test
    fun `days since a day with no year still to come this year count from last year's`() = runTest {
        assertEquals(
            listOf(
                "days: 193 days from 2026-07-01 (Wednesday) to 2027-01-10 (Sunday)",
                "days: 313 days from 2026-03-03 (Tuesday) to 2027-01-10 (Sunday)"
            ),
            listOf("07-01", "03-03").map {
                said(it, "today", CalendarDate(2027, 1, 10)).substringBefore(". Today")
            }
        )
    }

    @Test
    fun `days until a day with no year not long past say when it comes round again`() = runTest {
        assertEquals(
            " 2026-06-25 comes round again on 2027-06-25 (Friday), in 185 days.",
            said("today", "06-25", WINTER).substringAfter("Today is 2026-12-22 (Tuesday).")
        )
    }

    @Test
    fun `a 29 February in a year with none is counted to the next one and from the last one`() = runTest {
        assertEquals(
            listOf(
                "days: 434 days from 2026-12-22 (Tuesday) to 2028-02-29 (Tuesday). Today is 2026-12-22 (Tuesday). " +
                    "The last one, 2024-02-29, was 1027 days ago.",
                "days: 1027 days from 2024-02-29 (Thursday) to 2026-12-22 (Tuesday)"
            ),
            listOf(said("today", "02-29", WINTER), said("02-29", "today", WINTER).substringBefore(". Today"))
        )
    }

    @Test
    fun `a month is no day to count to, and its first and last are told`() = runTest {
        assertEquals(
            "days: --01 is 2027-01-01 (Friday) to 2027-01-31 (Sunday): give the one day the task means.",
            said("today", "--01", WINTER)
        )
    }

    private companion object {
        val WINTER = CalendarDate(2026, 12, 22)
    }
}
