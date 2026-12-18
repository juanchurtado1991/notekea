package app.notekea.chat.domain

import app.notekea.chat.domain.prompt.FoundAnswerPrompt
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The answer's instructions carry no example figures: the 4B and the 9B wrote "(17 of 24 read, 7 left)", the
 * example the prompt gave, into their answers as if it were a source (the web's evaluation, 2026-11-16). A page is
 * cited by its link, not "page 1", and is not called a note (the third run: "las notas no contienen…" of pages read).
 */
class FoundAnswerPromptTest {
    @Test
    fun `the answer is asked for with no example figures, and a page cited by its link`() {
        val asked = FoundAnswerPrompt
            .answer(
                task = "what is the population of Lisbon?",
                found = listOf("fetch https://en.wikipedia.org/wiki/Lisbon: 545,000 within the city limits")
            ).joinToString(separator = "\n") { it.text }

        assertEquals(
            expected = listOf(false, true, true, true),
            actual = listOf(
                "17 of 24" in asked,
                "Markdown link to its whole address" in asked,
                "never \"page 1\"" in asked,
                "A page read is a page, not a note." in asked
            )
        )
    }

    // The role-play of 2026-11-16: the 9B's answer began "Nota: la conclusión anterior incluye…" and listed its
    // steps; the answer is asked for alone.
    @Test
    fun `the answer is asked for alone, with no note about the conclusion and no steps`() {
        val asked = FoundAnswerPrompt
            .answer(
                task = "qué piezas necesito para un riego por goteo",
                found = listOf("fetch https://kafinternacional.com: cintas de goteo, goteros, estacas"),
                conclusion = "Cintas, goteros, conectores y válvulas."
            ).joinToString(separator = "\n") { it.text }

        assertEquals(
            expected = listOf(true, true),
            actual = listOf(
                "never a note about your conclusion, nor the steps" in asked,
                "leaves the rest out without saying so" in asked
            )
        )
    }

    // Batch 12 (2026-12-12): "resumen rapido" of the October meetings, drafted with Stone & Co and each date, was
    // written again without them; the answer keeps every fact of the conclusion the found text backs.
    @Test
    fun `the answer keeps every fact of the conclusion the found text backs`() {
        val asked = FoundAnswerPrompt
            .answer(
                task = "de que hablamos en las reuniones de octubre?",
                found = listOf("read Meetings/Vendor call: date: 2026-10-22, vendor: Stone & Co."),
                conclusion = "Vendor call (2026-10-22): Stone & Co, quartz counters."
            ).joinToString(separator = "\n") { it.text }

        val rule = "keeps every fact of it the found text backs, its names, dates and figures"

        assertEquals(
            expected = true,
            actual = rule in asked
        )
    }

    // Batch 15 (2026-12-12): "cuanto llevo gastado en viajes" was answered 450 without the 2000 planned beside it,
    // and "is the kitchen still on hold" without what it waits for; the answer gives what its note writes of it.
    @Test
    fun `the answer gives what the note of the fact asked writes of it`() {
        val asked = FoundAnswerPrompt
            .answer(
                task = "how much have I spent on travel?",
                found = listOf("read Budget 2026: | Travel | 2000 | 450 |")
            ).joinToString(separator = "\n") { it.text }

        assertEquals(
            expected = true,
            actual = "asks for one fact, give with it what its note writes of it" in asked
        )
    }

    // Fresh 9 (2026-12-18): "which note has the counters quote?" was answered with Vendor call's name and the kitchen
    // note that links to it, never Stone & Co, the quartz or the six weeks Vendor call writes.
    @Test
    fun `a note asked for is given with what that note itself writes of the thing`() {
        val asked = FoundAnswerPrompt
            .answer(
                task = "which note has the counters quote?",
                found = listOf(
                    "read Meetings/Vendor call: vendor: Stone & Co. Quartz counters, six weeks.",
                    "read Projects/Kitchen renovation: Quotes are in [[Meetings/Vendor call]]."
                ),
                conclusion = "The note Meetings/Vendor call contains the counters quote."
            ).joinToString(separator = "\n") { it.text }

        val rule = "when the fact asked is which note holds something, what that note itself " +
            "writes of it, not only a note that points to it"

        assertEquals(
            expected = true,
            actual = rule in asked
        )
    }
}
