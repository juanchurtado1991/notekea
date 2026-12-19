package app.notekea.chat.domain.finish

import app.notekea.chat.domain.prompt.AnswerPrompt
import app.notekea.chat.domain.turn.foundOf
import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * An answer that lost the dates and figures its conclusion drafted from what was found is written again once (batch
 * 13, 2026-12-12: "tengo algo pendiente con fecha?" drafted two overdue tasks, answered "none").
 */
class AnswerFactsTest {
    private val found = listOf(
        "tasks:\n- \"Projects/Notekea launch\" Write the announcement 2026-10-30 (overdue)\n" +
            "- \"Projects/Trip to Lisbon\" Book the flights (overdue, due 2026-11-20, from 2026-11-05), " +
            "1550 left of 12 tasks"
    )

    private val conclusion =
        "Two dated tasks, both overdue: Write the announcement 2026-10-30, Book the flights 2026-11-20 (from " +
            "2026-11-05), with 1,550 left. The trip is in 2027 and lasts 7 days."

    // Suite3 25, batch 20n: the conclusion named the vendor Stone & Co, the answer written from it left it out.
    @Test
    fun `a name drafted and found, missing from the answer, is lost`() {
        val call = listOf("Meetings/Vendor call: vendor: Stone & Co. Quartz counters, six weeks.")
        val drafted = "Vendor call: with the vendor Stone & Co, quartz counters in six weeks."

        assertEquals(
            expected = listOf(listOf("Stone"), emptyList()),
            actual = listOf(
                AnswerFacts.lost(drafted, call, "Vendor call: quartz counters in six weeks."),
                AnswerFacts.lost(drafted, call, "Vendor call: quartz counters from Stone & Co.")
            )
        )
    }

    // Fresh 20, batch 20v: the conclusion gave Kickoff's tasks, the answer written from it left both out; batch 20w:
    // written again, Notekea launch's tasks landed under Retro October: a note the answer leaves out keeps them out.
    @Test
    fun `a task found and drafted, none of whose words the answer says, is lost`() {
        val call = listOf(
            "read \"Kickoff\":\n- [ ] Ana: draft the announcement\n- [x] Luis: set up the release builds",
            "read \"Notekea launch\":\n- [ ] Record a demo video"
        )

        val drafted =
            "Kickoff: Ana is to draft the announcement; Luis set up release builds. The launch " +
                "is planned for mid-November with Marta."

        val spanish =
            "Kickoff: Ana redacta el anuncio; Luis preparó las versiones. El lanzamiento se planea " +
                "para mediados de noviembre con Marta."

        assertEquals(
            expected = listOf(
                listOf(
                    "Ana: draft the announcement (a task of Kickoff)",
                    "Luis: set up the release builds (a task of Kickoff)"
                ),
                listOf("Luis: set up the release builds (a task of Kickoff)"),
                emptyList()
            ),
            actual = listOf(
                AnswerFacts.lost(drafted, call, "Kickoff: the launch is planned for mid-November with Marta."),
                AnswerFacts.lost(drafted, call, "Kickoff: Ana drafts the announcement, planned with Marta."),
                AnswerFacts.lost(drafted, call, spanish)
            )
        )
    }

    // Fresh 20, batch 20y: Kickoff's own "[[Notekea launch]] tracks it" counted as telling of that note.
    @Test
    fun `a task of a note the answer only links is not lost`() {
        val call = listOf("read \"Notekea launch\":\n- [ ] Record a demo video")
        val drafted = "Kickoff: the launch is planned for mid-November. Record a demo video."

        assertEquals(
            expected = listOf(
                emptyList(),
                listOf("Record a demo video (a task of Notekea launch)")
            ),
            actual = listOf(
                "Kickoff: the launch is planned for mid-November; [[Notekea launch]] tracks it.",
                "Kickoff: Notekea launch is planned for mid-November."
            ).map { AnswerFacts.lost(conclusion = drafted, found = call, answer = it) }
        )
    }

    @Test
    fun `the dates and figures drafted and found, missing from the answer, are lost, said in other words they are not`() {
        assertEquals(
            expected = listOf(
                listOf("2026-11-20", "2026-11-05", "1,550"),
                emptyList(),
                emptyList()
            ),
            actual = listOf(
                AnswerFacts.lost(conclusion, found, "Write the announcement 2026-10-30 is overdue."),
                AnswerFacts.lost(conclusion, found, SPANISH),
                AnswerFacts.lost(ZEROS, listOf("09:30; 0.75"), "At 09:30, for 0.75.")
            )
        )
    }

    @Test
    fun `an answer that lost a drafted date is written again once, a not found or worse second keeping the first`() =
        runTest {
            val seconds = listOf(BETTER, AnswerPrompt.NOT_FOUND, "No task is dated at all.")

            val answers = seconds.map { second ->
                answerOf(first = "No task is dated.", second = second)
            }

            assertEquals(
                expected = listOf(
                    BETTER to 1,
                    "No task is dated." to 1,
                    "No task is dated." to 1
                ),
                actual = answers
            )
        }

    // A not found answer from what was said to answer leaves the move's own (suite3 26, batch 17h), never asked again.
    @Test
    fun `a not found answer, or one that keeps every fact, is not written again`() = runTest {
        assertEquals(
            expected = listOf(conclusion to 0, AnswerPrompt.NOT_FOUND to 0, BETTER to 0),
            actual = listOf(
                answerOf(first = AnswerPrompt.NOT_FOUND, second = BETTER),
                answerOf(first = AnswerPrompt.NOT_FOUND, second = BETTER, answers = "maybe"),
                answerOf(first = BETTER, second = "No task is dated.")
            )
        )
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
                messages.first().text.startsWith(prefix = "Say how much") -> {
                    answers
                }

                last.startsWith(prefix = AGAIN) -> {
                    told++
                    second
                }

                else -> {
                    first
                }
            }
        }

        val answer = AgentFinalAnswer(llmEngine = engine).written(
            task = "tengo algo pendiente con fecha?",
            found = foundOf(*found.toTypedArray()),
            summary = conclusion,
            memory = emptyList(),
            onText = {}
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
            AnswerFacts.lost(
                conclusion = drafted,
                found = listOf("Trip to Lisbon: book the flights with Marta"),
                answer = "Book the flights with Marta: still open.",
                task = task
            )
        }

        assertEquals(
            expected = listOf(emptyList(), listOf("Lisbon"), listOf("Lisbon")),
            actual = lost
        )
    }

    // The review of 2026-12-16: a note Ana found by a search was lost from every answer with no "semana" in it.
    @Test
    fun `a note's name inside another word names no note`() {
        val lost = listOf("Esta semana hay pan.", "Llamar a Ana.").map { conclusion ->
            AnswerFacts.notesLost(
                conclusion = conclusion,
                found = listOf("read \"Ana\" (2 words):\nMi vecina."),
                answer = "Hay pan mañana."
            )
        }

        assertEquals(
            expected = listOf(emptyList(), listOf("Ana")),
            actual = lost
        )
    }

    private companion object {
        const val AGAIN = "Your answer left out"
        const val ZEROS = "Opens at 09:30, 0.75 a ticket."
        const val SPANISH =
            "Vencidas: el 30 de octubre y el 20 de noviembre, desde el 5; quedan 1.550."
        const val BETTER =
            "Overdue: the announcement (2026-10-30), the flights (2026-11-20, from 2026-11-05); 1,550 left."
    }
}
