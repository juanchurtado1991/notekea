package app.notekea.core.domain.markdown

import app.notekea.core.memory.domain.SiteLine
import app.notekea.core.notes.domain.CardLine
import kotlin.test.Test
import kotlin.test.assertEquals

/** A line of a hundred thousand characters, a person's or a page's, is read as a short one is. */
class LongLineTest {
    @Test
    fun `the marks of a line are read however many it has`() {
        val quotes = ">".repeat(LONG)
        val rule = "-".repeat(LONG)
        val reading = ReadingMarkdown()

        assertEquals(
            listOf<Any?>("Eggs", quotes, quotes, quotes, "Eggs", "x", true, "$quotes[!tip]\n$quotes", "Eggs", true),
            listOf(
                LineMarks.of("$quotes- Eggs").text,
                ListLine.of("$quotes- Eggs").prefix,
                MarkdownSyntax.QUOTE_PREFIX.find("$quotes- Eggs")?.value,
                MarkdownSyntax.LIST_ITEM
                    .find("$quotes- Eggs")
                    ?.groupValues
                    ?.get(index = 1),
                MarkdownSyntax.QUOTE_MARKS.replace("$quotes Eggs", ""),
                MarkdownSyntax.TASK_LINE
                    .find("$quotes- [x] Eggs")
                    ?.groupValues
                    ?.get(index = 1),
                MarkdownSyntax.RULE_LINE.matches(rule),
                reading.prepare("$quotes[!tip]"),
                reading.unquoted("$quotes Eggs", LONG),
                InlineMarks.isWords("\"".repeat(LONG) + "Eggs", "\"")
            )
        )
    }

    @Test
    fun `code, links in a row, addresses and a card's schedule are read however long they are`() {
        val code = "a\nb".repeat(LONG)
        val parts = ".b".repeat(LONG)
        val schedule = CardLine.SCHEDULE_OPEN + "!2026-10-21,3,250".repeat(LONG / 10) + CardLine.SCHEDULE_CLOSE

        assertEquals(
            listOf<Any?>(code, true, true, "https://a$parts", emptyList<String>(), true),
            listOf(
                MarkdownPatterns.codeOf("`$code`"),
                MarkdownPatterns.linksAlone("\\s|,").matches("[[a]], ".repeat(LONG / 10)),
                WebAddress.BRACKETED_ANY.matches("<a@a$parts>"),
                WebAddress.completed("a$parts"),
                SiteLine.namedIn("a$parts"),
                CardLine.isSchedule(schedule)
            )
        )
    }

    private companion object {
        const val LONG = 100_000
    }
}
