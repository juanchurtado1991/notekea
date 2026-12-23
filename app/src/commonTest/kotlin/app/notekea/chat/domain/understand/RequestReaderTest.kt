package app.notekea.chat.domain.understand

import app.notekea.chat.data.GhostModelJson
import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.turn.ReadingReply
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** What a request asks for: the model reads each message, and the code keeps only words the person wrote. */
class RequestReaderTest {
    private val engine = FakeLlmEngine()
    private val reader = RequestReader(engine, GhostModelJson())

    private suspend fun webOf(task: String, copied: String): String? {
        engine.reply = { ReadingReply.of(web = copied) }
        return reader.of(TurnTask(task))?.web
    }

    // Spaces and line breaks are tokens too: one a character, at worst.
    @Test
    fun `a reply that fills every field, a line each, is read whole`() = runTest {
        val words = "busca en internet y guarda en la nota de cocina de mi abuela"

        val reply = listOf("web", "short", "place", "when")
            .joinToString(",\n") { "  \"$it\": \"$words\"" }

        val days = List(3) { "    \"${DayCode.LONGEST}\"" }.joinToString(",\n")

        engine.cutsReplies = true
        engine.tokensOf = { it.length }

        engine.reply = {
            "{\n  \"changes\": [\n    \"finish_task\",\n    \"new_note\",\n    \"move\",\n    \"tag\"\n  ],\n$reply,\n  \"days\": [\n$days\n  ],\n  \"language\": \"Brazilian Portuguese\"\n}"
        }

        assertEquals(
            Asked(
                words,
                setOf(
                    AskedChange.NEW_NOTE,
                    AskedChange.FINISH_TASK,
                    AskedChange.TAG,
                    AskedChange.MOVE
                ),
                words,
                words,
                place = words,
                days = listOf(DayCode.LONGEST),
                language = "Brazilian Portuguese"
            ),
            reader.of(TurnTask(words))
        )
    }

    // Held-out case 10: the words that ask must be the person's own. The review of 2026-12-12: not the chat's
    // question back, and typed without their accents they are theirs still.
    @Test
    fun `words the person did not write ask for nothing`() = runTest {
        val said = listOf(
            webOf("a q hora abre el castillo de sintra?", "search the web"),
            webOf(
                "horario del castillo\n\nAsked back: ¿Lo busco en internet?\nThe person answers: en mis notas",
                "busco en internet"
            ),
            webOf("buscalo en internet: el castillo", "búscalo  en Internet"),
            webOf("schau im Internet nach", "schau im Internet nach"),
            // Fresh web 4 (2026-12-16): the copy slipped in its last word, and the web was never searched.
            webOf("look up the hours in lisbon", "look up the hours in lis본"),
            webOf("look up the hours in lisbon", "search 본")
        )

        assertEquals(
            listOf(
                "",
                "",
                "buscalo en internet",
                "schau im internet nach",
                "look up the hours in",
                ""
            ),
            said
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
            reader.of(TurnTask(request).goingOn(next))?.let {
                it.web to it.writes
            }
        }

        assertEquals(
            listOf(
                "search" to Writes.IN_A_NOTE,
                "research" to Writes.NEW_NOTE,
                "search" to Writes.NOTHING
            ),
            read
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
            TurnTask("dime en una frase qué es Dune"),
            TurnTask("dime en una frase qué es Dune").goingOn("y quién lo escribió?")
        ).map { reader.of(it)?.short }

        assertEquals(
            listOf("en una frase", ""),
            said
        )
    }

    // Suite3 27: a follow-up that names no week of its own asks for every task, and the task added keeps its day.
    @Test
    fun `the time is the newest message's, and the request's when any message names one`() = runTest {
        engine.reply = { messages ->
            val time = if ("week" in messages.last().text) "next week" else ""
            ReadingReply.of(time = time)
        }

        val said = listOf(
            TurnTask("what's due next week?"),
            TurnTask("what's due next week?").goingOn("y las demás?"),
            TurnTask("q tareas tengo pendientes?")
        ).map { task ->
            reader.of(task)?.let {
                it.time to it.isTimed
            }
        }

        assertEquals(
            listOf("next week" to true, "" to true, "" to false),
            said
        )
    }

    @Test
    fun `the days of every message are kept as codes, and only for words the person wrote`() = runTest {
        engine.reply = { messages ->
            val said = messages.last().text

            when {
                "übermorgen" in said -> ReadingReply.of(time = "auf übermorgen", days = listOf("+2d", "übermorgen"))
                "maio" in said -> ReadingReply.of(time = "em maio", days = listOf("--05"))
                else -> ReadingReply.of(time = "tomorrow", days = listOf("+1d"))
            }
        }

        val read = listOf(
            TurnTask("o que tenho em maio?").goingOn("verschieb es auf übermorgen"),
            TurnTask("add milk to my list")
        ).map { reader.of(it)?.days }

        assertEquals(
            listOf(listOf("+2d", "--05"), emptyList()),
            read
        )
    }

    @Test
    fun `the reply's language is the newest message's, or the one before's when it does not tell`() = runTest {
        engine.reply = { messages ->
            val said = messages.last().text

            val language = when {
                "inglés" in said -> "English"
                "Rezepte" in said -> "German"
                "uvas" in said -> "the language of the notes"
                else -> ""
            }

            ReadingReply.of(language = language)
        }

        val read = listOf(
            TurnTask("welche Rezepte habe ich?"),
            TurnTask("welche Rezepte habe ich?").goingOn("ok"),
            TurnTask("welche Rezepte habe ich?").goingOn("en inglés"),
            TurnTask("uvas"),
            TurnTask("ok")
        ).map { reader.of(it)?.language }

        assertEquals(
            listOf("German", "German", "English", "", ""),
            read
        )
    }

    @Test
    fun `a reply that is no reading says nothing`() = runTest {
        engine.reply = { "Sure!" }
        assertNull(reader.of(TurnTask("what's due this week?")))
    }

    // The review of 2026-12-16: what a message before asked and was never done was refused as asked by no one.
    @Test
    fun `what the messages before asked done is kept apart from the newest's`() = runTest {
        engine.reply = { messages ->
            val isTag = "tag" in messages.last().text
            ReadingReply.of(if (isTag) AskedChange.TAG else AskedChange.ADD_TASK)
        }

        val read = reader.of(TurnTask("add pack to Trip").goingOn("and tag it travel"))

        val step = ActionStep(ActionKind.ADD_TASK)

        assertEquals(
            listOf(
                setOf(AskedChange.TAG),
                setOf(AskedChange.ADD_TASK),
                emptySet()
            ),
            listOf(
                read?.changes,
                read?.earlier,
                read?.after(listOf(step))?.earlier
            )
        )
    }
}
