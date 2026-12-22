package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** One reading of what opens a line, for every reader outside the editor. */
class LineMarksTest {
    private fun read(line: String): List<Any?> = LineMarks.of(line = line).run {
        listOf(indent, quoteDepth, isCallout, headingLevel, marker, taskState, isTableRow, text)
    }

    @Test
    fun `a line's marks are told apart from its words`() {
        assertEquals(
            listOf(
                listOf("", 0, false, 2, "", null, false, "Rent ##"),
                listOf("  ", 0, false, 0, "-", ' ', false, "Buy milk"),
                listOf("", 2, false, 0, "12.", '/', false, "Half done"),
                listOf("", 1, true, 0, "", null, false, "Title"),
                listOf("\t", 0, false, 0, "", null, true, "a | b |"),
                listOf("", 0, false, 0, "*", null, false, ""),
                listOf("", 0, false, 0, "", null, false, "#tag and *emphasis*"),
                listOf("", 0, false, 0, "", null, false, "1234567890. ten digits")
            ),
            listOf(
                "## Rent ##",
                "  - [ ] Buy milk",
                ">> 12. [/] Half done",
                "> [!note]- Title",
                "\t| a | b |",
                "*",
                "#tag and *emphasis*",
                "1234567890. ten digits"
            ).map(::read)
        )
    }

    @Test
    fun `a heading's title loses its closing marks, a box and a block start where they are written`() {
        val heading = LineMarks.of("### C# ###")
        val task = LineMarks.of("> - [x] Done")

        assertEquals(
            listOf("C#", true, true, 2, 4, 8),
            listOf(
                heading.headingTitle,
                task.isDone,
                task.isCheckbox,
                task.blockStart,
                task.boxStart,
                task.textStart
            )
        )
    }

    @Test
    fun `only a heading or a tag that opens the line is a mark, not a tag after a marker, a box or a pipe`() {
        assertEquals(
            listOf(true, true, true, false, false, false, false, false, false),
            listOf(
                "# Plan",
                "#trip notes",
                "  #trip",
                "#1 priority",
                "##x",
                "- [ ] #task Buy milk",
                "- #urgent call the plumber",
                "| #rent | 870 |",
                "> # Quoted"
            ).map { LineMarks.of(it).isHeadingOrTag }
        )
    }

    @Test
    fun `a bullet's words keep a task's box, and a numbered, quoted or empty item has none`() {
        assertEquals(
            listOf("Ana is my sister", "[ ] Buy milk", "Tea", null, null, null, null),
            listOf("+ Ana is my sister", "- [ ] Buy milk", "  * Tea", "1. One", "> - Quoted", "- ", "Plain")
                .map { LineMarks.of(it).bulletText }
        )
    }

    // A model writes a box close to its words; a link's text right after a marker stays a link (third review).
    @Test
    fun `a loose box needs no gap, but a box with a parenthesis right after it is a link's text`() {
        assertEquals(
            listOf(
                ' ' to "Buy milk",
                'x' to "Buy eggs",
                null to "[X](https://x.com) launch",
                null to "[ ]Buy milk"
            ),
            listOf(
                LineMarks.of("- [ ]Buy milk", false),
                LineMarks.of("- [x] Buy eggs", false),
                LineMarks.of("- [X](https://x.com) launch", false),
                LineMarks.of("- [ ]Buy milk")
            ).map {
                it.taskState to it.text
            }
        )
    }

    // The third review of 2026-12-20: LineMarks, CalloutParser and the editor read a callout's header by one rule.
    @Test
    fun `a callout's header has a type with no space, as the callout parser reads it`() {
        val lines = listOf("> [!tip]- Soak", "> [!my-type]", "> [!]", "> [!two words]")

        assertEquals(
            listOf(true, true, false, false),
            lines.map { LineMarks.of(it).isCallout }
        )

        assertEquals(
            lines.map { LineMarks.of(it).isCallout },
            lines.map {
                CalloutParser().header(line = it.drop(2)) != null
            }
        )
    }

    // The seventh review of 2026-12-20: "a line of marks only" read past LineMarks' one mark, so `**Rent**` and
    // `- **Rent**` opened no line; a mention there has its capital from the line's start.
    @Test
    fun `only marks open a line before its words, nested and inline ones too, digits alone are a word`() {
        val lines = listOf(
            "**",
            "- **",
            "1. *",
            "- - ",
            "...",
            ")",
            "#######",
            "- [x]",
            "|",
            "> [!note]",
            "- 1. *",
            "12345",
            "1.5 kg",
            "Rent"
        )

        assertEquals(
            List(size = 11) { true } + listOf(false, false, false),
            lines.map { LineMarks.isOnlyMarks(it) }
        )
    }

    // The seventh review of 2026-12-20: escaped and unescaped called each other once per backslash, and a long run
    // of them overflowed the stack.
    @Test
    fun `ten thousand backslashes before a mark are read and written back in one pass`() {
        val words = "\\".repeat(n = 10_000) + "- x"
        val escaped = LineMarks.escaped(words)

        assertEquals(
            listOf(words.length + 1, words),
            listOf(escaped.length, LineMarks.unescaped(escaped))
        )
    }

    // The eighth review of 2026-12-20: the loop over a run of backslashes dropped a backslash wherever it stood, so
    // `\1. Step` read as `1. Step`; only one where [LineMarks.escaped] writes it, past the digits, is read away.
    @Test
    fun `a backslash escaped would not have written stays, so words read back as stored`() {
        val words = listOf("\\1. Step", "1\\2. x", "\\ - x", "1\\. Step", "\\- x")

        assertEquals(
            listOf("\\1. Step", "1\\2. x", "\\ - x", "1. Step", "- x"),
            words.map { LineMarks.unescaped(it) }
        )

        assertEquals(
            words,
            words.map { LineMarks.unescaped(LineMarks.escaped(it)) }
        )
    }

    // The seventh review of 2026-12-20: a clip's headings were found as written, `## Pages` and nothing else.
    @Test
    fun `a heading is found as a heading reads, spaces and closing marks too, never quoted or indented`() {
        val lines = listOf(
            "## Pages",
            "##  Pages",
            "## Pages ##",
            "##\tPages",
            "## Pages\r",
            "### Pages",
            "  ## Pages",
            "> ## Pages",
            "## Pagesx"
        )

        assertEquals(
            List(size = 5) { true } + List(4) { false },
            lines.map { LineMarks.isHeadingLine(it, "## Pages") }
        )

        assertEquals(
            2..10,
            LineMarks.headingLineIn("a\n## Pages\r\nb", "## Pages")
        )
    }
}
