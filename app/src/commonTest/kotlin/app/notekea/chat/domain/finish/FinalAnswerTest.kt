package app.notekea.chat.domain.finish

import app.notekea.chat.domain.context.ContextBudget
import app.notekea.chat.domain.tools.ToolResult
import app.notekea.chat.domain.turn.Found
import app.notekea.chat.domain.turn.FoundOrigin
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.foundOf
import app.notekea.chat.domain.turn.foundRead
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * What the answer is written from: what a tool gave, what the budget kept aside and a result shown again, never the
 * loop's own lines.
 */
class FinalAnswerTest {
    private val engine = FakeLlmEngine()
    private val finalAnswer = AgentFinalAnswer(engine)

    @Test
    fun `what the budget kept aside and a result shown again are answered from, the loop's own lines are not`() =
        runTest {
            engine.reply = { "The rent is 950 euros." }

            val kept = ContextBudget.RECALLED + "From step 1, read Lease:\nThe rent is 950 euros."
            val again = AgentFinalAnswer.SHOWN_AGAIN + "read Lease:\nThe rent is 950 euros."
            val above = "(read Lease again: its result is above.)"

            val answers = listOf(
                kept to FoundOrigin.KEPT_ASIDE,
                again to FoundOrigin.SHOWN_AGAIN,
                above to FoundOrigin.MADE_AGAIN
            ).map { (text, origin) ->
                finalAnswer.written(
                    TurnTask("how much is the rent?"),
                    foundOf(text, origin = origin),
                    SUMMARY,
                    emptyList(),
                    {}
                )
            }

            assertEquals(
                listOf("The rent is 950 euros.", "The rent is 950 euros.", SUMMARY),
                answers.map { it.text }
            )
        }

    // A note that writes "nothing found" was taken for a search that found nothing: the answer was thrown away.
    @Test
    fun `only a result its tool says is empty is nothing found, whatever a note writes`() = runTest {
        engine.reply = { "The dig: nothing found in trench 2." }

        val note = foundRead("Dig", "Trench 2: nothing found.")
        val search = Found(ToolResult("search \"dig\": no luck.", true), FoundOrigin.RESULT)

        val held = listOf(note, search).map { found ->
            finalAnswer.written(TurnTask("what did the dig find?"), listOf(found), SUMMARY, emptyList(), {}).held
        }

        assertEquals(
            listOf(null, Held.NOTHING),
            held
        )
    }

    // The first batch's web 3 (2026-12-15): a recipe with its page linked in every line was cut in its third step.
    @Test
    fun `an answer from the web has room for its links`() = runTest {
        val long = "Mix the flour. ".repeat(270).trim()
        engine.reply = { long }
        engine.cutsReplies = true

        val whole = listOf(true, false).map { isFromWeb ->
            val answer = finalAnswer.written(
                TurnTask("how are they made?"),
                foundOf("read Arepas:\nMix the flour."),
                SUMMARY,
                emptyList(),
                {},
                isFromWeb = isFromWeb
            )

            answer.text.length == long.length
        }

        assertEquals(
            listOf(true, false),
            whole
        )
    }

    @Test
    fun `an answer from what does not answer the task is the not found one, however the model would word it`() =
        runTest {
            // Asked whether it answers, the model says no; asked for the answer, it would apologize in its own words.
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith("Say how much")

                if (isQuestion) {
                    "{\"holds\": \"nothing\"}"
                } else {
                    "Lo siento, pero no encuentro información en tus notas."
                }
            }

            val answer = finalAnswer.written(
                TurnTask("¿En qué Juegos Olímpicos debutó el triatlón?"),
                foundOf("read Carrera/Mi primer triatlón:\nNadé 750 m en 16 minutos."),
                SUMMARY,
                emptyList(),
                {}
            )

            assertEquals(
                FoundAnswer("", Held.NOTHING),
                answer
            )
        }

    // Pool 11 (2026-12-16): "does anyone keep a dog?" over many notes that write of none was said to find nothing, and
    // the answer already worked out was thrown away.
    @Test
    fun `an answer that says there is none is kept, one that says it is not known is the not found one`() = runTest {
        val none = "No one has a dog; Ana keeps two cats."
        val unknown = "The notes do not say who has a dog."

        // The review of 2026-12-16: made up, it answers as well as a true one.
        val invented = "It is old Bernardo who has a dog."

        // Its nouns, each with a capital, are in nothing read: it was thrown away as made up.
        val german = "Von den Nachbarn hat niemand einen Hund; Ana hat zwei Katzen."

        engine.reply = { messages ->
            when {
                messages.first().text.startsWith("You list the names") -> {
                    val named = if (invented in messages.last().text) "Bernardo" else "Ana"
                    """{"names":["$named"],"aside":[]}"""
                }

                messages.first().text.startsWith("Say how much") -> {
                    """{"holds":"nothing"}"""
                }

                messages.first().text.startsWith("You are given what") -> {
                    if (unknown in messages.last().text) {
                        """{"told":"no"}"""
                    } else {
                        """{"told":"yes"}"""
                    }
                }

                german in messages.last().text -> {
                    german
                }

                else -> {
                    none
                }
            }
        }

        val answers = listOf(none, unknown, invented, german).map {
            finalAnswer.written(
                TurnTask("does anyone keep a dog?"),
                foundOf("read Neighbours/Ana:\nTwo cats."),
                it,
                emptyList(),
                {}
            )
        }

        assertEquals(
            listOf(
                FoundAnswer(none, Held.ALL),
                FoundAnswer("", Held.NOTHING),
                FoundAnswer("", Held.NOTHING),
                FoundAnswer(german, Held.ALL)
            ),
            answers
        )
    }

    // The open conversations of 2026-12-28: "I have marked it as completed" was shown over notes left as they were.
    @Test
    fun `a change told as made when none was is no answer, though its note was read`() = runTest {
        engine.reply = { messages ->
            val asked = messages.first().text

            when {
                asked.startsWith("You list the names") -> """{"names":[],"aside":[]}"""
                asked.startsWith("Say how much") -> """{"holds":"nothing"}"""
                "nothing was changed in their notes" in asked -> """{"told":"no"}"""
                asked.startsWith("You are given what") -> """{"told":"yes"}"""
                else -> "J'ai coché la tâche."
            }
        }

        val answers = listOf(true, false).map { isUnchanged ->
            val answer = finalAnswer.written(
                TurnTask("coche la tâche dans mes notes"),
                foundOf("read Tâches:\nAcheter du pain."),
                "J'ai coché la tâche.",
                emptyList(),
                {},
                isMeantRead = true,
                isUnchanged = isUnchanged
            )

            answer.held
        }

        assertEquals(listOf(Held.NOTHING, Held.ALL), answers)
    }

    // The opinions of 2026-12-27: "part" was said of the note asked about, then not found, over a good answer.
    @Test
    fun `an answer over what holds part of the task stands when it is backed, one with a name made up does not`() =
        runTest {
            val backed = "Es una buena caminata: Tilcara primero, y el 14 queda libre para descansar."
            val invented = "Es una buena caminata, y Bernardo la hizo en el 14."

            engine.reply = { messages ->
                val name = if (invented in messages.last().text) "Bernardo" else "Tilcara"

                when {
                    messages.first().text.startsWith("Say how much") -> """{"holds":"part"}"""
                    messages.first().text.startsWith("You list the names") -> """{"names":["$name"],"aside":[]}"""
                    else -> "NOT_FOUND"
                }
            }

            val answers = listOf(backed, invented).map {
                finalAnswer.written(
                    TurnTask("¿qué te parece esta caminata?"),
                    foundOf("read Caminata:\nTilcara, el 13. Descanso el 14."),
                    it,
                    emptyList(),
                    {}
                )
            }

            assertEquals(
                listOf(FoundAnswer(backed, Held.PART), FoundAnswer("NOT_FOUND", Held.PART)),
                answers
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
                when {
                    messages.first().text.startsWith("Say how much") -> """{"holds":"all"}"""
                    messages.first().text.startsWith("You list the names") -> """{"names":["Kickoff"],"aside":[]}"""
                    else -> some
                }
            }

            val answers = listOf(backed, invented).map { summary ->
                finalAnswer.written(
                    TurnTask("october's meetings, quick summary"),
                    listOf(
                        foundRead("2026-10-21 Kickoff", "The launch."),
                        Found(
                            ToolResult("search \"october\":\n- Vendor call: Quartz.", notes = listOf("Vendor call")),
                            FoundOrigin.RESULT
                        )
                    ),
                    summary,
                    emptyList(),
                    {},
                    isOfEach = true,
                    short = "quick summary"
                )
            }

            assertEquals(
                listOf(backed, some),
                answers.map { it.text }
            )
        }

    // The review of 2026-12-16: the move's own told of Vendor call and left Kickoff out, which the answer had.
    @Test
    fun `a short answer stays when the move's own leaves out a note it tells of`() = runTest {
        val some = "Kickoff: the launch."

        engine.reply = { messages ->
            val isAsked = messages.first().text.startsWith("Say how much")
            if (isAsked) """{"holds":"all"}""" else some
        }

        val answer = finalAnswer.written(
            TurnTask("october's meetings, quick summary"),
            listOf(
                foundRead("Kickoff", "The launch."),
                foundRead("Vendor call", "Quartz.")
            ),
            "In Vendor call, quartz.",
            emptyList(),
            {},
            isOfEach = true,
            short = "quick summary"
        )

        assertEquals(some, answer.text)
    }

    // Held-out 11 (2026-12-16): "resumen rapido" of October's meetings lost the vendor call its conclusion told.
    @Test
    fun `a short answer about each of several notes leaves none of them out, one about a note may be as short`() =
        runTest {
            val all = "Kickoff: the launch. Vendor call: quartz."
            val some = "Kickoff: the launch."

            engine.reply = { messages ->
                when {
                    messages.first().text.startsWith("Say how much") -> """{"holds":"all"}"""
                    "left out Vendor call," in messages.last().text -> all
                    else -> some
                }
            }

            val answers = listOf(true, false).map { isOfEach ->
                finalAnswer.written(
                    TurnTask("october's meetings, quick summary"),
                    listOf(
                        foundRead("2026-10-21 Kickoff", "The launch."),
                        foundRead("Vendor call", "Quartz.")
                    ),
                    "In Kickoff, the launch. In Vendor call, quartz counters.",
                    emptyList(),
                    {},
                    isOfEach = isOfEach,
                    short = "quick summary"
                )
            }

            assertEquals(
                listOf(all, some),
                answers.map { it.text }
            )
        }

    // A conclusion the found text backs, such as why a change cannot be made, is weighed too (the code review of
    // 2026-12-01).
    @Test
    fun `whether what was found answers is asked with the loop's conclusion`() = runTest {
        engine.reply = { "{\"holds\": \"all\"}" }

        finalAnswer.written(
            TurnTask("move the lease to Archive"),
            foundOf("read Lease:\nThe rent is 950 euros."),
            "There is no Archive folder, so the lease cannot be moved.",
            emptyList(),
            {}
        )

        val asked = engine.generated.first().joinToString("\n") { it.text }

        assertEquals(
            true,
            "There is no Archive folder" in asked
        )
    }

    // Suite3 26 (batch 17h, 2026-12-13): the five books read and answered, the answer from them came back NOT_FOUND.
    @Test
    fun `a not found answer from what was said to answer leaves the move's own answer`() = runTest {
        engine.reply = { messages ->
            val isQuestion = messages.first().text.startsWith("Say how much")
            if (isQuestion) "{\"holds\": \"all\"}" else "NOT_FOUND"
        }

        val answers = listOf("Dune, by Frank Herbert, rated 5.", "").map { summary ->
            finalAnswer.written(
                TurnTask("summarize my book notes"),
                foundOf("read Books/Dune:\nauthor: Frank Herbert\nrating: 5"),
                summary,
                emptyList(),
                {},
                conclusion = summary.ifEmpty { "A held draft." }
            )
        }

        assertEquals(
            listOf("Dune, by Frank Herbert, rated 5.", "NOT_FOUND"),
            answers.map { it.text }
        )
    }

    // How much was found goes with the answer: the web is offered under one that lacks something, whatever its words
    // and its language ("**Garden plan** does not specify when to plant" offered none, the second batch, 2026-12-16).
    @Test
    fun `an answer says how much of the task was found, as the model says and not as it is worded`() = runTest {
        val held = listOf("all", "part", "some").map { said ->
            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith("Say how much")
                if (isQuestion) "{\"holds\": \"$said\"}" else LACKING
            }

            finalAnswer.written(
                TurnTask("when do I plant the tomatoes?"),
                foundOf("read Garden plan:\nTomatoes: bed 2"),
                SUMMARY,
                emptyList(),
                {}
            )
        }

        assertEquals(
            listOf(Held.ALL, Held.PART, null).map {
                FoundAnswer(LACKING, it)
            },
            held
        )
    }

    // Fresh web 2 (2026-12-16): "a week in April" of a trip's note was told as the best time to visit Sintra: the
    // answer that did not say April was asked to be written again with it.
    @Test
    fun `what a task of no note lacks is not pushed back into its answer`() = runTest {
        val asked = listOf(true, false).map { isOfNoNote ->
            engine.generated.clear()

            engine.reply = { messages ->
                val isQuestion = messages.first().text.startsWith("Say how much")
                if (isQuestion) "{\"holds\": \"part\"}" else LACKING
            }

            finalAnswer.written(
                TurnTask("when is the best time to visit Sintra?"),
                foundOf("read Trip to Lisbon:\nFrom 2027-04-03 to 2027-04-09. A day in Sintra."),
                "The best time is 2027-04-03, as Trip to Lisbon says.",
                emptyList(),
                {},
                isOfNoNote = isOfNoNote
            )

            engine.generated.size
        }

        assertEquals(
            listOf(2, 3),
            asked
        )
    }

    // The measurement of 2026-12-27: "7050 planned" was concluded, and the final answer added 860 spent, which is wrong.
    @Test
    fun `a figure made up only in the final answer leaves the move's own, in what is shown too`() = runTest {
        engine.reply = { "Spent 860 of 7050." }

        val answers = listOf("Planned: 7050.", "Spent 910 of 7050.", "").map { summary ->
            val shown = mutableListOf<String>()

            val answer = finalAnswer.written(
                TurnTask("and how much was planned?"),
                foundOf("tally sum of 4: 7050"),
                summary,
                emptyList(),
                { shown += it },
                madeUpIn = { text -> listOf("860", "910").filter { it in text } }
            )

            listOf(answer.text, shown.last())
        }

        val written = List(2) { "Spent 860 of 7050." }

        assertEquals(
            listOf(List(2) { "Planned: 7050." }, written, written),
            answers
        )
    }

    // The review of 2026-12-27: a good answer gave way whole to a poorer summary for one figure. Asked for once without
    // it, the second is given unless it loses more of what was found than the summary does.
    @Test
    fun `an answer with a figure made up is asked for without it, and gives way to the summary that says more`() =
        runTest {
            val seconds = listOf("Bis 2026-11-02 sind 7050 geplant.", "Es gibt einen Plan.")

            val answers = seconds.map { second ->
                val shown = mutableListOf<String>()

                engine.reply = { messages ->
                    if ("Your answer says 860" in messages.last().text) second else "Bis 2026-11-02: 860 von 7050."
                }

                val answer = finalAnswer.written(
                    TurnTask("wie viel ist geplant?"),
                    foundOf("tally sum of 4: 7050", "read Umbau: fertig am 2026-11-02"),
                    "Geplant: 7050.",
                    emptyList(),
                    { shown += it },
                    madeUpIn = { text -> listOf("860").filter { it in text } }
                )

                listOf(answer.text, shown.last())
            }

            assertEquals(listOf(List(2) { seconds.first() }, List(2) { "Geplant: 7050." }), answers)
        }

    // The review of 2026-12-27: on a tie the second answer won, though it lost an hour or a name the summary held.
    @Test
    fun `an answer asked for without its made up figure gives way to a summary that loses no more, names counted`() =
        runTest {
            // The summary, the answer and the answer asked for again.
            val written = listOf(
                Triple("Geplant sind 7050, um 8 pm.", "Geplant um 20:00: 860 von 7050.", "Geplant sind 7050."),
                Triple(
                    "Planned 7050 with Stone.",
                    "By 2026-11-02 planned: 860 of 7050.",
                    "By 2026-11-02, 7050 planned."
                ),
                Triple("Geplant: 7050, 2026-11-02.", "860 bis 2026-11-02, Zaun 320.", "Bis 2026-11-02, Zaun 320.")
            )

            val answers = written.map { (summary, first, second) ->
                engine.reply = { messages ->
                    when {
                        messages.first().text.startsWith("You list the names") -> """{"names":["Stone"],"aside":[]}"""
                        "Your answer says 860" in messages.last().text -> second
                        else -> first
                    }
                }

                finalAnswer
                    .written(
                        TurnTask("what is planned?"),
                        foundOf("tally sum of 4: 7050", "read Umbau: 8 pm, 2026-11-02 with Stone, Zaun 320"),
                        summary,
                        emptyList(),
                        {},
                        madeUpIn = { text -> listOf("860").filter { it in text } }
                    ).text
            }

            assertEquals(written.map { it.first }, answers)
            assertEquals(1, engine.generated.count { it.first().text.startsWith("You list the names") })
        }

    private companion object {
        const val SUMMARY = "The summary."
        const val LACKING = "**Garden plan** no dice cuándo."
    }
}
