package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

/** Code, queries, links and video titles read without their marks and written back. */
class PieceTextTest {
    @Test
    fun `each piece is read without its marks and written back as it was`() {
        val pieces = mapOf(
            "```kotlin\nval a = 1\n\nval b\n```" to
                PieceContent.Code("kotlin", "val a = 1\n\nval b"),
            "```query\ncolumns: [tags]\n```" to PieceContent.Query("columns: [tags]"),
            "[[Arepas]]" to
                PieceContent.Link("Arepas", "Arepas", true),
            "[[Arepas#Dough|the dough]]" to
                PieceContent.Link("the dough", "Arepas#Dough", true),
            "[a site](https://example.com)" to
                PieceContent.Link("a site", "https://example.com", false),
            "![A video](https://youtu.be/abcdefghijk)" to
                PieceContent.Title("A video", "https://youtu.be/abcdefghijk")
        )

        assertEquals(
            pieces.map { (written, content) ->
                content to written
            },
            pieces.map { (written, content) ->
                PieceText.read(written = written) to PieceText.write(content)
            }
        )
    }

    @Test
    fun `what would end a piece early is written so it does not`() {
        val written = listOf(
            PieceContent.Code("", "```\ninside\n```"),
            PieceContent.Link("a | b]", "Arepas", true),
            PieceContent.Link("", "https://a.b/c (d)", false)
        ).map { PieceText.write(it) }

        assertEquals(
            listOf(
                "````\n```\ninside\n```\n````",
                "[[Arepas|a  b]]",
                "[https://a.b/c (d)](https://a.b/c%20%28d%29)"
            ),
            written
        )
    }

    @Test
    fun `a note's link with a web address is written as a link to the web`() {
        val link = PieceContent.Link("a", "https://example.com", true)

        assertEquals(
            "[a](https://example.com)",
            PieceText.write(link)
        )
    }

    @Test
    fun `an address alone is edited as a link that shows it`() {
        val site = "https://example.com"
        val link = PieceContent.Link(site, site, false)

        assertEquals(
            listOf(link, link),
            listOf(site, "<$site>").map { PieceText.read(it) }
        )

        assertEquals(
            "<$site>",
            PieceText.write(link)
        )
    }

    @Test
    fun `a web link's own title is kept as it was written`() {
        val written = "[a site](https://example.com \"The first site\")"
        val link = PieceText.read(written)

        assertEquals(
            written,
            link?.let { PieceText.write(it) }
        )
    }

    @Test
    fun `in a table a link keeps its row's columns, read and written`() {
        val written = "[[Arepas\\|the arepas]]"
        val link = PieceContent.Link("the arepas", "Arepas", true)

        assertEquals(
            link to written,
            PieceText.read(written) to PieceText.write(link, true)
        )
    }

    @Test
    fun `a picture takes a width, changes it and goes back to its own`() {
        assertEquals(
            listOf(
                "![[a.png|400]]",
                "![[a.png|200]]",
                "![[a.png]]",
                "![The dough|400](a.png)",
                "![The dough](a.png)"
            ),
            listOf(
                PieceText.withWidth("![[a.png]]", 400),
                PieceText.withWidth("![[a.png|400]]", 200),
                PieceText.withWidth("![[a.png|400]]", null),
                PieceText.withWidth("![The dough](a.png)", 400),
                PieceText.withWidth("![The dough|400](a.png)", null)
            )
        )
    }

    @Test
    fun `an embed's caption stays when its picture takes a width, in a table too`() {
        assertEquals(
            listOf("![[a.png|The dough|400]]", "![[a.png|The dough|200]]", "![[a.png|The dough]]") +
                listOf("![[a.png\\|The dough\\|200]]", "![The dough\\|200](a.png)"),
            listOf(
                PieceText.withWidth("![[a.png|The dough]]", 400),
                PieceText.withWidth("![[a.png|The dough|400]]", 200),
                PieceText.withWidth("![[a.png|The dough|400x300]]", null),
                PieceText.withWidth("![[a.png\\|The dough\\|400]]", 200),
                PieceText.withWidth("![The dough\\|400](a.png)", 200)
            )
        )
    }

    @Test
    fun `a backtick run indented past a fence's reach does not lengthen the fence`() {
        assertEquals(
            "```\n    ````\nx\n```",
            PieceText.write(
                PieceContent.Code("", "    ````\nx")
            )
        )
    }
}
