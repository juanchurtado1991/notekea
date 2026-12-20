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
}
