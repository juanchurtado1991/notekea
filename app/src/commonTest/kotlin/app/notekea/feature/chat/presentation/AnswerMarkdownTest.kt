package app.notekea.feature.chat.presentation

import app.notekea.feature.chat.domain.TurnOutcome
import app.notekea.feature.chat.presentation.model.AnswerMarkdown
import app.notekea.feature.chat.presentation.model.ChatPreviewData
import app.notekea.feature.chat.presentation.model.ChatStep
import app.notekea.feature.chat.presentation.viewmodel.changedBy
import kotlin.test.Test
import kotlin.test.assertEquals

class AnswerMarkdownTest {
    @Test
    fun `a citation of a source is inline content, and any other bracket, a link or code stays as written`() {
        val shown = AnswerMarkdown.of(
            "**Mix** it [1], see [[Recipes/Arepas|Arepas]] [7] and [2](https://example.com)\n```\na[1]\n```",
            setOf(1, 2),
            false
        )

        assertEquals(
            "**Mix** it [\\[1\\]](inline:citation:1), see **Arepas** [7] and [2](https://example.com)\n" +
                "```\na[1]\n```",
            shown
        )
    }

    @Test
    fun `a citation glued to a word is drawn, an index of code is not`() {
        val shown = AnswerMarkdown.of(
            "On the coast[1] and iOS[1], see my_list[1] and `a[1]`.",
            setOf(1),
            false
        )

        assertEquals(
            "On the coast[\\[1\\]](inline:citation:1) and iOS[\\[1\\]](inline:citation:1), see my_list[1] " +
                "and `a[1]`.",
            shown
        )
    }

    @Test
    fun `the caret follows the text being written, and never inside a block of code still open`() {
        val written = AnswerMarkdown.of("Rest it ", emptySet(), true)

        val code = AnswerMarkdown.of(
            "```kotlin\nval a",
            emptySet(),
            true
        )

        assertEquals(listOf("Rest it[​](inline:caret)", "```kotlin\nval a"), listOf(written, code))
    }

    @Test
    fun `a fence of the other character does not close a block of code, and an embed's name loses its mark`() {
        val text = "```\n~~~\n[[Not a link]]\n```\nSee ![[Arepas]]."

        assertEquals("```\n~~~\n[[Not a link]]\n```\nSee **Arepas**.", AnswerMarkdown.of(text, emptySet(), false))
    }

    @Test
    fun `an answer remembers each step it left, once, and none after it is done`() {
        val asked = ChatPreviewData.writing.copy(step = ChatStep.PLANNING)

        val entry = asked
            .changedBy { it.copy(step = ChatStep.WORKING) }
            .changedBy { it.copy(answer = "same step") }
            .changedBy { it.copy(step = ChatStep.WRITING) }
            .changedBy { it.copy(outcome = TurnOutcome.ANSWERED) }
            .changedBy { it.copy(step = ChatStep.COMPOSING) }

        assertEquals(listOf(ChatStep.PLANNING, ChatStep.WORKING, ChatStep.WRITING), entry.passed)
    }
}
