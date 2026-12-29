package app.notekea.chat.domain.understand

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestion
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.model.WordsReader
import app.notekea.chat.domain.turn.TurnTask
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Dictated text ("anota esto: …") has a way to its note. */
class DictatedTextTest {
    // The text [task]'s note is given when the model copies [copied] as the words it dictates.
    private suspend fun givenBy(task: TurnTask, copied: String): String? {
        val words = SaidWords(WordsQuestions.DICTATED to listOf(copied))
        return DictatedText(words = words).of(task).given
    }

    // The review of 2026-12-28: "que sea corta" under the request was the whole note.
    @Test
    fun `the lines that say how to write are no text of the note, and the others are kept as written`() = runTest {
        suspend fun givenOf(said: String, how: String?): String? {
            val words = object : WordsReader {
                override suspend fun of(question: WordsQuestion, text: String): Map<String, String?>? =
                    how?.let { mapOf("how" to it) }
            }

            return DictatedText(words).of(TurnTask(said)).given
        }

        assertEquals(
            listOf(null, "Milch\n\nEier", "Pan\nLeche", "corta"),
            listOf(
                givenOf("crea una nota sobre gatos\nque sea corta", "que sea corta"),
                givenOf("Neue Notiz\nMilch\n\nEier\nkurz bitte", "kurz bitte"),
                givenOf("nueva nota Compra\nPan\nLeche", ""),
                givenOf("crea la nota Ideas\ncorta", null)
            )
        )
    }

    // The review of 2026-12-29: a line was left out when what says how to write only held its words.
    @Test
    fun `a line whose words are also said of how to write, and one of the file sent, are kept`() = runTest {
        suspend fun givenOf(said: String, how: String, file: String? = null): String? =
            DictatedText(SaidWords(WordsQuestions.HOW_WRITTEN to listOf(how))).of(TurnTask(said, file)).given

        assertEquals(
            listOf("Vuelo a las 9\nPersonal", "Compras\nLeche", "it\nten\nkeep it under ten lines"),
            listOf(
                givenOf(
                    "crea la nota Viaje\nVuelo a las 9\nPersonal\nponla en la carpeta Personal",
                    "ponla en la carpeta Personal"
                ),
                givenOf("nota nueva\nCompras\nLeche\nguárdala en Compras", "guárdala en Compras"),
                givenOf(
                    "write a note\nkeep it under ten lines",
                    "keep it under ten lines",
                    "it\nten\nkeep it under ten lines"
                )
            )
        )
    }

    @Test
    fun `what a request dictates after a colon is its note's text, as the person said it`() = runTest {
        val long = "el dentista me dijo q vuelva en marzo y que use hilo"

        assertEquals(
            listOf(long, "Oma ruft an", null, null, null, null, null),
            listOf(
                // Only the first words of a long text are copied.
                givenBy(TurnTask("anota esto: $long"), "el dentista me dijo q vuelva"),
                givenBy(TurnTask("notiere: Oma ruft an"), "Oma ruft an"),
                givenBy(TurnTask("crea una nota llamada Reunión: martes"), ""),
                givenBy(TurnTask("Reunión: martes"), "Reunión: martes"),
                givenBy(
                    TurnTask("make a note of Monday's decisions"),
                    "Monday's decisions"
                ),
                givenBy(
                    TurnTask("note that the gym opens at 7:30"),
                    "the gym opens at 7:30"
                ),
                // The web's offer taken is the app's own sentence.
                givenBy(TurnTask("los vuelos").searched(), "los vuelos")
            )
        )
    }
}
