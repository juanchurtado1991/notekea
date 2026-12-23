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
            listOf("Arepas", "Dune"),
            finder
                .find(
                    markdown = markdown,
                    names = listOf("Arepas", "Dune")
                ).map { markdown.substring(it) }
        )

        assertEquals(
            listOf(markdown.indexOf("Arepas"), markdown.lastIndexOf("Dune")),
            finder
                .find(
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
            listOf(markdown.lastIndexOf("Ana")),
            finder.find(markdown = markdown, names = listOf("Ana")).map { it.first }
        )
    }

    @Test
    fun `a name is found where the text writes its accents otherwise, in the text's own places`() {
        val apart = "Voila\u0300: a cafe\u0301 and [[Cafe\u0301]], then Cafe\u0301."
        val joined = "Voil\u00E0: a caf\u00E9 and [[Caf\u00E9]], then Caf\u00E9."

        assertEquals(
            listOf(listOf("cafe\u0301", "Cafe\u0301"), listOf("caf\u00E9", "Caf\u00E9")),
            listOf(apart to "Caf\u00E9", joined to "Cafe\u0301").map { (text, name) ->
                finder.find(text, listOf(name)).map { text.substring(it) }
            }
        )
    }
}
