package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

class MarkdownPatternsTest {
    @Test
    fun `a wiki link has its embed mark, target and label apart, and needs a target`() {
        val written = listOf("[[Arepas]]", "![[photo.png|300]]", "[[a|b|c]]", "[[Note|]]", "[[|label]]", "[[]]")

        assertEquals(
            listOf(
                Triple("", "Arepas", null),
                Triple("!", "photo.png", "300"),
                Triple("", "a", "b|c"),
                Triple("", "Note", ""),
                null,
                null
            ),
            written.map { text ->
                MarkdownPatterns.WIKI_LINK.matchEntire(text)?.let {
                    Triple(it.groupValues[1], it.groupValues[2], it.groups[3]?.value)
                }
            }
        )
    }

    @Test
    fun `a markdown link's target may hold one level of parentheses`() {
        val match = MarkdownPatterns.MARKDOWN_LINK.find("See [Dune](wiki/Dune_(novel)) now")

        assertEquals(
            listOf("", "Dune", "wiki/Dune_(novel)"),
            match?.groupValues?.drop(1)
        )
    }

    @Test
    fun `an embed pattern finds the embed inside a link around it`() {
        assertEquals(
            listOf("a.png"),
            MarkdownPatterns.MARKDOWN_EMBED
                .findAll(input = "[![img](a.png)](https://example.com)")
                .map {
                    it.groupValues[3]
                }.toList()
        )
    }

    @Test
    fun `links read as they show, the notes they name, and the prose around them`() {
        val text = "See [[Dune|the book]], [[Arepas#Steps]], [[#Top]], ![[pic.png]] and [the site](<a b.pdf> \"Deal\")."

        assertEquals(
            listOf(
                "See the book, Arepas#Steps, #Top, pic.png and the site.",
                listOf("Dune", "Arepas", "pic.png"),
                listOf("a b.pdf"),
                "a               b                [c       #d"
            ),
            listOf(
                MarkdownPatterns.withLinksShown(text),
                MarkdownPatterns.notesLinkedIn(text).toList(),
                MarkdownPatterns.destinationsIn(text).map { it.first }.toList(),
                MarkdownPatterns.proseOf("a `#x` [[#y|z]] b https://e.f/#g [c](u#v) #d")
            )
        )
    }

    // The third review of 2026-12-20: a lone `[` in a link's text opened a text that ran on into the next link.
    @Test
    fun `a link's text takes escaped and paired brackets, and a lone one never swallows the next link`() {
        assertEquals(
            listOf("C\\[1\\]", "a [b] c", "b"),
            listOf("[C\\[1\\]](<C[1].md>)", "[a [b] c](x.md)", "[a\\](x) and [b](https://y.com)").map {
                MarkdownPatterns.MARKDOWN_LINK
                    .findAll(input = it)
                    .last()
                    .groupValues[MarkdownPatterns.TEXT_GROUP]
            }
        )
    }

    // The third review of 2026-12-20: in angle brackets any character but `>` may follow, parentheses of any kind.
    @Test
    fun `an angle target holds any parenthesis, an unclosed angle is no link`() {
        assertEquals(
            listOf("<Plan (v2.md>", "<A (b (c)).md>", null),
            listOf("[t](<Plan (v2.md>)", "[t](<A (b (c)).md>)", "[t](<Target.md)").map {
                MarkdownPatterns.MARKDOWN_LINK
                    .find(it)
                    ?.groupValues
                    ?.get(MarkdownPatterns.MARKDOWN_TARGET_GROUP)
            }
        )
    }

    @Test
    fun `a web link needs an address with a host, and keeps one level of parentheses`() {
        val text = "[Ocimum](https://es.wikipedia.org/wiki/Ocimum_(planta)), [x](https://) and [note](a.md)"

        assertEquals(
            listOf("Ocimum" to "https://es.wikipedia.org/wiki/Ocimum_(planta)"),
            MarkdownPatterns.WEB_LINK
                .findAll(input = text)
                .map {
                    val text = it.groupValues[1]
                    text to it.groupValues[MarkdownPatterns.WEB_ADDRESS_GROUP]
                }.toList()
        )
    }

    @Test
    fun `a link's target splits into its note and the place in it`() {
        val targets = listOf("Arepas#Steps#Dough", "#Steps", "Arepas^dough", "Arepas")

        assertEquals(
            listOf("Arepas", "", "Arepas^dough", "Arepas"),
            targets.map { MarkdownPatterns.noteOfTarget(it) }
        )

        assertEquals(
            listOf("Arepas", "", "Arepas", "Arepas"),
            targets.map {
                MarkdownPatterns.noteOfTarget(it, true)
            }
        )

        assertEquals(
            listOf(listOf("Steps", "Dough"), listOf("Steps"), listOf(""), listOf("")),
            targets.map {
                val anchor = MarkdownPatterns.anchorOfTarget(it)
                MarkdownPatterns.headingsOfAnchor(anchor)
            }
        )

        assertEquals(
            listOf(false, true, false, false),
            targets.map { MarkdownPatterns.isOwnNoteTarget(it) }
        )

        assertEquals(
            "dough",
            MarkdownPatterns.blockOfAnchor("^dough")
        )
    }

    @Test
    fun `what follows a link's address is read past its brackets or past the address`() {
        assertEquals(
            listOf("\"Deal\"", "\"Deal\"", ""),
            listOf("<a b.pdf> \"Deal\"", "a.pdf \"Deal\"", "<a (b>").map {
                MarkdownPatterns.afterDestinationOf(it)
            }
        )

        assertEquals(
            listOf("a b.pdf", "a.pdf"),
            listOf("<a b.pdf>", "a.pdf").map { MarkdownPatterns.unbracketed(it) }
        )
    }

    // The fourth review of 2026-12-20: the balanced text took `[Dune]`, so `[[Dune]](1965)` linked to `1965`.
    @Test
    fun `a wiki link before parentheses opens no Markdown link`() {
        val text = "[[Dune]](1965) and [[Dune]](https://a.com) and [a [b] c](d.md)"

        assertEquals(
            listOf("a [b] c"),
            MarkdownPatterns.MARKDOWN_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[MarkdownPatterns.TEXT_GROUP]
                }.toList()
        )

        assertEquals(
            null,
            MarkdownPatterns.WEB_LINK.find(text)
        )

        assertEquals(
            listOf("Dune", "Dune"),
            MarkdownPatterns.WIKI_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[MarkdownPatterns.TARGET_GROUP]
                }.toList()
        )
    }

    // The fifth review of 2026-12-20: refusing any `[[` lost a link whose text opens with a bracket pair.
    @Test
    fun `a text that opens with a bracket pair is a link, a closed wiki link is none`() {
        val text = "[[PDF] Annual report](https://x.com/a.pdf), see [[1] Smith](https://doi.org/1), [[Dune]](1965)"

        assertEquals(
            listOf("[PDF] Annual report", "[1] Smith"),
            MarkdownPatterns.MARKDOWN_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[MarkdownPatterns.TEXT_GROUP]
                }.toList()
        )

        assertEquals(
            listOf("https://x.com/a.pdf", "https://doi.org/1"),
            MarkdownPatterns.WEB_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[2]
                }.toList()
        )
    }

    // The seventh review of 2026-12-20: the parser's code span crosses a line break, and the reading view showed
    // its backticks.
    @Test
    fun `a code span's text crosses one line break, never a blank line, and takes a run of backticks`() {
        val spans = listOf("`git\nstatus`", "`a\n\nb`", "``a``", "`a`")

        assertEquals(
            listOf("git\nstatus", "`a\n\nb`", "a", "a"),
            spans.map { MarkdownPatterns.codeOf(it) }
        )
    }

    @Test
    fun `an embed reads as its caption, or its file without one, never as its size`() {
        val lines = listOf(
            "![[a.png|The dough|300]]",
            "![[a.png|300]]",
            "| ![[a.png\\|300]] |",
            "![The dough|300x200](a.png)",
            "[[a|The dough|300]]"
        )

        assertEquals(
            listOf("The dough", "a.png", "| a.png |", "The dough", "The dough|300"),
            lines.map { MarkdownPatterns.withLinksShown(it) }
        )
    }

    @Test
    fun `a picture written whole in its address, a long text and a long address are read`() {
        val long = "a.b".repeat(100_000)

        assertEquals(
            listOf<Any?>("data:image/png;base64,$long", long, "https://x.com/$long", "https://x.com/$long"),
            listOf(
                MarkdownPatterns.MARKDOWN_EMBED
                    .find(
                        "![Map](data:image/png;base64,$long)"
                    )?.groupValues
                    ?.get(index = 3),
                MarkdownPatterns.MARKDOWN_LINK
                    .find("[$long](b)")
                    ?.groupValues
                    ?.get(index = 2),
                MarkdownPatterns.WEB_LINK
                    .find("[a](https://x.com/$long)")
                    ?.groupValues
                    ?.get(index = 2),
                WebAddress.BARE.find("See https://x.com/$long.")?.value
            )
        )
    }

    @Test
    fun `an embed's size is its width alone or after the text's pipe, and an Obsidian comment spans lines`() {
        assertEquals(
            listOf("300", "Map", "a  b"),
            listOf(
                EmbedOption.ofWiki(" 300x200 ").width.toString(),
                EmbedOption.of("Map|300").caption,
                "a %%one\ntwo%% b".replace(MarkdownPatterns.COMMENT, "")
            )
        )
    }
}
