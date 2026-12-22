package app.notekea.chat.domain.understand

import app.notekea.chat.domain.model.SaidWords
import app.notekea.chat.domain.model.WordsQuestions
import app.notekea.chat.domain.writing.PastedText
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 3 (batches 13 to 17, 2026-12-12): "anota esto: el dentista me dijo q vuelva en marzo…" had no way to its
 * note: create_note took no text from one line, and write_note had nothing to write it from.
 */
class DictatedTextTest {
    // The text [task]'s note is given when the model copies [copied] as the words it dictates.
    private suspend fun givenBy(task: String, copied: String): String? {
        val words = SaidWords(WordsQuestions.DICTATED to listOf(copied))
        return PastedText.of(DictatedText(words = words).of(task))
    }

    @Test
    fun `what a request dictates after a colon is its note's text, as the person said it`() = runTest {
        val long = "el dentista me dijo q vuelva en marzo y que use hilo"

        assertEquals(
            listOf(long, "Oma ruft an", null, null, null, null, null),
            listOf(
                // Only the first words of a long text are copied.
                givenBy("anota esto: $long", "el dentista me dijo q vuelva"),
                givenBy("notiere: Oma ruft an", "Oma ruft an"),
                givenBy("crea una nota llamada Reunión: martes", ""),
                givenBy("Reunión: martes", "Reunión: martes"),
                givenBy(
                    "make a note of Monday's decisions",
                    "Monday's decisions"
                ),
                givenBy(
                    "note that the gym opens at 7:30",
                    "the gym opens at 7:30"
                ),
                // The web's offer taken is the app's own sentence.
                givenBy("Busca en internet: los vuelos", "los vuelos")
            )
        )
    }
}
