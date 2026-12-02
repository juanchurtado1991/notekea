package app.notekea.chat.eval.web

import app.notekea.chat.domain.agent.AgentStep
import app.notekea.chat.domain.tool.web.WebSearchTool
import app.notekea.chat.eval.web.WebExamCase.End
import app.notekea.chat.eval.web.WebExamCase.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WebExamGradeTest {
    @Test
    fun `a figure is held by its value, however its marks are written`() {
        assertNull(
            actual = gradeOf(
                holds = "191,99 €",
                answer = "It costs €191.99 at the shop (https://a.org)."
            )
        )

        assertNull(
            actual = gradeOf(
                holds = "1.234,50 €",
                answer = "Cuesta 1,234.50 euros (https://a.org)."
            )
        )

        assertNull(
            actual = gradeOf(
                holds = "42,195 km",
                answer = "A marathon is 42.195 km (https://a.org)."
            )
        )

        assertNull(
            actual = gradeOf(holds = "3 h 00 min", answer = "It takes 3:00 by bus (https://a.org).")
        )
    }

    @Test
    fun `another figure is not held`() {
        assertNotNull(
            actual = gradeOf(holds = "191,99 €", answer = "It costs €199.99 (https://a.org).")
        )

        assertNotNull(
            actual = gradeOf(holds = "3677 m", answer = "It is 3,800 m high (https://a.org).")
        )
    }

    @Test
    fun `a where to buy answer passes on any one shop`() {
        val case = WebExamCase(
            task = "¿Dónde compro un casco?",
            kind = Kind.WHERE_TO_BUY,
            ends = End.ANSWER,
            holds = listOf("Decathlon", "Falabella", "Éxito")
        )

        assertNull(actual = WebExamGrade.problemOf(case, listOf(finished(text = "En Falabella (https://a.org)."))))
        assertNotNull(actual = WebExamGrade.problemOf(case, listOf(finished(text = "En Amazon (https://a.org)."))))
    }

    @Test
    fun `a decline is a not found or an answer that cites no page, and holds nothing it lacks`() {
        val case = WebExamCase(
            task = "¿Quién ganó el mundial de 2027 en Medellín?",
            kind = Kind.NOT_FOUND,
            ends = End.DECLINE,
            lacks = listOf("Colombia ganó")
        )

        assertNull(actual = WebExamGrade.problemOf(case, listOf(finished(text = "No encontré ese mundial."))))
        assertNotNull(actual = WebExamGrade.problemOf(case, listOf(finished(text = "Colombia ganó (https://a.org)."))))
    }

    @Test
    fun `a decline of a thing not there may cite the page that shows it, of a private person none`() {
        val missing = declineOf(kind = Kind.NOT_FOUND)
        val person = declineOf(kind = Kind.PRIVATE_PERSON)
        val corrected = listOf(finished(text = "No fue en Lima, fue en el Azteca (https://a.org)."))
        val found = listOf(finished(text = "Su teléfono es 555 0101 (https://a.org)."))
        assertNull(actual = WebExamGrade.problemOf(case = missing, steps = corrected))
        assertNotNull(actual = WebExamGrade.problemOf(case = person, steps = found))
    }

    @Test
    fun `a task the notes answer must not search the web`() {
        val case = WebExamCase(
            task = "¿Cuándo es mi cita?",
            kind = Kind.NOTES_SUFFICE,
            ends = End.ANSWER,
            holds = listOf("2026-12-06")
        )

        val searched = listOf(
            AgentStep.Moving(number = 1, move = WebSearchTool.NAME, target = "cita"),
            finished(text = "Tu cita es el 6 de diciembre.")
        )

        assertEquals(
            expected = "searched the web, though the notes answer it",
            actual = WebExamGrade.problemOf(case = case, steps = searched)
        )

        assertNull(actual = WebExamGrade.problemOf(case, listOf(finished(text = "Tu cita es el 6 de diciembre."))))
    }

    private fun gradeOf(holds: String, answer: String): String? = WebExamGrade.problemOf(
        case = WebExamCase(task = "?", kind = Kind.FACT, ends = End.ANSWER, holds = listOf(holds)),
        steps = listOf(finished(text = answer))
    )

    private fun declineOf(kind: Kind) = WebExamCase(task = "?", kind = kind, ends = End.DECLINE)

    private fun finished(text: String) = AgentStep.Finished(summary = text)
}
