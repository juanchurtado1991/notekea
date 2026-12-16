package app.notekea.chat.domain.loop.route

import app.notekea.chat.domain.plan.PastedText
import app.notekea.chat.domain.tool.words.SaidWords
import app.notekea.chat.domain.tool.words.WordsQuestions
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
        return PastedText.of(request = DictatedText(words = words).of(task = task))
    }

    @Test
    fun `what a request dictates after a colon is its note's text, as the person said it`() =
        runTest {
            val long = "el dentista me dijo q vuelva en marzo y que use hilo"

            assertEquals(
                expected = listOf(long, "Oma ruft an", null, null, null, null, null),
                actual = listOf(
                    // Only the first words of a long text are copied.
                    givenBy(task = "anota esto: $long", copied = "el dentista me dijo q vuelva"),
                    givenBy(task = "notiere: Oma ruft an", copied = "Oma ruft an"),
                    givenBy(task = "crea una nota llamada Reunión: martes", copied = ""),
                    givenBy(task = "Reunión: martes", copied = "Reunión: martes"),
                    givenBy(
                        task = "make a note of Monday's decisions",
                        copied = "Monday's decisions"
                    ),
                    givenBy(
                        task = "note that the gym opens at 7:30",
                        copied = "the gym opens at 7:30"
                    ),
                    // The web's offer taken is the app's own sentence.
                    givenBy(task = "Busca en internet: los vuelos", copied = "los vuelos")
                )
            )
        }
}
