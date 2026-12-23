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

    @Test
    fun `a line under a new note's request that goes on with it is not the note's text`() = runTest {
        val unread = object : WordsReader {
            override suspend fun of(question: WordsQuestion, text: String): Map<String, String>? = null
        }

        suspend fun givenOf(said: String, words: WordsReader = SaidWords()): String? =
            DictatedText(words).requestOf(TurnTask(said)).given

        val asked = "create a note Trip\nwith a table of prices"

        assertEquals(
            listOf(null, "with a table of prices", "milk", "milk", "milk\neggs"),
            listOf(
                givenOf(asked),
                givenOf(asked, unread),
                givenOf("a note Shopping\nmilk", SaidWords(WordsQuestions.DICTATED to listOf("milk"))),
                givenOf("a note Shopping:\nmilk"),
                givenOf("a note Shopping\nmilk\neggs")
            )
        )
    }
}
