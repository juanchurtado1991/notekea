package app.notekea.chat.domain.finish

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What the answer is written from (the bug hunt of 2026-11-17, L7): every entry that began with "(" was dropped,
 * also what the budget kept aside of the dropped results and a result shown again, so the answer had nothing.
 */
class FinalAnswerTest {
    private val engine = FakeLlmEngine()
    private val finalAnswer = AgentFinalAnswer(llmEngine = engine)

    @Test
    fun `what the budget kept aside and a result shown again are answered from, the loop's own lines are not`() =
        runTest {
            engine.reply = { "The rent is 950 euros." }

            val kept = ContextBudget.RECALLED + "From step 1, read Lease:\nThe rent is 950 euros."
            val again = AgentFinalAnswer.SHOWN_AGAIN + "read Lease:\nThe rent is 950 euros."
            val above = "(read Lease again: its result is above.)"

            val answers = listOf(kept, again, above).map {
                finalAnswer.written(
                    task = "how much is the rent?",
                    found = foundOf(it),
                    summary = SUMMARY,
                    memory = emptyList(),
                    onText = {}
                )
            }

            assertEquals(
                expected = listOf("The rent is 950 euros.", "The rent is 950 euros.", SUMMARY),
                actual = answers.map { it.text }
            )
        }

    // The first batch's web 3 (2026-12-15): a recipe with its page linked in every line was cut in its third step.
    @Test
    fun `an answer from the web has room for its links`() = runTest {
        val long = "Mix the flour. ".repeat(n = 270).trim()
        engine.reply = { long }
        engine.cutsReplies = true

        val whole = listOf(true, false).map { isFromWeb ->
            val answer = finalAnswer.written(
                task = "how are they made?",
                found = foundOf("read Arepas:\nMix the flour."),
                summary = SUMMARY,
                memory = emptyList(),
                onText = {},
                isFromWeb = isFromWeb
            )

            answer.text.length == long.length
        }

        assertEquals(
            expected = listOf(true, false),
            actual = whole
        )
    }

    @Test
    fun `an answer from what does not answer the task is the not found one, however the model would word it`() =
        runTest {
            // Asked whether it answers, the model says no; asked for the answer, it would apologize in its own words.
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith(prefix = "Say how much")

                if (isQuestion) {
                    "{\"holds\": \"nothing\"}"
                } else {
                    "Lo siento, pero no encuentro información en tus notas."
                }
            }

            val answer = finalAnswer.written(
                task = "¿En qué Juegos Olímpicos debutó el triatlón?",
                found = foundOf("read Carrera/Mi primer triatlón:\nNadé 750 m en 16 minutos."),
                summary = SUMMARY,
                memory = emptyList(),
                onText = {}
            )

            assertEquals(
                expected = FoundAnswer(text = "", held = Held.NOTHING),
                actual = answer
            )
        }

    // Pool 11 (2026-12-16): "does anyone keep a dog?" over many notes that write of none was said to find nothing, and
    // the answer already worked out was thrown away.
    @Test
    fun `an answer that says there is none is kept, one that says it is not known is the not found one`() =
        runTest {
            val none = "No one has a dog; Ana keeps two cats."
            val unknown = "The notes do not say who has a dog."

            // The review of 2026-12-16: made up, it answers as well as a true one.
            val invented = "It is old Bernardo who has a dog."

            engine.reply = { messages ->
                when {
                    messages.first().text.startsWith(prefix = "Say how much") -> {
                        """{"holds":"nothing"}"""
                    }

                    messages.first().text.startsWith(prefix = "You are given what") -> {
                        if (unknown in messages.last().text) {
                            """{"told":"no"}"""
                        } else {
                            """{"told":"yes"}"""
                        }
                    }

                    else -> {
                        none
                    }
                }
            }

            val answers = listOf(none, unknown, invented).map {
                finalAnswer.written(
                    task = "does anyone keep a dog?",
                    found = foundOf("read Neighbours/Ana:\nTwo cats."),
                    summary = it,
                    memory = emptyList(),
                    onText = {}
                )
            }

            assertEquals(
                expected = listOf(
                    FoundAnswer(text = none, held = Held.ALL),
                    FoundAnswer(text = "", held = Held.NOTHING),
                    FoundAnswer(text = "", held = Held.NOTHING)
                ),
                actual = answers
            )
        }

    // Held-out 11 again (2026-12-16): told of the call left out, the answer written again left it out too.
    @Test
    fun `a short answer still short of a note gives way to the move's own only when what was found backs it`() =
        runTest {
            val some = "Kickoff: the launch."
            val backed = "In Kickoff, the launch. In Vendor call, quartz."
            val invented = "In Kickoff, the launch. In Vendor call, quartz for 900."

            engine.reply = { messages ->
                if (messages.first().text.startsWith(prefix = "Say how much")) {
                    """{"holds":"all"}"""
                } else {
                    some
                }
            }

            val answers = listOf(backed, invented).map { summary ->
                finalAnswer.written(
                    task = "october's meetings, quick summary",
                    found = foundOf(
                        "read \"2026-10-21 Kickoff\" (3 words):\nThe launch.",
                        "search \"october\":\n- Vendor call: Quartz."
                    ),
                    summary = summary,
                    memory = emptyList(),
                    onText = {},
                    isOfEach = true,
                    short = "quick summary"
                )
            }

            assertEquals(
                expected = listOf(backed, some),
                actual = answers.map { it.text }
            )
        }

    // The review of 2026-12-16: the move's own told of Vendor call and left Kickoff out, which the answer had.
    @Test
    fun `a short answer stays when the move's own leaves out a note it tells of`() = runTest {
        val some = "Kickoff: the launch."

        engine.reply = { messages ->
            val isAsked = messages.first().text.startsWith(prefix = "Say how much")
            if (isAsked) """{"holds":"all"}""" else some
        }

        val answer = finalAnswer.written(
            task = "october's meetings, quick summary",
            found = foundOf(
                "read \"Kickoff\" (2 words):\nThe launch.",
                "read \"Vendor call\" (1 word):\nQuartz."
            ),
            summary = "In Vendor call, quartz.",
            memory = emptyList(),
            onText = {},
            isOfEach = true,
            short = "quick summary"
        )

        assertEquals(expected = some, actual = answer.text)
    }

    // Held-out 11 (2026-12-16): "resumen rapido" of October's meetings lost the vendor call its conclusion told.
    @Test
    fun `a short answer about each of several notes leaves none of them out, one about a note may be as short`() =
        runTest {
            val all = "Kickoff: the launch. Vendor call: quartz."
            val some = "Kickoff: the launch."

            engine.reply = { messages ->
                when {
                    messages.first().text.startsWith(prefix = "Say how much") -> """{"holds":"all"}"""
                    "left out Vendor call," in messages.last().text -> all
                    else -> some
                }
            }

            val answers = listOf(true, false).map { isOfEach ->
                finalAnswer.written(
                    task = "october's meetings, quick summary",
                    found = foundOf(
                        "read \"2026-10-21 Kickoff\" (3 words):\nThe launch.",
                        "read \"Vendor call\" (2 words):\nQuartz."
                    ),
                    summary = "In Kickoff, the launch. In Vendor call, quartz counters.",
                    memory = emptyList(),
                    onText = {},
                    isOfEach = isOfEach,
                    short = "quick summary"
                )
            }

            assertEquals(
                expected = listOf(all, some),
                actual = answers.map { it.text }
            )
        }

    // A conclusion the found text backs, such as why a change cannot be made, is weighed too (the code review of
    // 2026-12-01).
    @Test
    fun `whether what was found answers is asked with the loop's conclusion`() = runTest {
        engine.reply = { "{\"holds\": \"all\"}" }

        finalAnswer.written(
            task = "move the lease to Archive",
            found = foundOf("read Lease:\nThe rent is 950 euros."),
            summary = "There is no Archive folder, so the lease cannot be moved.",
            memory = emptyList(),
            onText = {}
        )

        val asked = engine.generated.first().joinToString(separator = "\n") { it.text }

        assertEquals(
            expected = true,
            actual = "There is no Archive folder" in asked
        )
    }

    // Suite3 26 (batch 17h, 2026-12-13): the five books read and answered, the answer from them came back NOT_FOUND.
    @Test
    fun `a not found answer from what was said to answer leaves the move's own answer`() = runTest {
        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith(prefix = "Say how much")
            if (isQuestion) "{\"holds\": \"all\"}" else "NOT_FOUND"
        }

        val answers = listOf("Dune, by Frank Herbert, rated 5.", "").map { summary ->
            finalAnswer.written(
                task = "summarize my book notes",
                found = foundOf("read Books/Dune:\nauthor: Frank Herbert\nrating: 5"),
                summary = summary,
                memory = emptyList(),
                onText = {},
                conclusion = summary.ifEmpty { "A held draft." }
            )
        }

        assertEquals(
            expected = listOf("Dune, by Frank Herbert, rated 5.", "NOT_FOUND"),
            actual = answers.map { it.text }
        )
    }

    // How much was found goes with the answer: the web is offered under one that lacks something, whatever its words
    // and its language ("**Garden plan** does not specify when to plant" offered none, the second batch, 2026-12-16).
    @Test
    fun `an answer says how much of the task was found, as the model says and not as it is worded`() =
        runTest {
            val held = listOf("all", "part", "some").map { said ->
                engine.reply = { messages ->
                    val isQuestion = messages.first().text.startsWith(prefix = "Say how much")
                    if (isQuestion) "{\"holds\": \"$said\"}" else LACKING
                }

                finalAnswer.written(
                    task = "when do I plant the tomatoes?",
                    found = foundOf("read Garden plan:\nTomatoes: bed 2"),
                    summary = SUMMARY,
                    memory = emptyList(),
                    onText = {}
                )
            }

            assertEquals(
                expected = listOf(Held.ALL, Held.PART, null).map {
                    FoundAnswer(text = LACKING, held = it)
                },
                actual = held
            )
        }

    // Fresh web 2 (2026-12-16): "a week in April" of a trip's note was told as the best time to visit Sintra: the
    // answer that did not say April was asked to be written again with it.
    @Test
    fun `what a task of no note lacks is not pushed back into its answer`() = runTest {
        val asked = listOf(true, false).map { isOfNoNote ->
            engine.generated.clear()

            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith(prefix = "Say how much")
                if (isQuestion) "{\"holds\": \"part\"}" else LACKING
            }

            finalAnswer.written(
                task = "when is the best time to visit Sintra?",
                found = foundOf("read Trip to Lisbon:\nFrom 2027-04-03 to 2027-04-09. A day in Sintra."),
                summary = "The best time is 2027-04-03, as Trip to Lisbon says.",
                memory = emptyList(),
                onText = {},
                isOfNoNote = isOfNoNote
            )

            engine.generated.size
        }

        assertEquals(
            expected = listOf(2, 3),
            actual = asked
        )
    }

    private companion object {
        const val SUMMARY = "The summary."
        const val LACKING = "**Garden plan** no dice cuándo."
    }
}
