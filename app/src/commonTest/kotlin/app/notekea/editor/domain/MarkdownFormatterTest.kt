package app.notekea.editor.domain

import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.NoteLink
import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownFormatterTest {
    private val formatter = MarkdownFormatter()

    @Test
    fun `bold wraps the selection, unwraps it again, and inserts a placeholder to type over`() {
        assertEquals(
            listOf(
                "Mix **corn** flour" to "corn",
                "Mix corn flour" to "corn",
                "Mix **bold text** flour" to "bold text"
            ),
            listOf(
                apply("Mix corn flour", selected = "corn", action = BOLD),
                apply("Mix **corn** flour", selected = "corn", action = BOLD),
                apply("Mix  flour", cursor = 4, action = BOLD)
            )
        )
    }

    @Test
    fun `strikethrough, highlight and inline code wrap the selection and unwrap it again`() {
        val formats = listOf(
            FormatAction.Wrap(MarkdownSyntax.STRIKETHROUGH, "x") to "~~",
            FormatAction.Wrap(MarkdownSyntax.HIGHLIGHT, "x") to "==",
            FormatAction.Wrap(MarkdownSyntax.INLINE_CODE, "x") to "`"
        )

        assertEquals(
            formats.map { (_, mark) ->
                listOf("Mix ${mark}corn$mark flour" to "corn", "Mix corn flour" to "corn")
            },
            formats.map { (action, mark) ->
                listOf(
                    apply("Mix corn flour", selected = "corn", action = action),
                    apply("Mix ${mark}corn$mark flour", selected = "corn", action = action)
                )
            }
        )
    }

    @Test
    fun `with the cursor in a word bold formats the word, and a selection holding the marks is unwrapped`() {
        assertEquals(
            listOf(
                "Mix **corn** flour" to "corn",
                "Mix corn flour" to "corn",
                "Mix corn flour" to "corn",
                "Mix corn flour" to "corn"
            ),
            listOf(
                apply("Mix corn flour", cursor = 6, action = BOLD),
                apply("Mix **corn** flour", cursor = 8, action = BOLD),
                apply("Mix **corn** flour", selected = "**corn**", action = BOLD),
                apply(
                    "Mix *corn* flour",
                    cursor = 7,
                    action = FormatAction.Wrap(MarkdownSyntax.ITALIC, "x")
                )
            )
        )
    }

    @Test
    fun `italic does not take the stars of bold as its own`() {
        assertEquals(
            "Mix ***corn*** flour" to "corn",
            apply(
                "Mix **corn** flour",
                selected = "corn",
                action = FormatAction.Wrap(MarkdownSyntax.ITALIC, "x")
            )
        )
    }

    @Test
    fun `italic undoes itself on bold text, and only two stars read as bold alone`() {
        val italic = FormatAction.Wrap(MarkdownSyntax.ITALIC, "x")

        assertEquals(
            listOf(
                "Mix **corn** flour" to "corn",
                "Mix **corn** flour" to "corn",
                "Mix corn flour" to "corn",
                "Mix ***corn*** flour" to "corn"
            ),
            listOf(
                apply("Mix ***corn*** flour", selected = "corn", action = italic),
                apply("Mix ***corn*** flour", cursor = 9, action = italic),
                apply("Mix *corn* flour", selected = "corn", action = italic),
                apply("Mix **corn** flour", cursor = 8, action = italic)
            )
        )
    }

    @Test
    fun `list styles apply to every selected line, replace other lists, and come off when all have them`() {
        val lines = "Flour\nWater\nSalt"

        assertEquals(
            listOf(
                "- Flour\n- Water\n- Salt",
                "1. Flour\n2. Water\n3. Salt",
                "- [ ] Flour\n- [ ] Water\n- [ ] Salt",
                "Flour\nWater\nSalt"
            ),
            listOf(
                apply(
                    lines,
                    selected = lines,
                    action = FormatAction.Line(LineStyle.Bullet, "Item")
                ).first,
                apply(
                    "- Flour\n- Water\n- Salt",
                    selected = "- Flour\n- Water\n- Salt",
                    action = NUMBERED
                ).first,
                apply(
                    "1. Flour\n2. Water\n3. Salt",
                    selected = "1. Flour\n2. Water\n3. Salt",
                    action = CHECKLIST
                ).first,
                apply(
                    "- [ ] Flour\n- [ ] Water\n- [ ] Salt",
                    selected = "- [ ] Flour\n- [ ] Water\n- [ ] Salt",
                    action = CHECKLIST
                ).first
            )
        )
    }

    @Test
    fun `an empty line gets a checklist item to type over, a written line keeps the cursor on its text`() {
        assertEquals(
            listOf("Intro\n- [ ] To do" to "To do", "- [ ] Buy flour" to ""),
            listOf(
                apply("Intro\n", cursor = 6, action = CHECKLIST),
                apply("Buy flour", cursor = 3, action = CHECKLIST)
            )
        )
    }

    @Test
    fun `a heading replaces another level, and the same level removes it`() {
        assertEquals(
            listOf("## Arepas", "# Arepas", "Arepas"),
            listOf(
                apply("Arepas", cursor = 0, action = HEADING_2).first,
                apply(
                    "### Arepas",
                    cursor = 0,
                    action = FormatAction.Line(LineStyle.Heading(1), "Heading")
                ).first,
                apply("## Arepas", cursor = 0, action = HEADING_2).first
            )
        )
    }

    @Test
    fun `a callout sits on lines of its own, holding the selection or a placeholder to type over`() {
        val tip = FormatAction.Callout(
            "tip",
            "Tip",
            "Write here",
            false
        )

        val folded = tip.copy("faq", "Question", isFolded = true)

        assertEquals(
            listOf(
                "Intro\n\n> [!tip] Tip\n> Write here\n" to "Write here",
                "Intro\n\n> [!faq]- Question\n> Soak\n> overnight\n\nEnd" to ""
            ),
            listOf(
                apply("Intro", cursor = 5, action = tip),
                apply(
                    "Intro\nSoak\novernight\nEnd",
                    selected = "Soak\novernight",
                    action = folded
                )
            )
        )
    }

    @Test
    fun `a table and a divider are blocks too`() {
        assertEquals(
            listOf(
                "| A | B |\n| --- | --- |\n| Text | Text |\n| Text | Text |\n| Text | Text |\n" to
                    "A",
                "Intro\n\n---\n\n" to ""
            ),
            listOf(
                apply(
                    "",
                    cursor = 0,
                    action = FormatAction.Table(
                        listOf("A", "B"),
                        3,
                        "Text"
                    )
                ),
                apply("Intro", cursor = 5, action = FormatAction.Divider)
            )
        )
    }

    @Test
    fun `links to a note keep the selection as their label, web links select what is left to type`() {
        val link = FormatAction.NoteLink(
            "Arepas",
            RelativePath("Arepas.md"),
            RelativePath("Dinner.md")
        )

        assertEquals(
            listOf(
                "See [[Arepas]]" to "",
                "See [[Arepas|the recipe]]" to "",
                "Open [example](https://example.com)" to ""
            ),
            listOf(
                apply("See ", cursor = 4, action = link),
                apply("See the recipe", selected = "the recipe", action = link),
                apply(
                    "Open example",
                    selected = "example",
                    action = FormatAction.WebLink("[example](https://example.com)")
                )
            )
        )
    }

    // `[[C# notes]]` points to note "C" (the bug hunt, G4): such a name gets a link that reaches it.
    @Test
    fun `a link to a note whose name ends a wiki link early is a Markdown link from the open note`() {
        val link = FormatAction.NoteLink(
            "C# notes",
            RelativePath("Code/C# notes.md"),
            RelativePath("Daily/Today.md")
        )

        assertEquals(
            listOf(
                "See [C# notes](../Code/C%23%20notes.md)" to "",
                "See [the \\[draft\\]](../Code/C%23%20notes.md)" to ""
            ),
            listOf(
                apply("See ", cursor = 4, action = link),
                apply("See the [draft]", selected = "the [draft]", action = link)
            )
        )
    }

    @Test
    fun `a tag gets a space before it when needed and one after it, in place of the selection`() {
        assertEquals(
            listOf("Dinner #recipe ", "Dinner #weekend ", "Dinner #weekly-plan "),
            listOf(
                apply(
                    "Dinner",
                    cursor = 6,
                    action = FormatAction.Tag("recipe")
                ).first,
                apply(
                    "Dinner ",
                    cursor = 7,
                    action = FormatAction.Tag("weekend")
                ).first,
                apply(
                    "Dinner weekly plan",
                    selected = "weekly plan",
                    action = FormatAction.Tag("weekly-plan")
                ).first
            )
        )
    }

    @Test
    fun `a file is embedded on a line of its own, or inside the cell of a table row with its pipe escaped`() {
        val row = "| Dish | Photo |\n| --- | --- |\n| Arepas |  |"
        val cell = row.lastIndexOf(string = "|") - 1

        assertEquals(
            listOf(
                "Intro\n\n![[a.png]]\n\n" to "Intro\n\n![[a.png]]\n\n".length,
                "| Dish | Photo |\n| --- | --- |\n| Arepas | ![[a.png\\|80]] |" to cell + 14
            ),
            listOf(
                embed("Intro", 5, "![[a.png]]"),
                embed(row, cell, "![[a.png|80]]")
            )
        )
    }

    @Test
    fun `a file goes on a line of its own after a pipe that opens no table, in a paragraph or in code`() {
        val texts = listOf("| grep foo", "| one | two |", "```\n| a |\n| --- |\n| b |\n```")

        assertEquals(
            texts.map { false },
            texts.map { text -> embed(text, text.lastIndexOf("|"), "![[a.png|80]]").first.contains("\\|") }
        )
    }

    @Test
    fun `a second file in a table goes in its cell too`() {
        val row = "| A | B |\n| --- | --- |\n| ![[a.png]] |  |"

        assertEquals(
            row.replace("|  |", "| ![[b.png\\|80]] |"),
            embed(row, row.length - 2, "![[b.png|80]]").first
        )
    }

    /** The text after embedding [markdown] at [cursor], and where the cursor ends up. */
    private fun embed(text: String, cursor: Int, markdown: String): Pair<String, Int> {
        val edit = formatter.format(
            text,
            cursor,
            cursor,
            FormatAction.Embed(markdown)
        )

        return text.replaceRange(
            startIndex = edit.start,
            endIndex = edit.end,
            replacement = edit.replacement
        ) to
            edit.selectionStart
    }

    /** The text after [action] and what ends up selected, from a [selected] text or a [cursor] position. */
    private fun apply(
        text: String,
        action: FormatAction,
        selected: String? = null,
        cursor: Int = 0
    ): Pair<String, String> {
        val start = selected?.let { text.indexOf(it) } ?: cursor

        val end = selected?.let {
            start + it.length
        } ?: cursor

        val edit = formatter.format(
            text,
            start,
            end,
            action
        )

        val result = text.replaceRange(
            edit.start,
            edit.end,
            edit.replacement
        )

        return result to result.substring(
            edit.selectionStart,
            edit.selectionEnd
        )
    }

    companion object {
        private val BOLD = FormatAction.Wrap(MarkdownSyntax.BOLD, "bold text")
        private val CHECKLIST = FormatAction.Line(LineStyle.Checklist, "To do")
        private val HEADING_2 = FormatAction.Line(LineStyle.Heading(2), "Heading")
        private val NUMBERED = FormatAction.Line(LineStyle.Numbered, "Item")
    }
}
