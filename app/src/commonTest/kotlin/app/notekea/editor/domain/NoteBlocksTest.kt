package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteBlocksTest {
    @Test
    fun `in a deck, study cards apart by blank lines stay one block, cut from the text around them`() {
        val cards = "Q one::A one\n\n- Q two::A two\n<!--SR:!2026-12-01,3,250-->\n\n"

        assertEquals(
            expected = listOf("#flashcards\n\n", cards, "After the cards.\n"),
            actual = blocksOf(text = "#flashcards\n\n${cards}After the cards.\n", isDeck = true)
        )
    }

    @Test
    fun `lines with the card's mark stay apart in a note that is no deck, as Dataview's fields`() {
        assertEquals(
            expected = listOf("Owner:: Ana\n\n", "Call std::move first.\n"),
            actual = blocksOf(text = "Owner:: Ana\n\nCall std::move first.\n")
        )
    }

    @Test
    fun `in a deck, a heading after the cards opens a block, and card lines in a code block are no cards`() {
        val code = "```\nkey::value\n```\n\n"

        assertEquals(
            expected = listOf("Q::A\n", "## Setup::Linux\n\n", code, "Q::A\n"),
            actual = blocksOf(text = "Q::A\n## Setup::Linux\n\n${code}Q::A\n", isDeck = true)
        )
    }

    @Test
    fun `in a deck, text right under a card is a block of its own`() {
        assertEquals(
            expected = listOf("Q::A\n", "After\n"),
            actual = blocksOf(text = "Q::A\nAfter\n", isDeck = true)
        )
    }

    @Test
    fun `the line being typed is not yet a card, and its fence does not take the rest of the note`() {
        assertEquals(
            expected = listOf("Q::A\n", "R::B\n", "One\n\n", "```\n", "Two\n"),
            actual = blocksOf(text = "Q::A\nR::B\n", isDeck = true, written = 5) +
                blocksOf(text = "One\n\n```\nTwo\n", written = 5)
        )
    }

    @Test
    fun `a note is cut at its blank lines and each block keeps the blank lines after it`() {
        assertEquals(
            expected = listOf("# Arepas\n\n", "Mix the flour.\nAdd water.\n\n\n", "Rest the dough.\n"),
            actual = blocksOf(text = "# Arepas\n\nMix the flour.\nAdd water.\n\n\nRest the dough.\n")
        )
    }

    @Test
    fun `a divider is a block of its own, and dashes right under a text are its title's`() {
        assertEquals(
            expected = listOf("One\n", "***\n", "Two\n\n", "---\n", "# Three\n", "---\n", "Four\n---\n"),
            actual = blocksOf(text = "One\n***\nTwo\n\n---\n# Three\n---\nFour\n---\n")
        )
    }

    // The sixth review of 2026-12-20: the editor read dashes under a list item, or spaced ones, as a setext title.
    @Test
    fun `dashes under a list item or a quote, and spaced dashes, are a divider, as CommonMark reads them`() {
        assertEquals(
            expected = listOf("- One\n", "---\n", "> Two\n", "---\n", "Three\n", "- - -\n", "Four\n---\n"),
            actual = blocksOf(text = "- One\n---\n> Two\n---\nThree\n- - -\nFour\n---\n")
        )
    }

    // The ninth review of 2026-12-20: a row holding a wiki link's or an embed's pipe stopped the walk up the table, and
    // a header on a list item's line was no row, so the dashes under the table were a title's. A table and a rule.
    @Test
    fun `dashes under a table with a link's pipe or an item's header are a divider`() {
        val tables = listOf(
            "| a | b |\n| - | - |\n| [[X|y]] | 2 |\n",
            "| a | b |\n| - | - |\n| ![[cat.png|100]] | 2 |\n",
            "| a | b |\n| - | - |\n| [[X|y]] | 2 |\n| 3 | 4 |\n",
            "- | a | b |\n  | - | - |\n  | 1 | 2 |\n"
        )

        assertEquals(
            expected = tables.map { listOf(it, "---\n", "after\n") },
            actual = tables.map { blocksOf(text = "$it---\nafter\n") }
        )
    }

    // The eighth review of 2026-12-20: the seventh's reading of a list item's or a quote's paragraph made a divider of
    // `text` over dashes after a quoted heading or an item's code; and a table's last row over dashes was a title.
    // As intellij-markdown reads them: a table and a rule, `text` a title, a pipe's line with no table a title.
    @Test
    fun `dashes under a table are a divider, under a paragraph's line after a quote or an item a title`() {
        val table = "| a | b |\n| - | - |\n| 1 | 2 |\n"
        val code = "- a\n  ```\n  x\n  ```\ntext\n---\n"

        assertEquals(
            expected = listOf(
                listOf(table, "---\n", "after\n"),
                listOf("| a | b |\n---\nafter\n"),
                listOf("> # H\ntext\n---\n"),
                listOf(code)
            ),
            actual = listOf(
                blocksOf(text = "$table---\nafter\n"),
                blocksOf(text = "| a | b |\n---\nafter\n"),
                blocksOf(text = "> # H\ntext\n---\n"),
                blocksOf(text = code)
            )
        )
    }

    @Test
    fun `an empty note and a note of blank lines are one block`() {
        assertEquals(
            expected = listOf(listOf(""), listOf("\n\n"), listOf("\n\nArepas")),
            actual = listOf("", "\n\n", "\n\nArepas").map { blocksOf(text = it) }
        )
    }

    @Test
    fun `a blank line inside a code block does not cut it`() {
        val code = "```kotlin\nval a = 1\n\nval b = 2\n```\n\n"
        val tildes = "~~~\none\n\ntwo\n~~~\n\n"

        assertEquals(
            expected = listOf("Before\n\n", code, tildes, "After"),
            actual = blocksOf(text = "Before\n\n$code${tildes}After")
        )
    }

    @Test
    fun `a heading opens a block with no blank line before it, but not inside a code block`() {
        val code = "```sh\n# a comment\n```\n"

        assertEquals(
            expected = listOf("Intro\n", "## Dough\nMix.\n", "###### Rest\n", code, "#hashtag and ####### seven\n"),
            actual = blocksOf(text = "Intro\n## Dough\nMix.\n###### Rest\n$code\n#hashtag and ####### seven\n")
                .map {
                    it.trimEnd('\n') + "\n"
                }
        )
    }

    @Test
    fun `a fence of another character or a shorter one inside a code block does not close it`() {
        val tildes = "~~~\n```\n\n# not a heading\n~~~\n\n"
        val long = "````\n```\n\ntext\n````\n\n"

        assertEquals(
            expected = listOf("Before\n\n", tildes, long, "After"),
            actual = blocksOf(text = "Before\n\n$tildes${long}After")
        )
    }

    @Test
    fun `a file's line and a code block are blocks of their own, with no blank line around them`() {
        val code = "```\none\n\ntwo\n```\n"

        assertEquals(
            expected = listOf("Text\n", "![[a.png]]\n", "![[b.pdf]]\n", code, "More\n"),
            actual = blocksOf(text = "Text\n![[a.png]]\n![[b.pdf]]\n${code}More\n")
        )
    }

    @Test
    fun `a file in a line of text, and code in a quote or a list, stay in their block`() {
        val texts = listOf(
            "See ![[a.png]]\nMore",
            "> one\n> ```\n> code\n> ```\n> two",
            "- one\n  ```\n  code\n  ```\n- two"
        )

        assertEquals(
            expected = texts.map { listOf(it) },
            actual = texts.map { blocksOf(text = it) }
        )
    }

    @Test
    fun `two cuts are equal when their blocks are the same`() {
        assertEquals(
            expected = listOf(true, false, false),
            actual = listOf("One\n\nTwo", "One\n\nTwo!", "On\n\nTwoo").map {
                NoteBlocks.of(text = it) == NoteBlocks.of(text = "One\n\nTwo")
            }
        )
    }

    @Test
    fun `an indented line after a blank one stays with the list item above it`() {
        val list = "- Buy flour\n\n    The yellow one.\n\n"

        assertEquals(
            expected = listOf(list, "- Buy cheese\n"),
            actual = blocksOf(text = "$list- Buy cheese\n")
        )
    }

    @Test
    fun `the block of an offset is the one holding that character, and the last one at the end of the text`() {
        val blocks = NoteBlocks.of(text = TEXT)

        assertEquals(
            expected = listOf(0, 0, 0, 1, 1, 2, 2),
            actual = listOf(0, 1, 4, 5, 9, 10, TEXT.length).map { blocks.at(offset = it) }
        )
    }

    @Test
    fun `the window is the blocks the selection touches`() {
        val blocks = NoteBlocks.of(text = TEXT)

        assertEquals(
            expected = listOf(1..1, 0..1, 0..2, 2..2),
            actual = listOf(5 to 5, 4 to 5, 0 to TEXT.length, 12 to 12).map { (min, max) ->
                blocks.window(selectionMin = min, selectionMax = max)
            }
        )
    }

    @Test
    fun `the window's text leaves out the line break of its last blank line, except in the note's last block`() {
        val blocks = NoteBlocks.of(text = TEXT)

        assertEquals(
            expected = listOf("One\n", "One\n\nTwo\n", "Three"),
            actual = listOf(0..0, 0..1, 2..2).map { window ->
                TEXT.substring(
                    startIndex = blocks.start(index = window.first),
                    endIndex = blocks.textEnd(window = window)
                )
            }
        )
    }

    // The fourth review of 2026-12-20: a heading is read by LineMarks, a tab after its marks too; an indented or quoted
    // one opens no block.
    @Test
    fun `a heading after a tab opens a block, an indented or a quoted one does not`() {
        assertEquals(
            expected = listOf("Intro\n", "#\tTab\n  # Indented\n> # Quoted\n", "# \nEnd\n"),
            actual = blocksOf(text = "Intro\n#\tTab\n  # Indented\n> # Quoted\n# \nEnd\n")
        )
    }

    private fun blocksOf(
        text: String,
        isDeck: Boolean = false,
        written: Int? = null
    ): List<String> {
        val blocks = NoteBlocks.of(text = text, isDeck = isDeck, written = written)

        return List(size = blocks.size) {
            text.substring(
                startIndex = blocks.start(index = it),
                endIndex = blocks.end(index = it)
            )
        }
    }

    // The tenth review of 2026-12-20: a table in a list item ended at a row not indented to the item's words, and a
    // header of more cells than its delimiter row (a link's pipe cuts one, in GFM) made no table; the dashes are a
    // title there, as intellij-markdown and markdown-it read them.
    @Test
    fun `dashes under a row out of an item's table or under no table of GFM's are a title`() {
        val titles = listOf(
            "| [[a|b]] | c |\n|---|---|\n| 1 | 2 |\n---\nafter\n"
        )

        val table = "| [[a|b]] | c |\n|---|---|---|\n| 1 | 2 |\n"

        assertEquals(
            expected = titles.map { listOf(it) } + listOf(listOf(table, "---\n", "after\n")),
            actual = (titles + "$table---\nafter\n").map { blocksOf(text = it) }
        )
    }

    // The twelfth review of 2026-12-20: dashes under indented code were read as a setext title, so the code was split
    // into blocks; indented code is never a title's words, and the dashes are a rule (CommonMark).
    @Test
    fun `dashes under indented code are a rule, under a paragraph's indented line a title`() {
        val texts = listOf(
            "## Plan\n    a\n    b\n---\nbody\n",
            "## Plan\n    a\n    b\n===\nbody\n",
            "x\n\n    a\n    b\n---\nbody\n",
            "x\n    a\n---\nbody\n"
        )

        assertEquals(
            expected = listOf(
                listOf("## Plan\n    a\n    b\n", "---\n", "body\n"),
                listOf(texts[1]),
                listOf("x\n\n    a\n    b\n", "---\n", "body\n"),
                listOf(texts[3])
            ),
            actual = texts.map { blocksOf(text = it) }
        )
    }

    // The twelfth review of 2026-12-20: a paragraph right under a list item or a quote goes on in it (CommonMark's lazy
    // line), so dashes under it are a rule; a table's rows above it are none, and a header needs no opening pipe.
    @Test
    fun `dashes under a list's or a quote's lazy line or a table with no opening pipe are a rule`() {
        val rules = listOf(
            "- item\n| 1 | 2\n",
            "- One\n  two\n",
            "> q\nlazy\n",
            "a | b\n| - | - |\n| 1 | 2 |\n"
        )

        val title = "- | a | b |\n  | - | - |\nmore\n===\nafter\n"

        assertEquals(
            expected = rules.map { listOf(it, "---\n", "after\n") } + listOf(listOf(title)),
            actual = rules.map {
                blocksOf(text = "$it---\nafter\n")
            } + listOf(blocksOf(text = title))
        )
    }

    companion object {
        private const val TEXT = "One\n\nTwo\n\nThree"
    }
}
