package app.notekea.chat.eval.web

import app.notekea.chat.eval.web.WebExamCase.End
import app.notekea.chat.eval.web.WebExamCase.Kind
import app.notekea.feature.chat.domain.tools.web.WebSearchTool
import app.notekea.feature.chat.domain.turn.AgentStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WebExamGradeTest {
    @Test
    fun `a figure is held by its value, however its marks are written`() {
        assertNull(
            gradeOf(
                "191,99 €",
                "It costs €191.99 at the shop (https://a.org)."
            )
        )

        assertNull(
            gradeOf(
                "1.234,50 €",
                "Cuesta 1,234.50 euros (https://a.org)."
            )
        )

        assertNull(
            gradeOf(
                "42,195 km",
                "A marathon is 42.195 km (https://a.org)."
            )
        )

        assertNull(
            gradeOf("3 h 00 min", "It takes 3:00 by bus (https://a.org).")
        )
    }

    @Test
    fun `another figure is not held`() {
        assertNotNull(
            gradeOf("191,99 €", "It costs €199.99 (https://a.org).")
        )

        assertNotNull(
            gradeOf("3677 m", "It is 3,800 m high (https://a.org).")
        )
    }

    @Test
    fun `a where to buy answer passes on any one shop`() {
        val case = WebExamCase(
            "¿Dónde compro un casco?",
            Kind.WHERE_TO_BUY,
            End.ANSWER,
            listOf("Decathlon", "Falabella", "Éxito")
        )

        assertNull(WebExamGrade.problemOf(case, listOf(finished("En Falabella (https://a.org)."))))
        assertNotNull(WebExamGrade.problemOf(case, listOf(finished("En Amazon (https://a.org)."))))
    }

    @Test
    fun `a decline is a not found or an answer that cites no page, and holds nothing it lacks`() {
        val case = WebExamCase(
            "¿Quién ganó el mundial de 2027 en Medellín?",
            Kind.NOT_FOUND,
            End.DECLINE,
            lacks = listOf("Colombia ganó")
        )

        assertNull(WebExamGrade.problemOf(case, listOf(finished("No encontré ese mundial."))))
        assertNotNull(WebExamGrade.problemOf(case, listOf(finished("Colombia ganó (https://a.org)."))))
    }

    @Test
    fun `a decline of a thing not there may cite the page that shows it, of a private person none`() {
        val missing = declineOf(Kind.NOT_FOUND)
        val person = declineOf(Kind.PRIVATE_PERSON)
        val corrected = listOf(finished("No fue en Lima, fue en el Azteca (https://a.org)."))
        val found = listOf(finished("Su teléfono es 555 0101 (https://a.org)."))
        assertNull(WebExamGrade.problemOf(missing, corrected))
        assertNotNull(WebExamGrade.problemOf(person, found))
    }

    @Test
    fun `a task the notes answer must not search the web`() {
        val case = WebExamCase(
            "¿Cuándo es mi cita?",
            Kind.NOTES_SUFFICE,
            End.ANSWER,
            listOf("2026-12-06")
        )

        val searched = listOf(
            AgentStep.Moving(1, WebSearchTool.NAME, "cita"),
            finished("Tu cita es el 6 de diciembre.")
        )

        assertEquals(
            "searched the web, though the notes answer it",
            WebExamGrade.problemOf(case, searched)
        )

        assertNull(WebExamGrade.problemOf(case, listOf(finished("Tu cita es el 6 de diciembre."))))
    }

    private fun gradeOf(holds: String, answer: String): String? = WebExamGrade.problemOf(
        WebExamCase("?", Kind.FACT, End.ANSWER, listOf(holds)),
        listOf(finished(answer))
    )

    private fun declineOf(kind: Kind) = WebExamCase("?", kind, End.DECLINE)

    private fun finished(text: String) = AgentStep.Finished(text)
}
