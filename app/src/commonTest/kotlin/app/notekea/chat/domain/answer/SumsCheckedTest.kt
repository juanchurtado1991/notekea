package app.notekea.chat.domain.answer

import app.notekea.chat.domain.finish.AgentFinalAnswer
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** The sums an answer writes out, done again only where they are sums, on every answer the chat gives. */
class SumsCheckedTest {
    // The code review of 2026-12-01: the sum's end of a longer expression, and a range, were done again as sums.
    @Test
    fun `only a whole sum is done again, never the end of a product or a range`() {
        assertEquals(
            listOf(
                "2 × 3 + 4 = 10",
                "2 * 3 + 4 = 10",
                "Chapters 3-5 = 3 chapters to read.",
                "Spent 120 - 20 = 100."
            ),
            listOf(
                "2 × 3 + 4 = 10",
                "2 * 3 + 4 = 10",
                "Chapters 3-5 = 3 chapters to read.",
                "Spent 120 - 20 = 90."
            ).map { SumsChecked.corrected(it) }
        )
    }

    // Review 2026-12-11: a decimal with three digits after the point was read as thousands and "corrected".
    @Test
    fun `a decimal with three digits is no thousands when the sum reads it as a decimal`() {
        assertEquals(
            listOf(
                "Flour: 1.250 + 0.750 = 2 kg",
                "0.5 + 0.250 = 0.75",
                "1.250 + 0.750 = 2",
                "4,500 + 300 = 4800"
            ),
            listOf(
                "Flour: 1.250 + 0.750 = 2 kg",
                "0.5 + 0.250 = 0.75",
                "1.250 + 0.750 = 3",
                "4,500 + 300 = 5,000"
            ).map { SumsChecked.corrected(it) }
        )
    }

    // The code review of 2026-12-01: only an answer stopped by the person had its sums done again.
    @Test
    fun `an answer the loop writes has its sums done again`() = runTest {
        val engine = FakeLlmEngine()

        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith("Say how much")
            if (isQuestion) "{\"holds\": \"all\"}" else "The budget is 4500 + 300 = 5000 dollars."
        }

        val answer = AgentFinalAnswer(llmEngine = engine).written(
            TurnTask("what is the budget?"),
            foundOf("read Budget:\nRent 4500, insurance 300."),
            "",
            emptyList(),
            {}
        )

        assertEquals("The budget is 4500 + 300 = 4800 dollars.", answer.text)
    }

    @Test
    fun `a time or a length of two units is no plain number to do again`() {
        val right = listOf(
            "Leave at 9:30 + 2 = 11:30.",
            "1 h 30 + 45 = 2 h 15",
            "45 + 30 = 1 h 15",
            "10:00 - 1 = 9:00"
        )

        assertEquals(
            right + "20 + 25 = 45 min",
            (right + "20 + 25 = 50 min").map { SumsChecked.corrected(it) }
        )
    }

    // "2 horas 15 + 45 = 3 horas" was corrected into 60 horas: only h, hr and hrs were known as units.
    @Test
    fun `a quantity of two units keeps its sum, whatever the language`() {
        val right = listOf(
            "Son 2 horas 15 + 45 = 3 horas.",
            "2 hours and 15 + 45 = 3 hours",
            "1 Stunde 30 + 45 = 2 Stunden 15",
            "2 часа 15 + 45 = 3 часа",
            "2 Stunden 15 + 45 = 180 Minuten",
            "45 + 30 = 1 hora y 15",
            "1 Stunde 15 (45 + 30)"
        )

        assertEquals(
            right + "In 2 Räumen 12 + 5 = 17 Stühle" + "4500 + 300 = 4800 Euro",
            (right + "In 2 Räumen 12 + 5 = 18 Stühle" + "4500 + 300 = 5000 Euro").map { SumsChecked.corrected(it) }
        )
    }

    // Any word after the result let it off when the sum was a whole number of times it: "= 480 euros" stayed so. Hours
    // alone are told from euros by no shape, so theirs is done again too.
    @Test
    fun `a word after the result alone excuses no wrong sum, whatever the language`() {
        assertEquals(
            listOf("4,500 + 300 = 4800 euros", "1200 + 800 = 2000 en total", "40 + 20 = 60冊", "90 + 30 = 120 Stunden"),
            listOf("4,500 + 300 = 480 euros", "1200 + 800 = 200 en total", "40 + 20 = 6冊", "90 + 30 = 2 Stunden")
                .map { SumsChecked.corrected(it) }
        )
    }

    // Any figure with a word before the result let its sum off: "Los 2 libros suman 45 (20 + 15)" stayed 45.
    @Test
    fun `a result before its sum is done again beside another figure, and kept as the end of two units`() {
        assertEquals(
            listOf("Los 2 libros suman 35 (20 + 15)", "Die 3 Bücher kosten 42 (30 + 12)", "2 h 05 (95 + 30)"),
            listOf("Los 2 libros suman 45 (20 + 15)", "Die 3 Bücher kosten 40 (30 + 12)", "2 h 05 (95 + 30)")
                .map { SumsChecked.corrected(it) }
        )
    }

    @Test
    fun `the total of a sum is given when it is right and whole`() {
        assertEquals(
            listOf(listOf("770"), listOf("1.250"), listOf("35"), emptyList(), emptyList()),
            listOf(
                "450 + 320 = 770",
                "1.000 + 250 = 1.250",
                "35 (20 + 15)",
                "450 + 320 = 780",
                "2 × 10 + 5 = 15"
            ).map { SumsChecked.totalsIn(it) }
        )
    }

    @Test
    fun `a sum beside another figure of its sentence is done again`() {
        assertEquals(
            listOf(
                "3 + 4 = 7 and 5 + 6 = 11",
                "10 + 5 = 15 for 2 people",
                "Tienes 12 + 5 = 17 en 2 notas",
                "8 hrs 30 + 20 = 8 hrs 50"
            ),
            listOf(
                "3 + 4 = 8 and 5 + 6 = 12",
                "10 + 5 = 16 for 2 people",
                "Tienes 12 + 5 = 18 en 2 notas",
                "8 hrs 30 + 20 = 8 hrs 50"
            ).map { SumsChecked.corrected(it) }
        )
    }
}
