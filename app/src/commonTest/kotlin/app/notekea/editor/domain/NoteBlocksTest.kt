package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class NoteBlocksTest {
    @Test
    fun `in a deck, study cards apart by blank lines stay one block, cut from the text around them`() {
        val cards = "Q one::A one\n\n- Q two::A two\n<!--SR:!2026-12-01,3,250-->\n\n"

        assertEquals(
            listOf("#flashcards\n\n", cards, "After the cards.\n"),
            blocksOf("#flashcards\n\n${cards}After the cards.\n", true)
        )
    }

    @Test
    fun `lines with the card's mark stay apart in a note that is no deck, as Dataview's fields`() {
        assertEquals(
            listOf("Owner:: Ana\n\n", "Call std::move first.\n"),
            blocksOf("Owner:: Ana\n\nCall std::move first.\n")
        )
    }

    @Test
    fun `in a deck, a heading after the cards opens a block, and card lines in a code block are no cards`() {
        val code = "```\nkey::value\n```\n\n"

        assertEquals(
            listOf("Q::A\n", "## Setup::Linux\n\n", code, "Q::A\n"),
            blocksOf("Q::A\n## Setup::Linux\n\n${code}Q::A\n", true)
        )
    }

    @Test
    fun `in a deck, text right under a card is a block of its own`() {
        assertEquals(
            listOf("Q::A\n", "After\n"),
            blocksOf("Q::A\nAfter\n", true)
        )
    }

    @Test
    fun `the line being typed is not yet a card, and its fence does not take the rest of the note`() {
        assertEquals(
            listOf("Q::A\n", "R::B\n", "One\n\n", "```\n", "Two\n"),
            blocksOf(text = "Q::A\nR::B\n", isDeck = true, written = 5) +
                blocksOf("One\n\n```\nTwo\n", written = 5)
        )
    }

    @Test
    fun `a note is cut at its blank lines and each block keeps the blank lines after it`() {
        assertEquals(
            listOf("# Arepas\n\n", "Mix the flour.\nAdd water.\n\n\n", "Rest the dough.\n"),
            blocksOf("# Arepas\n\nMix the flour.\nAdd water.\n\n\nRest the dough.\n")
        )
    }

    @Test
    fun `a divider is a block of its own, and dashes right under a text are its title's`() {
        assertEquals(
            listOf("One\n", "***\n", "Two\n\n", "---\n", "# Three\n", "---\n", "Four\n---\n"),
            blocksOf("One\n***\nTwo\n\n---\n# Three\n---\nFour\n---\n")
        )
    }

    // The sixth review of 2026-12-20: the editor read dashes under a list item, or spaced ones, as a setext title.
    @Test
    fun `dashes under a list item or a quote, and spaced dashes, are a divider, as CommonMark reads them`() {
        assertEquals(
            listOf("- One\n", "---\n", "> Two\n", "---\n", "Three\n", "- - -\n", "Four\n---\n"),
            blocksOf("- One\n---\n> Two\n---\nThree\n- - -\nFour\n---\n")
        )
    }

    // The ninth review of 2026-12-20 found these read as a title's. As the base reads them again since the thirteenth,
    // a line that opens with a pipe, after an item's marks too, is no title's words: a table and a rule.
    @Test
    fun `dashes under a table with a link's pipe or an item's header are a divider`() {
        val tables = listOf(
            "| a | b |\n| - | - |\n| [[X|y]] | 2 |\n",
            "| a | b |\n| - | - |\n| ![[cat.png|100]] | 2 |\n",
            "| a | b |\n| - | - |\n| [[X|y]] | 2 |\n| 3 | 4 |\n",
            "- | a | b |\n  | - | - |\n  | 1 | 2 |\n"
        )

        assertEquals(
            tables.map { listOf(it, "---\n", "after\n") },
            tables.map { blocksOf("$it---\nafter\n") }
        )
    }

    @Test
    fun `an empty note and a note of blank lines are one block`() {
        assertEquals(
            listOf(listOf(""), listOf("\n\n"), listOf("\n\nArepas")),
            listOf("", "\n\n", "\n\nArepas").map { blocksOf(it) }
        )
    }

    @Test
    fun `a blank line inside a code block does not cut it`() {
        val code = "```kotlin\nval a = 1\n\nval b = 2\n```\n\n"
        val tildes = "~~~\none\n\ntwo\n~~~\n\n"

        assertEquals(
            listOf("Before\n\n", code, tildes, "After"),
            blocksOf("Before\n\n$code${tildes}After")
        )
    }

    @Test
    fun `a heading opens a block with no blank line before it, but not inside a code block`() {
        val code = "```sh\n# a comment\n```\n"

        assertEquals(
            listOf("Intro\n", "## Dough\nMix.\n", "###### Rest\n", code, "#hashtag and ####### seven\n"),
            blocksOf(text = "Intro\n## Dough\nMix.\n###### Rest\n$code\n#hashtag and ####### seven\n")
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
            listOf("Before\n\n", tildes, long, "After"),
            blocksOf("Before\n\n$tildes${long}After")
        )
    }

    @Test
    fun `a file's line and a code block are blocks of their own, with no blank line around them`() {
        val code = "```\none\n\ntwo\n```\n"

        assertEquals(
            listOf("Text\n", "![[a.png]]\n", "![[b.pdf]]\n", code, "More\n"),
            blocksOf("Text\n![[a.png]]\n![[b.pdf]]\n${code}More\n")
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
            texts.map { listOf(it) },
            texts.map { blocksOf(it) }
        )
    }

    @Test
    fun `two cuts are equal when their blocks are the same`() {
        assertEquals(
            listOf(true, false, false),
            listOf("One\n\nTwo", "One\n\nTwo!", "On\n\nTwoo").map {
                NoteBlocks.of(text = it) == NoteBlocks.of("One\n\nTwo")
            }
        )
    }

    @Test
    fun `an indented line after a blank one stays with the list item above it`() {
        val list = "- Buy flour\n\n    The yellow one.\n\n"

        assertEquals(
            listOf(list, "- Buy cheese\n"),
            blocksOf("$list- Buy cheese\n")
        )
    }

    @Test
    fun `the block of an offset is the one holding that character, and the last one at the end of the text`() {
        val blocks = NoteBlocks.of(TEXT)

        assertEquals(
            listOf(0, 0, 0, 1, 1, 2, 2),
            listOf(0, 1, 4, 5, 9, 10, TEXT.length).map { blocks.at(it) }
        )
    }

    @Test
    fun `the window is the blocks the selection touches`() {
        val blocks = NoteBlocks.of(TEXT)

        assertEquals(
            listOf(1..1, 0..1, 0..2, 2..2),
            listOf(5 to 5, 4 to 5, 0 to TEXT.length, 12 to 12).map { (min, max) ->
                blocks.window(min, max)
            }
        )
    }

    @Test
    fun `the window's text leaves out the line break of its last blank line, except in the note's last block`() {
        val blocks = NoteBlocks.of(TEXT)

        assertEquals(
            listOf("One\n", "One\n\nTwo\n", "Three"),
            listOf(0..0, 0..1, 2..2).map { window ->
                TEXT.substring(
                    blocks.start(window.first),
                    blocks.textEnd(window)
                )
            }
        )
    }

    // The fourth review of 2026-12-20: a heading is read by LineMarks, a tab after its marks too; an indented or quoted
    // one opens no block.
    @Test
    fun `a heading after a tab opens a block, an indented or a quoted one does not`() {
        assertEquals(
            listOf("Intro\n", "#\tTab\n  # Indented\n> # Quoted\n", "# \nEnd\n"),
            blocksOf("Intro\n#\tTab\n  # Indented\n> # Quoted\n# \nEnd\n")
        )
    }

    private fun blocksOf(
        text: String,
        isDeck: Boolean = false,
        written: Int? = null
    ): List<String> {
        val blocks = NoteBlocks.of(text, isDeck, written)

        return List(blocks.size) {
            text.substring(
                blocks.start(it),
                blocks.end(it)
            )
        }
    }

    // The base's reading (a76cab840), the sub-cases of tests the thirteenth review deleted that hold as CommonMark
    // and GFM read them. Left out, a limit of the base:
    // `| a | b |⏎---` and `| [[a|b]] | c |⏎|---|---|⏎| 1 | 2 |⏎---`, titles in GFM, and indented code.
    @Test
    fun `the base's reading, dashes under a table or a list's lazy row are a divider, under a paragraph a title`() {
        val rules = listOf(
            "| a | b |\n| - | - |\n| 1 | 2 |\n",
            "| [[a|b]] | c |\n|---|---|---|\n| 1 | 2 |\n",
            "- item\n| 1 | 2\n",
            "a | b\n| - | - |\n| 1 | 2 |\n"
        )

        val titles = listOf(
            "> # H\ntext\n---\n",
            "- a\n  ```\n  x\n  ```\ntext\n---\n",
            "x\n    a\n---\nbody\n",
            "- | a | b |\n  | - | - |\nmore\n===\nafter\n"
        )

        val read = rules.map { blocksOf("$it---\nafter\n") }

        assertEquals(
            rules.map { listOf(it, "---\n", "after\n") } + titles.map { listOf(it) },
            read + titles.map { blocksOf(it) }
        )
    }

    companion object {
        private const val TEXT = "One\n\nTwo\n\nThree"
    }
}
