package app.notekea.chat.domain.finish

import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.TurnTask
import app.notekea.chat.domain.turn.foundOf
import app.notekea.chat.domain.turn.foundRead
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** An answer that lost the dates and figures its drafted conclusion had is written again once. */
class AnswerFactsTest {
    private val found = foundOf(
        "tasks:\n- \"Projects/Notekea launch\" Write the announcement 2026-10-30 (overdue)\n" +
            "- \"Projects/Trip to Lisbon\" Book the flights (overdue, due 2026-11-20, from 2026-11-05), " +
            "1550 left of 12 tasks"
    )

    private val conclusion =
        "Two dated tasks, both overdue: Write the announcement 2026-10-30, Book the flights 2026-11-20 (from " +
            "2026-11-05), with 1,550 left. The trip is in 2027 and lasts 7 days."

    // Suite3 25, batch 20n: the conclusion named the vendor Stone & Co, the answer written from it left it out.
    @Test
    fun `a word with a capital drafted and found, missing from the answer, may be a name lost`() {
        val call = foundOf("Meetings/Vendor call: vendor: Stone & Co. Quartz counters, six weeks.")
        val drafted = "Vendor call: with the vendor Stone & Co, quartz counters in six weeks."

        assertEquals(
            listOf(listOf("Stone"), emptyList()),
            listOf(
                AnswerFacts.capitalsLost(drafted, call, "Vendor call: quartz counters in six weeks.", ""),
                AnswerFacts.capitalsLost(drafted, call, "Vendor call: quartz counters from Stone & Co.", "")
            )
        )
    }

    @Test
    fun `a name of the conclusion that nothing found writes is not asked back into the answer, in any language`() {
        assertEquals(
            listOf(listOf("Stone"), listOf("Stein")),
            listOf(
                AnswerFacts.capitalsLost(
                    "The counters come from Stone, said by Bernardo.",
                    foundOf("Vendor call: counters from Stone."),
                    "The counters come in six weeks.",
                    ""
                ),
                AnswerFacts.capitalsLost(
                    "Den Quarz liefert Stein, sagt Bernardo.",
                    foundOf("Stein liefert den Quarz."),
                    "Den Quarz liefert jemand in sechs Wochen.",
                    ""
                )
            )
        )
    }

    // Every noun of a German conclusion was a name, and an answer without one of them was written again for nothing.
    @Test
    fun `an answer is written again for a name it lost, never for a noun its language writes with a capital`() =
        runTest {
            val drafted = "Laut Notiz liefert der Anbieter Stein den Quarz in sechs Wochen."
            val nameless = "Laut Notiz liefert der Anbieter den Quarz in sechs Wochen."
            val whole = "Laut Notiz liefert Stein den Quarz in sechs Wochen."

            val answers = listOf(nameless, whole).map { first ->
                val engine = FakeLlmEngine()

                engine.reply = { messages ->
                    when {
                        messages.first().text.startsWith("Say how much") -> """{"holds":"all"}"""
                        messages.first().text.startsWith("You list the names") -> """{"names":["Stein"],"aside":[]}"""
                        messages.last().text.startsWith(AGAIN) -> whole
                        else -> first
                    }
                }

                val answer = AgentFinalAnswer(engine).written(
                    TurnTask("wann wird geliefert?"),
                    foundOf("read Küche:\nAnbieter Stein, Quarz in sechs Wochen, laut Notiz."),
                    drafted,
                    emptyList(),
                    {}
                )

                answer.text to engine.generated.count { it.last().text.startsWith(AGAIN) }
            }

            assertEquals(listOf(whole to 1, whole to 0), answers)
        }

    // The conversations of 2026-12-27: the books still to read were written again with the one ticked among them.
    @Test
    fun `a name the conclusion sets aside is not asked back into the answer, nor any when none is read`() = runTest {
        val drafts = listOf(
            Triple("who still has to sign?", "Nora still has to, while Bernardo already has.", "Nora still has to."),
            Triple("¿quién falta por pagar?", "Falta Nora, pues Bernardo ya pagó.", "Falta Nora."),
            Triple("wer kommt noch?", "Es kommt noch Nora, denn Bernardo war schon da.", "Es kommt noch Nora.")
        )

        val replies = listOf(
            """{"names":["Nora"],"aside":["Bernardo"]}""",
            """{"names":["Nora","Bernardo"],"aside":[]}""",
            "no list"
        )

        val again = drafts.map { (asked, drafted, first) ->
            replies.map { names ->
                val engine = FakeLlmEngine()

                engine.reply = { messages ->
                    when {
                        messages.first().text.startsWith("Say how much") -> """{"holds":"all"}"""
                        messages.first().text.startsWith("You list the names") -> names
                        else -> first
                    }
                }

                val found = foundOf("read List:\n$drafted")
                AgentFinalAnswer(engine).written(TurnTask(asked), found, drafted, emptyList(), {})
                engine.generated.count { it.last().text.startsWith(AGAIN) }
            }
        }

        assertEquals(List(3) { listOf(0, 1, 0) }, again)
    }

    @Test
    fun `the names of a conclusion are asked for with the whole task, an earlier message too`() = runTest {
        val engine = FakeLlmEngine()

        engine.reply = { messages ->
            when {
                messages.first().text.startsWith("Say how much") -> """{"holds":"all"}"""
                messages.first().text.startsWith("You list the names") -> """{"names":["Nora"],"aside":["Bernardo"]}"""
                else -> "Nora still has to."
            }
        }

        val drafted = "Still to sign is Nora, while Bernardo already has."
        val task = TurnTask("who still has to sign?").goingOn("and of the tenants?")
        AgentFinalAnswer(engine).written(task, foundOf("read List:\n$drafted"), drafted, emptyList(), {})

        val asked = engine.generated.first { it.first().text.startsWith("You list the names") }.last()
        assertEquals("Request: ${task.text}\nText: $drafted", asked.text)
    }

    @Test
    fun `the names of a conclusion are read once, though the answer written again loses one too`() = runTest {
        val engine = FakeLlmEngine()

        engine.reply = { messages ->
            when {
                messages.first().text.startsWith("Say how much") -> """{"holds":"all"}"""
                messages.first().text.startsWith("You list the names") -> """{"names":["Stein"],"aside":[]}"""
                else -> "Laut Notiz liefert der Anbieter den Quarz in sechs Wochen."
            }
        }

        AgentFinalAnswer(engine).written(
            TurnTask("wann wird geliefert?"),
            foundOf("read Küche:\nAnbieter Stein, Quarz in sechs Wochen, laut Notiz."),
            "Laut Notiz liefert der Anbieter Stein den Quarz in sechs Wochen.",
            emptyList(),
            {}
        )

        assertEquals(
            listOf(1, 1),
            listOf(
                engine.generated.count { it.first().text.startsWith("You list the names") },
                engine.generated.count { it.last().text.startsWith(AGAIN) }
            )
        )
    }

    @Test
    fun `a name is in a text that writes its words themselves, whatever their case`() {
        val read = "llamar a marta ruiz mañana"

        assertEquals(
            listOf(true, true, false, false),
            listOf("Marta", "Marta Ruiz", "Martas", "Marta Stein").map { AnswerFacts.isNameIn(it, read) }
        )
    }

    // An answer that named Luisa was backed by a note that names Luis, as the two are alike.
    @Test
    fun `one name is no proof of another it starts, and a script without spaces is read inside its words`() {
        assertEquals(
            listOf(false, false, true, false),
            listOf("Luisa" to "cena con Luis", "Luis" to "cena con Luisa", "田中" to "田中さんは火曜日", "佐藤" to "田中さんは火曜日")
                .map { (name, text) -> AnswerFacts.isNameIn(name, text) }
        )
    }

    // Fresh 20, batch 20v: the conclusion gave Kickoff's tasks, the answer written from it left both out; batch 20w:
    // written again, Notekea launch's tasks landed under Retro October: a note the answer leaves out keeps them out.
    @Test
    fun `a task found and drafted, none of whose words the answer says, is lost`() {
        val call = listOf(
            foundRead("Kickoff", "- [ ] Ana: draft the announcement\n- [x] Luis: set up the release builds"),
            foundRead("Notekea launch", "- [ ] Record a demo video")
        )

        val drafted = "Kickoff: Ana is to draft the announcement; Luis set up release builds. The launch " +
            "is planned for mid-November with Marta."

        val spanish = "Kickoff: Ana redacta el anuncio; Luis preparó las versiones. El lanzamiento se planea " +
            "para mediados de noviembre con Marta."

        assertEquals(
            listOf(
                listOf(
                    "Ana: draft the announcement (a task of Kickoff)",
                    "Luis: set up the release builds (a task of Kickoff)"
                ),
                listOf("Luis: set up the release builds (a task of Kickoff)"),
                emptyList()
            ),
            listOf(
                AnswerFacts.lost(drafted, call, "Kickoff: the launch is planned for mid-November with Marta.", ""),
                AnswerFacts.lost(drafted, call, "Kickoff: Ana drafts the announcement, planned with Marta.", ""),
                AnswerFacts.lost(drafted, call, spanish, "")
            )
        )
    }

    // Fresh 20, batch 20y: Kickoff's own "[[Notekea launch]] tracks it" counted as telling of that note.
    @Test
    fun `a task of a note the answer only links is not lost`() {
        val call = listOf(foundRead("Notekea launch", "- [ ] Record a demo video"))
        val drafted = "Kickoff: the launch is planned for mid-November. Record a demo video."

        assertEquals(
            listOf(
                emptyList(),
                listOf("Record a demo video (a task of Notekea launch)")
            ),
            listOf(
                "Kickoff: the launch is planned for mid-November; [[Notekea launch]] tracks it.",
                "Kickoff: Notekea launch is planned for mid-November."
            ).map { AnswerFacts.lost(drafted, call, it, "") }
        )
    }

    @Test
    fun `the dates and figures drafted and found, missing from the answer, are lost, said in other words they are not`() {
        assertEquals(
            listOf(
                listOf("2026-11-20", "2026-11-05", "1,550"),
                emptyList(),
                emptyList()
            ),
            listOf(
                AnswerFacts.lost(conclusion, found, "Write the announcement 2026-10-30 is overdue.", ""),
                AnswerFacts.lost(conclusion, found, SPANISH, ""),
                AnswerFacts.lost(ZEROS, foundOf("09:30; 0.75"), "At 09:30, for 0.75.", "")
            )
        )
    }

    // The conversations of 2026-12-27: "2026", asked and in every date given, was asked back, and a false item with it.
    @Test
    fun `a figure the request writes is not lost, one it does not write is`() {
        val drafted = "Os itens de março de 2031 são: Aluguel 2031-03-09, 1450 em 12 parcelas."
        val call = foundOf("Contas 2031: Aluguel 2031-03-09, 1450, 12 parcelas")

        assertEquals(
            listOf(listOf("1450"), listOf("2031", "1450"), listOf("2031", "12")),
            listOf(
                "o que vence em 2031, em 12 parcelas?",
                "o que vence em 12 parcelas?",
                "o que custa 1.450?"
            ).map { AnswerFacts.lost(drafted, call, "Aluguel, no dia 9.", it) }
        )
    }

    @Test
    fun `the year, month and day of a whole date the answer or the request writes are said, no other's are`() {
        val drafted = "Im Jahr 2031 am 24. November fällig: die Miete."
        val call = foundOf("Mieten 2031: die Miete, Tag 24")

        assertEquals(
            listOf(emptyList(), listOf("2031", "24"), emptyList()),
            listOf(
                AnswerFacts.lost(drafted, call, "Die Miete, 2031-11-24.", ""),
                AnswerFacts.lost(drafted, call, "Die Miete, 2032-10-23.", ""),
                AnswerFacts.lost(drafted, call, "Die Miete.", "was ist am 2031-11-24 fällig?")
            )
        )
    }

    // The month of one date is not the day of another.
    @Test
    fun `a whole date is not said by the month of another`() {
        val lost = AnswerFacts.lost("Rent on 2031-03-09.", foundOf("Rent 2031-03-09"), "Rent, since 2030-09-01.", "")
        assertEquals(listOf("2031-03-09"), lost)
    }

    @Test
    fun `a task the request says every word of is not lost, one it says in part is`() {
        val call = listOf(foundRead("Balcony", "- [ ] Paint the wooden fence"))
        val drafted = "Balcony: paint the wooden fence is still open, with no date."

        assertEquals(
            listOf(emptyList(), listOf("Paint the wooden fence (a task of Balcony)")),
            listOf("did I paint the wooden fence?", "did I paint the fence?").map {
                AnswerFacts.lost(drafted, call, "Balcony: still open, with no date.", it)
            }
        )
    }

    @Test
    fun `an answer that lost a drafted date is written again once, a not found or worse second keeping the first`() =
        runTest {
            val seconds = listOf(BETTER, AnswerPrompt.NOT_FOUND, "No task is dated at all.")

            val answers = seconds.map { second ->
                answerOf("No task is dated.", second)
            }

            assertEquals(
                listOf(
                    BETTER to 1,
                    "No task is dated." to 1,
                    "No task is dated." to 1
                ),
                answers
            )
        }

    // A not found answer from what was said to answer leaves the move's own (suite3 26, batch 17h), never asked again.
    @Test
    fun `a not found answer, or one that keeps every fact, is not written again`() = runTest {
        assertEquals(
            listOf(conclusion to 0, AnswerPrompt.NOT_FOUND to 0, BETTER to 0),
            listOf(
                answerOf(AnswerPrompt.NOT_FOUND, BETTER),
                answerOf(AnswerPrompt.NOT_FOUND, BETTER, "maybe"),
                answerOf(BETTER, "No task is dated.")
            )
        )
    }

    @Test
    fun `an answer that leaves out the year asked about is not written again`() = runTest {
        val engine = FakeLlmEngine()

        engine.reply = { messages ->
            if (messages.first().text.startsWith("Say how much")) """{"holds":"all"}""" else "Rent, on the 9th."
        }

        AgentFinalAnswer(engine).written(
            TurnTask("what is due in March of 2031?"),
            foundOf("Bills 2031: Rent 2031-03-09"),
            "Due in March of 2031: Rent 2031-03-09.",
            emptyList(),
            {}
        )

        assertEquals(0, engine.generated.count { it.last().text.startsWith(AGAIN) })
    }

    // The answer written when the model answers [first], then [second] when told what it lost; and how often told.
    private suspend fun answerOf(
        first: String,
        second: String,
        answers: String = "{\"holds\": \"all\"}"
    ): Pair<String, Int> {
        val engine = FakeLlmEngine()
        var told = 0

        engine.reply = { messages ->
            val last = messages.last().text

            when {
                messages.first().text.startsWith("Say how much") -> {
                    answers
                }

                last.startsWith(AGAIN) -> {
                    told++
                    second
                }

                else -> {
                    first
                }
            }
        }

        val answer = AgentFinalAnswer(llmEngine = engine).written(
            TurnTask("tengo algo pendiente con fecha?"),
            found,
            conclusion,
            emptyList(),
            {}
        )

        return answer.text to told
    }

    // Suite 28 (2026-12-15): asked about the Lisbon trip, the answer was written again for not saying Lisbon.
    @Test
    fun `a name the task itself says is not lost`() {
        val drafted = "Still open for the Lisbon trip: book the flights with Marta."

        val lost = listOf(
            "what's open for the lisbon trip?",
            "what's open for the trip?",
            "where is lisbonne?"
        ).map { task ->
            AnswerFacts.capitalsLost(
                drafted,
                foundOf("Trip to Lisbon: book the flights with Marta"),
                "Book the flights with Marta: still open.",
                task
            )
        }

        assertEquals(
            listOf(emptyList(), listOf("Lisbon"), listOf("Lisbon")),
            lost
        )
    }

    @Test
    fun `a note's name with its accents apart is said by the answer that writes them joined`() {
        val lost = AnswerFacts.notesLost(
            "Ver Garanti\u0301a.",
            listOf(foundRead("Garanti\u0301a", "Dos a\u00F1os.")),
            "La garant\u00EDa cubre dos a\u00F1os."
        )

        assertEquals(emptyList(), lost)
    }

    @Test
    fun `an amount written with a fraction backs the same amount in decimals, and no other`() {
        assertEquals(
            listOf(true, true, false),
            listOf("1.5 h", "1,5 h", "2.5 h").map { AnswerFacts.isFigured(it, "Backzeit: 1 1/2 h") }
        )
    }

    // The review of 2026-12-16: a note Ana found by a search was lost from every answer with no "semana" in it.
    @Test
    fun `a note's name inside another word names no note`() {
        val lost = listOf("Esta semana hay pan.", "Llamar a Ana.").map { conclusion ->
            AnswerFacts.notesLost(
                conclusion,
                listOf(foundRead("Ana", "Mi vecina.")),
                "Hay pan mañana."
            )
        }

        assertEquals(
            listOf(emptyList(), listOf("Ana")),
            lost
        )
    }

    private companion object {
        const val AGAIN = "Your answer left out"
        const val ZEROS = "Opens at 09:30, 0.75 a ticket."
        const val SPANISH = "Vencidas: el 30 de octubre y el 20 de noviembre, desde el 5; quedan 1.550."
        const val BETTER =
            "Overdue: the announcement (2026-10-30), the flights (2026-11-20, from 2026-11-05); 1,550 left."
    }
}
