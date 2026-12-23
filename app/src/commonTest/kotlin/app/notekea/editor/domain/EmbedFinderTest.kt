package app.notekea.editor.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class EmbedFinderTest {
    private val finder = EmbedFinder()

    @Test
    fun `wiki and markdown embeds of files are found with their width, caption and whether they fill their line`() {
        val text =
            """
            ![[Pasted image 20261026143005.png]]
            See ![[photo.jpg|300]] and ![[manual.pdf|The manual]].
            ![A plate|250](images/arepas%20plate.png)
            ![](<images/with space.png>)
            """.trimIndent()

        assertEquals(
            listOf(
                Triple("Pasted image 20261026143005.png", null as Int?, true),
                Triple("photo.jpg", 300, false),
                Triple("manual.pdf", null, false),
                Triple("images/arepas plate.png", 250, true),
                Triple("images/with space.png", null, true)
            ),
            finder.embeds(text = text).map { Triple(it.target, it.width, it.isOwnLine) }
        )

        assertEquals(
            listOf(null, null, "The manual", "A plate", null),
            finder.embeds(text = text).map { it.label }
        )
    }

    @Test
    fun `embedded notes are found too, with or without a section, and a Markdown embed only of a file`() {
        val text = "![[Arepas]]\n![[Recipes/Arepas.md#Dough]]\n![[plate.png]]\n![a](Arepas.md) ![b](Release%201.2)"

        assertEquals(
            listOf("Arepas", "Recipes/Arepas.md#Dough", "plate.png"),
            finder.embeds(text = text).map { it.target }
        )
    }

    @Test
    fun `anything in code is left out, and ranges point at the embed in the text`() {
        val text = "`![[inline.png]]`\n```\n![[fenced.png]]\n```\nEnd ![[end.png]]"

        val embeds = finder.embeds(text)

        assertEquals(
            listOf("![[end.png]]"),
            embeds.map { text.substring(it.range) }
        )
    }

    @Test
    fun `an embed in a table cell, its pipe escaped, keeps its file and width`() {
        val embeds = finder.embeds(
            "| Dish | Photo |\n| --- | --- |\n| Arepas | ![[Arepas plate.png\\|80]] |"
        )

        assertEquals(
            listOf(Triple("Arepas plate.png", 80 as Int?, false)),
            embeds.map { Triple(it.target, it.width, it.isOwnLine) }
        )
    }

    @Test
    fun `an embed with a caption and a width keeps both, a size with its height too`() {
        val text = "![[a.png|The dough|300]] ![[a.png\\|The dough\\|300x200]] ![The dough|300](a.png) ![[a.png|2 eggs]]"

        assertEquals(
            List(3) { "The dough" to 300 as Int? } + ("2 eggs" to null),
            finder.embeds(text = text).map { it.label to it.width }
        )
    }

    @Test
    fun `a shorter fence inside a longer one does not end the code`() {
        val text = "````\n```\n![[inside.png]]\n````\n![[outside.png]]"

        assertEquals(
            listOf("outside.png"),
            EmbedFinder().embeds(text = text).map { it.target }
        )
    }

    @Test
    fun `an embed's path may hold one level of parentheses`() {
        assertEquals(
            listOf("img/plate (1).png"),
            finder.embeds(text = "![A plate](img/plate%20(1).png)").map { it.target }
        )
    }
}
