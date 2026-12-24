package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.understand.Asked
import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A task added gets no due day unless the person names one. */
class UnaskedDueTest {
    private val task = PlannedStep(
        ActionKind.ADD_TASK,
        mapOf(
            ActionField.NOTE to "Meetings/1-1",
            ActionField.TEXT to "Ask about the demo video",
            ActionField.DUE to "2026-12-13"
        )
    )

    // The due day the task gets when [due] is written, asked by [request] with the time read in it and its [days].
    private suspend fun dueOf(
        due: String,
        time: String,
        days: List<String> = emptyList(),
        request: String = "add the task to my 1-1 note",
        given: String = ""
    ): String? {
        val context = ToolContext(
            VAULT,
            emptyList(),
            TurnTask(request),
            null,
            TODAY,
            reading = Asked("", emptySet(), time = time, days = days),
            words = SaidWords(WordsQuestions.WHEN to listOf(given))
        )

        val step = task.copy(fields = task.fields + (ActionField.DUE to due))
        return UnaskedDue.of(step, context)[ActionField.DUE]
    }

    // "añade a mi nota 1-1: Ask about the demo video", then "ponlo también en la otra", names no day; "add to my 1-1
    // note: ask about the demo video, today please" names one, read as "today".
    @Test
    fun `a due day the request never names is left out, one it names is kept`() = runTest {
        assertEquals(
            listOf(null, "2026-12-13"),
            listOf(dueOf(TODAY.iso, time = ""), dueOf(TODAY.iso, time = "today", days = listOf("today")))
        )
    }

    // "take note of this:\npagar la luz hoy": the day is in the text given, not in what is asked.
    @Test
    fun `a day named in the text the request gives is kept, a text with none names none`() = runTest {
        val dues = listOf("hoy", "").map { given ->
            dueOf(TODAY.iso, time = "", request = "take note of this:\npagar la luz $given", given = given)
        }

        assertEquals(listOf("2026-12-13", null), dues)
    }

    // A due day other than today came from somewhere: a task copied with its date, "on the 15th".
    @Test
    fun `a due day other than today is kept`() = runTest {
        assertEquals("2026-12-20", dueOf("2026-12-20", time = ""))
    }

    // Practice 10 (2026-12-15): in December, "before march 1" was due nine months ago.
    @Test
    fun `a day long past named without its year is the next one, a late or a written one stands`() = runTest {
        // The day of "add a task to call Marta before march 1", and so on.
        val requests = listOf(
            "03-01" to "2026-03-01",
            "2026-03-01" to "2026-03-01",
            "11-30" to "2026-11-30",
            "12-20" to "2026-12-20"
        )

        assertEquals(
            listOf("2027-03-01", "2026-03-01", "2026-11-30", "2026-12-20"),
            requests.map { (code, due) -> dueOf(due, time = "before then", days = listOf(code)) }
        )
    }

    // Step 9 of the review of 2026-12-19: the month is looked for in the words that name the day, read once with the
    // request, not anywhere in it. "add the March report task for friday" with a day of March written by the model
    // keeps it: the request's day is Friday.
    @Test
    fun `a month the request names apart from its day moves nothing`() = runTest {
        assertEquals(
            listOf("2026-03-01", "2027-03-01"),
            listOf("fri", "03-01").map { code -> dueOf("2026-03-01", time = "friday", days = listOf(code)) }
        )
    }

    private companion object {
        val TODAY = CalendarDate(2026, 12, 13)
    }
}
