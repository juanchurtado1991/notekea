package app.notekea.chat.domain.understand

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a request asks for: the model reads each message, and the code keeps only words the person wrote. */
class RequestReaderTest {
    private val engine = FakeLlmEngine()
    private val reader = RequestReader(llmEngine = engine, modelJson = GhostModelJson())

    private suspend fun webOf(task: String, copied: String): String? {
        engine.reply = { ReadingReply.of(web = copied) }
        return reader.of(task = task)?.web
    }

    // Spaces and line breaks are tokens too: one a character, at worst.
    @Test
    fun `a reply that fills every field, a line each, is read whole`() = runTest {
        val words = "busca en internet y guarda en la nota de cocina de mi abuela"

        val reply = listOf("web", "short", "place", "when")
            .joinToString(separator = ",\n") { "  \"$it\": \"$words\"" }

        engine.cutsReplies = true
        engine.tokensOf = { it.length }

        engine.reply = {
            "{\n  \"changes\": [\n    \"finish_task\",\n    \"new_note\",\n    \"move\",\n    \"tag\"\n  ],\n$reply\n}"
        }

        assertEquals(
            expected = Asked(
                web = words,
                changes = setOf(
                    AskedChange.NEW_NOTE,
                    AskedChange.FINISH_TASK,
                    AskedChange.TAG,
                    AskedChange.MOVE
                ),
                short = words,
                time = words,
                place = words
            ),
            actual = reader.of(task = words)
        )
    }

    // Held-out case 10: the words that ask must be the person's own. The review of 2026-12-12: not the chat's
    // question back, and typed without their accents they are theirs still.
    @Test
    fun `words the person did not write ask for nothing`() = runTest {
        val said = listOf(
            webOf(task = "a q hora abre el castillo de sintra?", copied = "search the web"),
            webOf(
                task = "horario del castillo\n\nAsked back: ¿Lo busco en internet?\nThe person answers: en mis notas",
                copied = "busco en internet"
            ),
            webOf(task = "buscalo en internet: el castillo", copied = "búscalo  en Internet"),
            webOf(task = "schau im Internet nach", copied = "schau im Internet nach"),
            // Fresh web 4 (2026-12-16): the copy slipped in its last word, and the web was never searched.
            webOf(task = "look up the hours in lisbon", copied = "look up the hours in lis본"),
            webOf(task = "look up the hours in lisbon", copied = "search 본")
        )

        assertEquals(
            expected = listOf(
                "",
                "",
                "buscalo en internet",
                "schau im internet nach",
                "look up the hours in",
                ""
            ),
            actual = said
        )
    }

    // The first batch's web 1 (2026-12-16): a change asked in the next message was read as the search before it.
    @Test
    fun `what the newest message leaves unsaid is taken from the one before`() = runTest {
        engine.reply = { messages ->
            val said = messages.last().text

            when {
                "add that" in said -> ReadingReply.of(AskedChange.ADD_TEXT)
                "note" in said -> ReadingReply.of(AskedChange.NEW_NOTE, web = "research")
                "search" in said -> ReadingReply.of(web = "search")
                else -> ReadingReply.of()
            }
        }

        val read = listOf(
            "search how long seeds take" to "add that to my garden plan",
            "research pomodoro and make me a note" to "in spanish please",
            "search for good laptops" to "only the cheap ones"
        ).map { (request, next) ->
            reader.of(task = "$request${PastedText.GOES_ON}$next")?.let {
                it.web to it.writes
            }
        }

        assertEquals(
            expected = listOf(
                "search" to Writes.IN_A_NOTE,
                "research" to Writes.NEW_NOTE,
                "search" to Writes.NOTHING
            ),
            actual = read
        )
    }

    // A length the message before asked was of its own answer.
    @Test
    fun `how short an answer is asked is the newest message's alone`() = runTest {
        engine.reply = { messages ->
            val short = if ("frase" in messages.last().text) "en una frase" else ""
            ReadingReply.of(short = short)
        }

        val said = listOf(
            "dime en una frase qué es Dune",
            "dime en una frase qué es Dune${PastedText.GOES_ON}y quién lo escribió?"
        ).map { reader.of(task = it)?.short }

        assertEquals(
            expected = listOf("en una frase", ""),
            actual = said
        )
    }

    // Suite3 27: a follow-up that names no week of its own asks for every task, and the task added keeps its day.
    @Test
    fun `the time is the newest message's, and the request's when any message names one`() =
        runTest {
            engine.reply = { messages ->
                val time = if ("week" in messages.last().text) "next week" else ""
                ReadingReply.of(time = time)
            }

            val said = listOf(
                "what's due next week?",
                "what's due next week?${PastedText.GOES_ON}y las demás?",
                "q tareas tengo pendientes?"
            ).map { task ->
                reader.of(task = task)?.let {
                    it.time to it.isTimed
                }
            }

            assertEquals(
                expected = listOf("next week" to true, "" to true, "" to false),
                actual = said
            )
        }

    @Test
    fun `a reply that is no reading says nothing`() = runTest {
        engine.reply = { "Sure!" }
        assertNull(actual = reader.of(task = "what's due this week?"))
    }

    // The review of 2026-12-16: what a message before asked and was never done was refused as asked by no one.
    @Test
    fun `what the messages before asked done is kept apart from the newest's`() = runTest {
        engine.reply = { messages ->
            val isTag = "tag" in messages.last().text
            ReadingReply.of(if (isTag) AskedChange.TAG else AskedChange.ADD_TASK)
        }

        val read = reader.of(task = "add pack to Trip${PastedText.GOES_ON}and tag it travel")

        val step = ActionStep(kind = ActionKind.ADD_TASK)

        assertEquals(
            expected = listOf(
                setOf(AskedChange.TAG),
                setOf(AskedChange.ADD_TASK),
                emptySet()
            ),
            actual = listOf(
                read?.changes,
                read?.earlier,
                read?.after(done = listOf(step))?.earlier
            )
        )
    }
}
