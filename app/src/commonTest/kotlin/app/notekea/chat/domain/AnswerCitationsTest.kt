package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerCitations
import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.core.notes.domain.RelativePath
import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerCitationsTest {
    private val read = listOf("Ingredients", "Steps", "Serving").mapIndexed { index, heading ->
        AnswerSource(
            index + 1,
            RelativePath("Recipes/Arepas.md"),
            listOf(heading),
            index * 10 until index * 10 + 5,
            heading
        )
    }

    @Test
    fun `the cited excerpts are numbered again in the order they appear, and only they are sources`() {
        val answer = AnswerCitations.of(
            "Rest it five minutes [2]. Mix flour and water [3][2].",
            read
        )

        assertEquals(
            "Rest it five minutes [1]. Mix flour and water [2] [1]." to listOf("Steps", "Serving"),
            answer.text to answer.sources.map { it.text }
        )

        assertEquals(
            listOf(1, 2),
            answer.sources.map { it.number }
        )
    }

    @Test
    fun `a citation of an excerpt that was not given is dropped, with the space before it`() {
        val answer = AnswerCitations.of("Mix flour [7], then water [1].", read)

        assertEquals(
            "Mix flour, then water [1]." to 1,
            answer.text to answer.sources.size
        )
    }

    @Test
    fun `a name that starts with a dot keeps the space before it, beside a citation or not`() {
        val answer = AnswerCitations.of("Edit the .gitignore [2] .\nThen [7] .env , as ... said [1] !", read)

        assertEquals(
            "Edit the .gitignore [1].\nThen .env , as ... said [2]!",
            answer.text
        )
    }

    // Review 2026-12-11: in a stopped answer, "args[1]" became "args [1]" with a source, and "list[0]" lost its "[0]".
    @Test
    fun `an index of a name only code writes, a zero or one in code is no citation`() {
        val code = "Use my_list[1], \$args[1] and list[0], or `read[2]`,"
        val answer = AnswerCitations.of("$code as the steps say [2].", read)

        assertEquals(
            "$code as the steps say [1]." to listOf("Steps"),
            answer.text to answer.sources.map { it.text }
        )
    }

    // A citation glued to a plain word was left out of the count while the chat still drew it: "coast[1]" showed the
    // third excerpt, renumbered 1 (code review of the replay, 2026-12-21).
    @Test
    fun `a citation glued to a plain word is counted and renumbered like any other`() {
        val answer = AnswerCitations.of("Lima [3]. It is on the coast[1].", read)

        assertEquals(
            "Lima [1]. It is on the coast [2]." to listOf("Serving", "Ingredients"),
            answer.text to answer.sources.map { it.text }
        )
    }

    // Names prose writes with a capital inside, digits, or dots are words, not code: "iOS[1]" and "the 1990s[2]" were
    // drawn as plain text and lost their sources (code review of the replay, 2026-12-21).
    @Test
    fun `a citation glued to a name with capitals, digits or dots is counted`() {
        val answer = AnswerCitations.of(
            "Runs on iOS[3] since the 1990s[1], e.g.[3]",
            read
        )

        assertEquals(
            "Runs on iOS [1] since the 1990s [2], e.g. [1]" to listOf("Serving", "Ingredients"),
            answer.text to answer.sources.map { it.text }
        )
    }

    @Test
    fun `brackets and lines around a citation stay whole, and brackets of one dropped go with it`() {
        val answer = AnswerCitations.of("Mix flour ([3]).\n[2] Rest it ([7]).\nServe ([8][9]) hot.", read)

        assertEquals(
            "Mix flour ([1]).\n[2] Rest it.\nServe hot.",
            answer.text
        )
    }
}
