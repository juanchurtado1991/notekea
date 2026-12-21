package app.notekea.chat.presentation

import app.notekea.chat.presentation.model.AnswerMarkdown
import app.notekea.chat.presentation.model.ChatPreviewData
import app.notekea.chat.presentation.model.ChatStep
import app.notekea.chat.presentation.viewmodel.changedBy
import kotlin.test.Test
import kotlin.test.assertEquals

/** The chat draws the Markdown the model writes and lists the steps an answer left (the smoke of 2026-11-13). */
class AnswerMarkdownTest {
    @Test
    fun `a citation of a source is inline content, and any other bracket, a link or code stays as written`() {
        val shown = AnswerMarkdown.of(
            text = "**Mix** it [1], see [[Recipes/Arepas|Arepas]] [7] and [2](https://example.com)\n```\na[1]\n```",
            numbers = setOf(1, 2),
            isWriting = false
        )

        assertEquals(
            expected = "**Mix** it [\\[1\\]](inline:citation:1), see **Arepas** [7] and [2](https://example.com)\n" +
                "```\na[1]\n```",
            actual = shown
        )
    }

    // The answer check's rule: one glued to a plain word is drawn, an index of a name written as code or one in
    // inline code is not (code review of the replay, 2026-12-21).
    @Test
    fun `a citation glued to a word is drawn, an index of code is not`() {
        val shown = AnswerMarkdown.of(
            text = "On the coast[1] and iOS[1], see my_list[1] and `a[1]`.",
            numbers = setOf(1),
            isWriting = false
        )

        assertEquals(
            expected = "On the coast[\\[1\\]](inline:citation:1) and iOS[\\[1\\]](inline:citation:1), see my_list[1] and `a[1]`.",
            actual = shown
        )
    }

    @Test
    fun `the caret follows the text being written, and never inside a block of code still open`() {
        val written = AnswerMarkdown.of(text = "Rest it ", numbers = emptySet(), isWriting = true)

        val code = AnswerMarkdown.of(
            text = "```kotlin\nval a",
            numbers = emptySet(),
            isWriting = true
        )

        assertEquals(
            expected = listOf("Rest it[​](inline:caret)", "```kotlin\nval a"),
            actual = listOf(written, code)
        )
    }

    @Test
    fun `a fence of the other character does not close a block of code, and an embed's name loses its mark`() {
        val text = "```\n~~~\n[[Not a link]]\n```\nSee ![[Arepas]]."

        assertEquals(
            expected = "```\n~~~\n[[Not a link]]\n```\nSee **Arepas**.",
            actual = AnswerMarkdown.of(text = text, numbers = emptySet(), isWriting = false)
        )
    }

    @Test
    fun `an answer remembers each step it left, once, and none after it is done`() {
        val asked = ChatPreviewData.writing.copy(step = ChatStep.PLANNING)

        val entry = asked
            .changedBy { it.copy(step = ChatStep.WORKING) }
            .changedBy { it.copy(answer = "same step") }
            .changedBy { it.copy(step = ChatStep.WRITING) }
            .changedBy { it.copy(step = ChatStep.DONE) }
            .changedBy { it.copy(step = ChatStep.COMPOSING) }

        assertEquals(
            expected = listOf(ChatStep.PLANNING, ChatStep.WORKING, ChatStep.WRITING),
            actual = entry.passed
        )
    }
}
