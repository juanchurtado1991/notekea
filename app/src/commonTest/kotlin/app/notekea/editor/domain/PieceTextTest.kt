package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Code, queries, links and video titles read without their marks and written back. */
class PieceTextTest {
    @Test
    fun `each piece is read without its marks and written back as it was`() {
        val pieces = mapOf(
            "```kotlin\nval a = 1\n\nval b\n```" to
                PieceContent.Code(language = "kotlin", text = "val a = 1\n\nval b"),
            "```query\ncolumns: [tags]\n```" to PieceContent.Query(text = "columns: [tags]"),
            "[[Arepas]]" to
                PieceContent.Link(text = "Arepas", address = "Arepas", isNote = true),
            "[[Arepas#Dough|the dough]]" to
                PieceContent.Link(text = "the dough", address = "Arepas#Dough", isNote = true),
            "[a site](https://example.com)" to
                PieceContent.Link(text = "a site", address = "https://example.com", isNote = false),
            "![A video](https://youtu.be/abcdefghijk)" to
                PieceContent.Title(title = "A video", address = "https://youtu.be/abcdefghijk")
        )

        assertEquals(
            expected = pieces.map { (written, content) ->
                content to written
            },
            actual = pieces.map { (written, content) ->
                PieceText.read(written = written) to PieceText.write(content = content)
            }
        )
    }

    @Test
    fun `what would end a piece early is written so it does not`() {
        val written = listOf(
            PieceContent.Code(language = "", text = "```\ninside\n```"),
            PieceContent.Link(text = "a | b]", address = "Arepas", isNote = true),
            PieceContent.Link(text = "", address = "https://a.b/c (d)", isNote = false)
        ).map { PieceText.write(content = it) }

        assertEquals(
            expected = listOf(
                "````\n```\ninside\n```\n````",
                "[[Arepas|a  b]]",
                "[https://a.b/c (d)](https://a.b/c%20%28d%29)"
            ),
            actual = written
        )
    }

    @Test
    fun `a note's link with a web address is written as a link to the web`() {
        val link = PieceContent.Link(text = "a", address = "https://example.com", isNote = true)

        assertEquals(
            expected = "[a](https://example.com)",
            actual = PieceText.write(link)
        )
    }

    @Test
    fun `an address alone is edited as a link that shows it`() {
        val site = "https://example.com"
        val link = PieceContent.Link(text = site, address = site, isNote = false)

        assertEquals(
            expected = listOf(link, link),
            actual = listOf(site, "<$site>").map { PieceText.read(written = it) }
        )

        assertEquals(
            expected = "<$site>",
            actual = PieceText.write(content = link)
        )
    }

    @Test
    fun `a web link's own title is kept as it was written`() {
        val written = "[a site](https://example.com \"The first site\")"
        val link = PieceText.read(written = written)

        assertEquals(
            expected = written,
            actual = link?.let { PieceText.write(content = it) }
        )
    }

    @Test
    fun `in a table a link keeps its row's columns, read and written`() {
        val written = "[[Arepas\\|the arepas]]"
        val link = PieceContent.Link(text = "the arepas", address = "Arepas", isNote = true)

        assertEquals(
            expected = link to written,
            actual = PieceText.read(written) to PieceText.write(content = link, isInTable = true)
        )
    }

    @Test
    fun `a picture takes a width, changes it and goes back to its own`() {
        assertEquals(
            expected = listOf(
                "![[a.png|400]]",
                "![[a.png|200]]",
                "![[a.png]]",
                "![The dough|400](a.png)",
                "![The dough](a.png)"
            ),
            actual = listOf(
                PieceText.withWidth(written = "![[a.png]]", width = 400),
                PieceText.withWidth(written = "![[a.png|400]]", width = 200),
                PieceText.withWidth(written = "![[a.png|400]]", width = null),
                PieceText.withWidth(written = "![The dough](a.png)", width = 400),
                PieceText.withWidth(written = "![The dough|400](a.png)", width = null)
            )
        )
    }

    @Test
    fun `a backtick run indented past a fence's reach does not lengthen the fence`() {
        assertEquals(
            expected = "```\n    ````\nx\n```",
            actual = PieceText.write(
                content = PieceContent.Code(language = "", text = "    ````\nx")
            )
        )
    }
}
