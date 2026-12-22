package app.notekea.chat.domain.tools.app

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The days between two days, said with which day today is and when a day of an earlier year next comes round. */
class DaysToolTest {
    private val context = ToolContext(
        VAULT,
        emptyList(),
        "how many days until Andrés's birthday?",
        null,
        CalendarDate(2026, 11, 11)
    )

    private suspend fun said(from: String, to: String): String = DaysTool()
        .run(
            ToolCall(
                DaysTool.NAME,
                mapOf(
                    "from" to from,
                    "to" to to
                )
            ),
            context
        ).forModel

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
}
