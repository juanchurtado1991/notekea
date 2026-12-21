package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerCitations
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerCitationsTest {
    private val read = listOf("Ingredients", "Steps", "Serving").mapIndexed { index, heading ->
        AnswerSource(
            number = index + 1,
            note = RelativePath(value = "Recipes/Arepas.md"),
            headingPath = listOf(heading),
            range = index * 10 until index * 10 + 5,
            text = heading
        )
    }

    @Test
    fun `the cited excerpts are numbered again in the order they appear, and only they are sources`() {
        val answer = AnswerCitations.of(
            text = "Rest it five minutes [2]. Mix flour and water [3][2].",
            read = read
        )

        assertEquals(
            expected = "Rest it five minutes [1]. Mix flour and water [2] [1]." to listOf("Steps", "Serving"),
            actual = answer.text to answer.sources.map { it.text }
        )

        assertEquals(
            expected = listOf(1, 2),
            actual = answer.sources.map { it.number }
        )
    }

    @Test
    fun `a citation of an excerpt that was not given is dropped, with the space before it`() {
        val answer = AnswerCitations.of(text = "Mix flour [7], then water [1].", read = read)

        assertEquals(
            expected = "Mix flour, then water [1]." to 1,
            actual = answer.text to answer.sources.size
        )
    }

    // Review 2026-12-11: in a stopped answer, "args[1]" became "args [1]" with a source, and "list[0]" lost its "[0]".
    @Test
    fun `an index of a name only code writes, a zero or one in code is no citation`() {
        val code = "Use my_list[1], \$args[1] and list[0], or `read[2]`,"
        val answer = AnswerCitations.of(text = "$code as the steps say [2].", read = read)

        assertEquals(
            expected = "$code as the steps say [1]." to listOf("Steps"),
            actual = answer.text to answer.sources.map { it.text }
        )
    }

    // A citation glued to a plain word was left out of the count while the chat still drew it: "coast[1]" showed the
    // third excerpt, renumbered 1 (code review of the replay, 2026-12-21).
    @Test
    fun `a citation glued to a plain word is counted and renumbered like any other`() {
        val answer = AnswerCitations.of(text = "Lima [3]. It is on the coast[1].", read = read)

        assertEquals(
            expected = "Lima [1]. It is on the coast [2]." to listOf("Serving", "Ingredients"),
            actual = answer.text to answer.sources.map { it.text }
        )
    }

    // Names prose writes with a capital inside, digits, or dots are words, not code: "iOS[1]" and "the 1990s[2]" were
    // drawn as plain text and lost their sources (code review of the replay, 2026-12-21).
    @Test
    fun `a citation glued to a name with capitals, digits or dots is counted`() {
        val answer = AnswerCitations.of(
            text = "Runs on iOS[3] since the 1990s[1], e.g.[3]",
            read = read
        )

        assertEquals(
            expected = "Runs on iOS [1] since the 1990s [2], e.g. [1]" to listOf("Serving", "Ingredients"),
            actual = answer.text to answer.sources.map { it.text }
        )
    }
}
