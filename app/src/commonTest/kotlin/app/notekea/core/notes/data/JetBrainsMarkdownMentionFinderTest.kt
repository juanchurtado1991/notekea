package app.notekea.core.notes.data

import kotlin.test.Test
import kotlin.test.assertEquals

/** A note's unlinked mentions: whole words outside code and links, the same links the link finder reads. */
class JetBrainsMarkdownMentionFinderTest {
    private val finder = JetBrainsMarkdownMentionFinder()

    // 7d6967d22: "[[|Arepas]]" has no target, so it is no link, and its name is a mention; a whole Markdown link
    // whose target holds parentheses is left out, its ")" included.
    @Test
    fun `a wiki link with no target is no link, and a link with parentheses is left out whole`() {
        val markdown = "[[|Arepas]] and [Dune](Dune_(novel)) and Dune"

        assertEquals(
            expected = listOf("Arepas", "Dune"),
            actual = finder
                .find(
                    markdown = markdown,
                    names = listOf("Arepas", "Dune")
                )
                .map { markdown.substring(it) }
        )

        assertEquals(
            expected = listOf(markdown.indexOf(string = "Arepas"), markdown.lastIndexOf(string = "Dune")),
            actual = finder.find(
                markdown = markdown,
                names = listOf("Arepas", "Dune")
            ).map { it.first }
        )
    }

    // The eighth review of 2026-12-20: the finder's own address pattern took only `://` addresses, so a name in an
    // autolink with no `//` (`<mailto:Ana@x.com>`, `<Ana@x.com>`) was a mention; CommonMark's autolink is left out.
    @Test
    fun `a name in any autolink or a written address is no mention`() {
        val markdown = "<mailto:Ana@x.com> <Ana@x.com> <obsidian://Ana> https://x.com/Ana and Ana"

        assertEquals(
            expected = listOf(markdown.lastIndexOf(string = "Ana")),
            actual = finder.find(markdown = markdown, names = listOf("Ana")).map { it.first }
        )
    }
}
