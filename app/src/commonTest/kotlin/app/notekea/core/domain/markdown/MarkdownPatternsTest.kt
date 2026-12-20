package app.notekea.core.domain.markdown

import kotlin.test.Test
import kotlin.test.assertEquals

/** The one link and embed grammar the editor's views and the finders share. */
class MarkdownPatternsTest {
    @Test
    fun `a wiki link has its embed mark, target and label apart, and needs a target`() {
        val written =
            listOf("[[Arepas]]", "![[photo.png|300]]", "[[a|b|c]]", "[[Note|]]", "[[|label]]", "[[]]")

        assertEquals(
            expected = listOf(
                Triple("", "Arepas", null),
                Triple("!", "photo.png", "300"),
                Triple("", "a", "b|c"),
                Triple("", "Note", ""),
                null,
                null
            ),
            actual = written.map { text ->
                MarkdownPatterns.WIKI_LINK.matchEntire(input = text)?.let {
                    Triple(it.groupValues[1], it.groupValues[2], it.groups[3]?.value)
                }
            }
        )
    }

    @Test
    fun `a markdown link's target may hold one level of parentheses`() {
        val match = MarkdownPatterns.MARKDOWN_LINK.find(input = "See [Dune](wiki/Dune_(novel)) now")

        assertEquals(
            expected = listOf("", "Dune", "wiki/Dune_(novel)"),
            actual = match?.groupValues?.drop(n = 1)
        )
    }

    @Test
    fun `an embed pattern finds the embed inside a link around it`() {
        assertEquals(
            expected = listOf("a.png"),
            actual = MarkdownPatterns.MARKDOWN_EMBED
                .findAll(input = "[![img](a.png)](https://example.com)")
                .map {
                    it.groupValues[3]
                }
                .toList()
        )
    }

    @Test
    fun `links read as they show, the notes they name, and the prose around them`() {
        val text =
            "See [[Dune|the book]], [[Arepas#Steps]], [[#Top]], ![[pic.png]] and [the site](<a b.pdf> \"Deal\")."

        assertEquals(
            expected = listOf(
                "See the book, Arepas#Steps, #Top, pic.png and the site.",
                listOf("Dune", "Arepas", "pic.png"),
                listOf("a b.pdf"),
                "a               b                [c       #d"
            ),
            actual = listOf(
                MarkdownPatterns.withLinksShown(text = text),
                MarkdownPatterns.notesLinkedIn(text = text).toList(),
                MarkdownPatterns.destinationsIn(text = text).toList(),
                MarkdownPatterns.proseOf(line = "a `#x` [[#y|z]] b https://e.f/#g [c](u#v) #d")
            )
        )
    }

    // The third review of 2026-12-20: a lone `[` in a link's text opened a text that ran on into the next link.
    @Test
    fun `a link's text takes escaped and paired brackets, and a lone one never swallows the next link`() {
        assertEquals(
            expected = listOf("C\\[1\\]", "a [b] c", "b"),
            actual = listOf("[C\\[1\\]](<C[1].md>)", "[a [b] c](x.md)", "[a\\](x) and [b](https://y.com)").map {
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
            expected = listOf("<Plan (v2.md>", "<A (b (c)).md>", null),
            actual = listOf("[t](<Plan (v2.md>)", "[t](<A (b (c)).md>)", "[t](<Target.md)").map {
                MarkdownPatterns.MARKDOWN_LINK
                    .find(input = it)
                    ?.groupValues
                    ?.get(MarkdownPatterns.MARKDOWN_TARGET_GROUP)
            }
        )
    }

    @Test
    fun `a web link needs an address with a host, and keeps one level of parentheses`() {
        val text =
            "[Ocimum](https://es.wikipedia.org/wiki/Ocimum_(planta)), [x](https://) and [note](a.md)"

        assertEquals(
            expected = listOf("Ocimum" to "https://es.wikipedia.org/wiki/Ocimum_(planta)"),
            actual = MarkdownPatterns.WEB_LINK
                .findAll(input = text)
                .map {
                    val text = it.groupValues[MarkdownPatterns.WEB_TEXT_GROUP]
                    text to it.groupValues[MarkdownPatterns.WEB_ADDRESS_GROUP]
                }
                .toList()
        )
    }

    @Test
    fun `a link's target splits into its note and the place in it`() {
        val targets = listOf("Arepas#Steps#Dough", "#Steps", "Arepas^dough", "Arepas")

        assertEquals(
            expected = listOf("Arepas", "", "Arepas^dough", "Arepas"),
            actual = targets.map { MarkdownPatterns.noteOfTarget(target = it) }
        )

        assertEquals(
            expected = listOf("Arepas", "", "Arepas", "Arepas"),
            actual = targets.map {
                MarkdownPatterns.noteOfTarget(target = it, isBareBlockCut = true)
            }
        )

        assertEquals(
            expected = listOf(listOf("Steps", "Dough"), listOf("Steps"), listOf(""), listOf("")),
            actual = targets.map {
                val anchor = MarkdownPatterns.anchorOfTarget(target = it)
                MarkdownPatterns.headingsOfAnchor(anchor = anchor)
            }
        )

        assertEquals(
            expected = listOf(false, true, false, false),
            actual = targets.map { MarkdownPatterns.isOwnNoteTarget(target = it) }
        )

        assertEquals(
            expected = "dough",
            actual = MarkdownPatterns.blockOfAnchor(anchor = "^dough")
        )
    }

    @Test
    fun `what follows a link's address is read past its brackets or past the address`() {
        assertEquals(
            expected = listOf("\"Deal\"", "\"Deal\"", ""),
            actual = listOf("<a b.pdf> \"Deal\"", "a.pdf \"Deal\"", "<a (b>").map {
                MarkdownPatterns.afterDestinationOf(target = it)
            }
        )

        assertEquals(
            expected = listOf("a b.pdf", "a.pdf"),
            actual = listOf("<a b.pdf>", "a.pdf").map { MarkdownPatterns.unbracketed(written = it) }
        )
    }

    // The fourth review of 2026-12-20: the balanced text took `[Dune]`, so `[[Dune]](1965)` linked to `1965`.
    @Test
    fun `a wiki link before parentheses opens no Markdown link`() {
        val text = "[[Dune]](1965) and [[Dune]](https://a.com) and [a [b] c](d.md)"

        assertEquals(
            expected = listOf("a [b] c"),
            actual = MarkdownPatterns.MARKDOWN_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[MarkdownPatterns.TEXT_GROUP]
                }
                .toList()
        )

        assertEquals(
            expected = null,
            actual = MarkdownPatterns.WEB_LINK.find(input = text)
        )

        assertEquals(
            expected = listOf("Dune", "Dune"),
            actual = MarkdownPatterns.WIKI_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[MarkdownPatterns.TARGET_GROUP]
                }
                .toList()
        )
    }

    // The fifth review of 2026-12-20: refusing any `[[` lost a link whose text opens with a bracket pair.
    @Test
    fun `a text that opens with a bracket pair is a link, a closed wiki link is none`() {
        val text =
            "[[PDF] Annual report](https://x.com/a.pdf), see [[1] Smith](https://doi.org/1), [[Dune]](1965)"

        assertEquals(
            expected = listOf("[PDF] Annual report", "[1] Smith"),
            actual = MarkdownPatterns.MARKDOWN_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[MarkdownPatterns.TEXT_GROUP]
                }
                .toList()
        )

        assertEquals(
            expected = listOf("https://x.com/a.pdf", "https://doi.org/1"),
            actual = MarkdownPatterns.WEB_LINK
                .findAll(input = text)
                .map {
                    it.groupValues[2]
                }
                .toList()
        )
    }

    // The seventh review of 2026-12-20: the parser's code span crosses a line break, and the reading view showed
    // its backticks.
    @Test
    fun `a code span's text crosses one line break, never a blank line, and takes a run of backticks`() {
        val spans = listOf("`git\nstatus`", "`a\n\nb`", "``a``", "`a`")

        assertEquals(
            expected = listOf("git\nstatus", "`a\n\nb`", "a", "a"),
            actual = spans.map { MarkdownPatterns.codeOf(span = it) }
        )
    }

    @Test
    fun `an embed's size is its width alone or after the text's pipe, and an Obsidian comment spans lines`() {
        assertEquals(
            expected = listOf("300", "Map", "a  b"),
            actual = listOf(
                MarkdownPatterns.EMBED_SIZE
                    .matchEntire(input = " 300x200 ")
                    ?.groupValues
                    ?.get(index = 1),
                "Map|300".replace(regex = MarkdownPatterns.EMBED_SIZE_AFTER_TEXT, replacement = ""),
                "a %%one\ntwo%% b".replace(regex = MarkdownPatterns.COMMENT, replacement = "")
            )
        )
    }
}
