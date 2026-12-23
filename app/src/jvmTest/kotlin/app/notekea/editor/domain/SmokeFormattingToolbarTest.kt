package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.relativeTo
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The formatting toolbar smoke cases on the practice note: each case's steps are applied with the toolbar's formatter,
 * in the guide's order, against the file the Playground Vault gets. Placeholders are the app's English ones.
 */
class SmokeFormattingToolbarTest {
    private val practice = File(SMOKE_NOTE).readText()

    @Test
    fun `1_17-02 headings toggle and resize, bold and italic wrap and unwrap, bold alone inserts text to type over`() {
        val steps = FormattingSteps(practice)

        val headings = listOf(1, 1, 2).map { level ->
            steps.atLineOf(
                "Weekend arepas",
                FormatAction.Line(LineStyle.Heading(level), HEADING)
            )

            steps.lineWith("Weekend arepas")
        }

        steps.select("corn flour", BOLD)

        val bold = steps.lineWith("corn flour")

        steps.select("corn flour", BOLD)

        steps.select(
            "fresh",
            FormatAction.Wrap(MarkdownSyntax.ITALIC, "italic text")
        )

        steps.at(
            practice.indexOf('\n'),
            BOLD
        )

        val inserted = steps.selected()
        steps.type("soft")

        assertEquals(
            listOf(
                listOf("# Weekend arepas", "Weekend arepas", "## Weekend arepas"),
                listOf(
                    "Buy **corn flour**",
                    "Buy corn flour",
                    "Buy *fresh* cheese"
                ),
                listOf(
                    "bold text",
                    "Plain text to format with the toolbar: nothing below is Markdown yet.**soft**"
                )
            ),
            listOf(
                headings,
                listOf(bold, steps.lineWith("corn flour"), steps.lineWith("cheese")),
                listOf(inserted, steps.lineWith("Plain text"))
            )
        )
    }

    @Test
    fun `1_17-02 with the cursor in a word, bold makes it bold and takes it off again`() {
        val steps = FormattingSteps(practice)

        steps.at(
            steps.text.indexOf(string = "beans") + 2,
            BOLD
        )

        val bold = steps.lineWith("beans")

        steps.at(
            steps.text.indexOf(string = "beans") + 2,
            BOLD
        )

        assertEquals(
            "Soak the **beans**" to "Soak the beans",
            bold to steps.lineWith("beans")
        )
    }

    @Test
    fun `1_17-03 the three lines become a checklist, a numbered list, bullets and a checklist again`() {
        val lines = "Buy corn flour\nBuy fresh cheese\nSoak the beans"
        val steps = FormattingSteps(practice)

        val results = listOf(
            CHECKLIST,
            FormatAction.Line(LineStyle.Numbered, ITEM),
            BULLETS,
            CHECKLIST
        ).map { action ->
            steps.select(
                steps.text.substring(
                    steps.rangeOfLines("corn flour", "beans")
                ),
                action
            )

            steps.text.substring(
                steps.rangeOfLines("corn flour", "beans")
            )
        }

        assertEquals(
            listOf(
                "- [ ] Buy corn flour\n- [ ] Buy fresh cheese\n- [ ] Soak the beans",
                "1. Buy corn flour\n2. Buy fresh cheese\n3. Soak the beans",
                "- Buy corn flour\n- Buy fresh cheese\n- Soak the beans",
                "- [ ] Buy corn flour\n- [ ] Buy fresh cheese\n- [ ] Soak the beans"
            ),
            results
        )

        assertEquals(
            true,
            practice.contains(lines)
        )
    }

    @Test
    fun `1_17-04 coffee links to Café con leche, keeping coffee as the label`() {
        val notePaths = File(PLAYGROUND_SOURCE)
            .walkTopDown()
            .filter {
                it.isFile &&
                    it.extension == "md" &&
                    ".obsidian" !in it.path &&
                    ".trash" !in it.path
            }.map {
                RelativePath(
                    it.relativeTo(File(PLAYGROUND_SOURCE)).invariantSeparatorsPath
                )
            }.toList() + RelativePath("Editor/Formatting practice.md")

        val path = RelativePath("Recipes/Café con leche.md")

        val target = LinkResolver(
            notePaths = notePaths
        ).wikiTarget(path, notePaths.last())

        val steps = FormattingSteps(practice)

        steps.select(
            "coffee",
            FormatAction.NoteLink(
                target,
                path,
                RelativePath("Editor/Formatting practice.md")
            )
        )

        assertEquals(
            "Fry the arepas in a hot pan and serve them with [[Café con leche|coffee]].",
            steps.lineWith("Fry")
        )
    }

    @Test
    fun `1_17-05 a web link takes the selected words, and a vault tag and a new one end the heading line`() {
        val steps = FormattingSteps(practice)

        steps.atLineOf(
            "Weekend arepas",
            FormatAction.Line(LineStyle.Heading(2), HEADING)
        )

        steps.select(
            "hot pan",
            FormatAction.WebLink("[hot pan](https://example.com)")
        )

        steps.at(
            steps.text.indexOf(string = "arepas\n") + "arepas".length,
            steps.tag("recipe")
        )

        steps.at(
            steps.cursor,
            steps.tag("weekend")
        )

        assertEquals(
            listOf(
                "Fry the arepas in a [hot pan](https://example.com) and serve them with coffee.",
                "## Weekend arepas #recipe #weekend "
            ),
            listOf(steps.lineWith("Fry"), steps.lineWith("Weekend"))
        )
    }

    @Test
    fun `1_17-06 the reminder becomes a folded warning and a tip is typed at the end`() {
        val steps = FormattingSteps(practice)

        steps.select(
            REMINDER,
            callout("warning", "Warning", true)
        )

        steps.at(
            steps.text.length,
            callout("tip", "Tip", false)
        )

        val placeholder = steps.selected()
        steps.type("Use a cast-iron pan")

        assertEquals(
            "Write here" to
                "\n\n> [!warning]- Warning\n> $REMINDER\n\n> [!tip] Tip\n> Use a cast-iron pan\n",
            placeholder to steps.text.substringAfter("coffee.")
        )
    }

    @Test
    fun `1_17-07 a 3 x 2 table, a kotlin code block, a divider and a quote each go on lines of their own`() {
        val steps = FormattingSteps(practice)

        steps.at(
            steps.text.length,
            FormatAction.Table(
                listOf("Column 1", "Column 2", "Column 3"),
                2,
                "Text"
            )
        )

        val header = steps.selected()

        steps.at(
            steps.text.length,
            // As the dialog of More › Code block puts it in the note.
            FormatAction.Embed(
                PieceText.write(
                    PieceContent.Code("kotlin", "code")
                )
            )
        )

        steps.at(steps.text.length, FormatAction.Divider)

        steps.at(
            steps.text.length,
            FormatAction.Line(LineStyle.Quote, "Quote")
        )

        assertEquals(
            Pair(
                "| Column 1 | Column 2 | Column 3 |\n| --- | --- | --- |\n" +
                    "| Text | Text | Text |\n| Text | Text | Text |\n\n```kotlin\ncode\n```\n\n---\n\n> Quote",
                "Column 1"
            ),
            Pair(steps.text.substringAfter("$REMINDER\n\n"), header)
        )
    }

    @Test
    fun `1_17-10 enter continues and ends a checklist, tab nests, backspace removes a marker, quotes continue`() {
        val steps = FormattingSteps(practice)

        steps.select(
            steps.text.substring(
                steps.rangeOfLines("corn flour", "beans")
            ),
            CHECKLIST
        )

        steps.atEndOf("Soak the beans", ListAction.NEW_ITEM)

        steps.type("Buy salt")
        steps.key(ListAction.NEW_ITEM)
        val emptyItem = steps.lineAtCursor()
        steps.key(ListAction.NEW_ITEM)
        val ended = steps.lineAtCursor()

        steps.atEndOf("Buy fresh cheese", ListAction.INDENT)

        val nested = steps.lineWith("cheese")
        steps.key(ListAction.OUTDENT)

        steps.at(
            steps.text.indexOf("Buy salt"),
            null
        )

        steps.key(ListAction.REMOVE_MARKER)

        steps.atEndOf(REMINDER, null)

        steps.select(
            REMINDER,
            callout("tip", "Tip", false)
        )

        steps.atEndOf(REMINDER, ListAction.NEW_ITEM)

        assertEquals(
            listOf(
                "- [ ] ",
                "",
                "  - [ ] Buy fresh cheese",
                "- [ ] Buy fresh cheese",
                "Buy salt",
                "> "
            ),
            listOf(
                emptyItem,
                ended,
                nested,
                steps.lineWith("cheese"),
                steps.lineWith("salt"),
                steps.lineAtCursor()
            )
        )
    }

    private fun callout(
        type: String,
        title: String,
        isFolded: Boolean
    ): FormatAction.Callout = FormatAction.Callout(
        type,
        title,
        "Write here",
        isFolded
    )

    companion object {
        private const val HEADING = "Heading"
        private const val ITEM = "Item"
        private const val PLAYGROUND_SOURCE = "../smoke-data/vaults/Personal Notes"
        private const val REMINDER = "Remember that the pan stays hot for a long time."
        private const val SMOKE_NOTE = "../smoke-data/notes/Formatting practice.md"
        private val BOLD = FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text")
        private val BULLETS = FormatAction.Line(LineStyle.Bullet, ITEM)
        private val CHECKLIST = FormatAction.Line(LineStyle.Checklist, "To do")
    }
}
