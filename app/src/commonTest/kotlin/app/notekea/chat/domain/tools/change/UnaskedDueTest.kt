package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionField
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.PlannedStep
import app.notekea.core.domain.time.CalendarDate
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A new batch written with no context (2026-12-13): a task added to a note, and again to another a follow-up named,
 * was given today as its due day, which nobody asked for. A day the person names keeps it.
 */
class UnaskedDueTest {
    private val task = PlannedStep(
        kind = ActionKind.ADD_TASK,
        fields = mapOf(
            ActionField.NOTE to "Meetings/1-1",
            ActionField.TEXT to "Ask about the demo video",
            ActionField.DUE to "2026-12-13"
        )
    )

    // "añade a mi nota 1-1: Ask about the demo video", then "ponlo también en la otra", names no day; "add to my 1-1
    // note: ask about the demo video, today please" names one, read as "today".
    @Test
    fun `a due day the request never names is left out, one it names is kept`() {
        assertEquals(
            expected = listOf(null, "2026-12-13"),
            actual = listOf("", "today").map { time ->
                UnaskedDue
                    .of(steps = listOf(task), time = time, today = TODAY)
                    .single()[ActionField.DUE]
            }
        )
    }

    // A due day other than today came from somewhere: a task copied with its date, "on the 15th".
    @Test
    fun `a due day other than today is kept`() {
        val copied = task.copy(fields = task.fields + (ActionField.DUE to "2026-12-20"))

        assertEquals(
            expected = "2026-12-20",
            actual = UnaskedDue
                .of(steps = listOf(copied), time = "", today = TODAY)
                .single()[ActionField.DUE]
        )
    }

    // Practice 10 (2026-12-15): in December, "before march 1" was due nine months ago.
    @Test
    fun `a day long past named without its year is the next one, a late or a written one stands`() {
        // The words of "add a task to call Marta before march 1", and so on, that name its day.
        val requests = listOf(
            "before march 1" to "2026-03-01",
            "before march 1, 2026" to "2026-03-01",
            "it was due november 30" to "2026-11-30",
            "before december 20" to "2026-12-20"
        )

        assertEquals(
            expected = listOf("2027-03-01", "2026-03-01", "2026-11-30", "2026-12-20"),
            actual = requests.map { (request, due) ->
                UnaskedDue
                    .of(
                        steps = listOf(task.copy(fields = task.fields + (ActionField.DUE to due))),
                        time = request,
                        today = TODAY
                    )
                    .single()[ActionField.DUE]
            }
        )
    }

    // Step 9 of the review of 2026-12-19: the month is looked for in the words that name the day, read once with the
    // request, not anywhere in it. "add the March report task for friday" with a day of March written by the model
    // keeps it: the request's day is Friday.
    @Test
    fun `a month the request names apart from its day moves nothing`() {
        val march = task.copy(fields = task.fields + (ActionField.DUE to "2026-03-01"))

        assertEquals(
            expected = listOf("2026-03-01", "2027-03-01"),
            actual = listOf("for friday", "for march 1").map { time ->
                UnaskedDue
                    .of(steps = listOf(march), time = time, today = TODAY)
                    .single()[ActionField.DUE]
            }
        )
    }

    private companion object {
        val TODAY = CalendarDate(year = 2026, month = 12, day = 13)
    }
}
