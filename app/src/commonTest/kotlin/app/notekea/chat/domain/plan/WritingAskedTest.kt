package app.notekea.chat.domain.plan

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Twelve lists said each in its own way whether the person asks for something written, and disagreed on plain
 * requests (the audit of 2026-12-16): the web's work then had no tool to write with. One place says it now.
 */
class WritingAskedTest {
    @Test
    fun `asked for a note or words kept, something is to be written`() {
        val asked = listOf(
            "research basil pruning and draft a note about it",
            "créame una nota sobre ranas",
            "look up ramen online and create a page for it",
            "look up the best soil for ferns and jot it down",
            "busca la mejor tierra para helechos y anota la mejor",
            "ok guárdalo",
            "resume https://a.org/b.html en una nota",
            "find cheap flights and add them to my trip"
        )

        assertEquals(
            expected = emptyList(),
            actual = asked.filterNot { WritingAsked.isIn(task = it) }
        )
    }

    @Test
    fun `a question, or an answer only laid out, writes nothing`() {
        val asked = listOf(
            "search the web for how to keep basil from flowering",
            "how to add a column in excel",
            "busca en internet como hacer masa madre",
            "what does my note about frogs say?",
            "search for laptops and put them in a table",
            "el proyecto apunta a marzo?"
        )

        assertEquals(
            expected = emptyList(),
            actual = asked.filter { WritingAsked.isIn(task = it) }
        )
    }
}
