package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** A line a page backs cites it; a line none backs, a heading or a linked line do not. */
class PageCitedTest {
    @Test
    fun `a line whose words are close together on a page cites it, scattered words, properties and code do not`() {
        val filler = List(size = 30) { "jardín huerta riego compost" }.joinToString(" ")

        val page = ReadPage(
            "https://www.garvillo.com/es/plantas",
            "Plantas acompañantes. No plantar hinojo cerca del pimiento: segrega fenoles. $filler " +
                "El maíz crece alto. $filler Protege la cosecha del viento."
        )

        val text = listOf(
            "---",
            "tags: plantas, pimiento, hinojo, fenoles",
            "---",
            "- Hinojo: segrega fenoles, no plantar cerca del pimiento.",
            "- El maíz alto protege la cosecha.",
            "```",
            "hinojo segrega fenoles pimiento",
            "```"
        ).joinToString("\n")

        assertEquals(
            listOf(
                "---",
                "tags: plantas, pimiento, hinojo, fenoles",
                "---",
                "- Hinojo: segrega fenoles, no plantar cerca del pimiento. ([garvillo.com](https://www.garvillo.com/es/plantas))",
                "- El maíz alto protege la cosecha.",
                "```",
                "hinojo segrega fenoles pimiento",
                "```"
            ),
            PageCited.of(text, listOf(page)).lines()
        )
    }

    @Test
    fun `a line a page backs cites that page, others stay as written`() {
        val pages = listOf(
            ReadPage(
                "https://www.garvillo.com/es/plantas",
                "Plantas acompañantes. No plantar hinojo cerca del pimiento: segrega fenoles."
            ),
            ReadPage(
                "https://kardes.org/pimiento",
                "El cebollino ahuyenta pulgones."
            )
        )

        val text = listOf(
            "## Conflictos",
            "- Hinojo: segrega fenoles, no plantar cerca del pimiento.",
            "- La luna llena favorece la siembra de cualquier planta.",
            "- Cebollino: ahuyenta pulgones [site](https://kardes.org/pimiento)"
        ).joinToString("\n")

        assertEquals(
            listOf(
                "## Conflictos",
                "- Hinojo: segrega fenoles, no plantar cerca del pimiento. ([garvillo.com](https://www.garvillo.com/es/plantas))",
                "- La luna llena favorece la siembra de cualquier planta.",
                "- Cebollino: ahuyenta pulgones [site](https://kardes.org/pimiento)"
            ),
            PageCited.of(text, pages).lines()
        )
    }

    // The third review of 2026-12-20: any line opened by "#" was taken for a heading ("#1 …" too), and only a wiki
    // link made a line linked already; a heading and a tag line are marks, a note's Markdown link is a link.
    @Test
    fun `a line opened by a number sign is a claim, a tag line and a line with a note's link are not`() {
        val page = ReadPage(
            "https://www.garvillo.com/es/plantas",
            "Plantas acompañantes. No plantar hinojo cerca del pimiento: segrega fenoles."
        )

        val lines = listOf(
            "#1 hinojo: segrega fenoles, no plantar cerca del pimiento.",
            "#plantas hinojo: segrega fenoles, no plantar cerca del pimiento.",
            "Hinojo: segrega fenoles, no plantar cerca del pimiento, [ver](Plantas.md)."
        )

        assertEquals(
            listOf(true, false, false),
            lines.map {
                "garvillo.com" in PageCited.of(it, listOf(page))
            }
        )
    }

    // Suite3 web 5 (batch 17w, 2026-12-13): "Pinch… encourage" of a page's "Pinching… encourages" was left uncited.
    @Test
    fun `a line cites the page that writes its words in another form, a short one sharing two does not`() {
        val page = ReadPage(
            "https://www.gardeningknowhow.com/basil",
            "Pinching the top cluster of leaves on young plants encourages a bushier, more compact plant."
        )

        val text = listOf(
            "- Pinch the top cluster of leaves on young plants to encourage a bushier growth.",
            "- Consider companion planting."
        ).joinToString("\n")

        assertEquals(
            listOf(
                "- Pinch the top cluster of leaves on young plants to encourage a bushier growth. " +
                    "([gardeningknowhow.com](https://www.gardeningknowhow.com/basil))",
                "- Consider companion planting."
            ),
            PageCited.of(text, listOf(page)).lines()
        )
    }

    // Held-out web 5 again (2026-12-15): seventeen plants in a table, and the sites written bare at the end.
    private val kardes = ReadPage(
        "https://kardes.org/pimiento",
        "Las cebollas alejan gusanos, pulgones y babosas. Las caléndulas repelen insectos y nematodos dañinos."
    )

    private val link = "[kardes.org](https://kardes.org/pimiento)"

    private val table = listOf(
        "| Planta | Beneficio |",
        "| --- | --- |",
        "| Cebollas | Alejan gusanos, pulgones y babosas. |",
        "| Caléndulas | Repelen insectos y nematodos dañinos. |"
    )

    @Test
    fun `a table its pages back links them under it, not in code, nor linked already, nor backed by half`() {
        val own = listOf("| Ajo | Lo que sembró la abuela Rosa. |", "| Maíz | Cerca del pozo viejo. |")

        val fenced = listOf("```") + table + "```"
        val sourced = table + listOf("", "Fuente: $link")

        val texts = listOf(
            table + "Riego regular.",
            fenced,
            sourced,
            table + own
        )

        val linked = table + listOf("", link, "", "Riego regular.")

        assertEquals(
            listOf(linked, fenced, sourced, table + own),
            texts.map {
                PageCited
                    .tablesOf(
                        it.joinToString("\n"),
                        listOf(kardes)
                    ).lines()
            }
        )
    }

    // The ninth review of 2026-12-20: a line was read for a page's name by trimming brackets, stars and quotes, so
    // italic, struck or highlighted words, and a link's label, were looked for with their marks. The tenth: a title
    // in brackets alone, no link but CommonMark's text, was read with its brackets since the ninth.
    @Test
    fun `a line names a page's title as its words read, without links or emphasis marks`() {
        val book = ReadPage(
            "https://libros.example.org/jemisin",
            "La quinta estación es la primera novela de la trilogía de la Tierra Fragmentada."
        )

        val other = ReadPage("https://other.example.org", "Nada que ver aquí.")

        val lines = listOf(
            "- _La quinta estación_",
            "- ~~La quinta estación~~",
            "- ==La quinta estación==",
            "- **La quinta estación**",
            "- [[Libro|La quinta estación]]",
            "- [La quinta estación]",
            "- \"La quinta estación\"",
            "- [[La quinta estación|Quinta]]"
        )

        assertEquals(
            lines.dropLast(n = 1).map { "$it\n\n[libros.example.org](${book.address})" } + lines.last(),
            lines.map {
                PageCited.underOf(it, listOf(other), listOf(book))
            }
        )
    }

    // Titles were looked for letter by letter, so "Learning C#" was in "Learning curves": a title is a run of whole
    // words, a word with its combining marks and the sign a name ends with, and no emoji, keycap or bracket is a word.
    @Test
    fun `a title keeps its own sign and marks, other marks around it left out`() {
        val page = ReadPage(
            "https://books.example.org",
            "Learning curves of new tools. La quinta estación, de N. K. Jemisin. गोदान की कहानियाँ पढ़ें। " +
                "한강의 소년이 온다 는 소설이다. 刘慈欣 三体 II 黑暗森林. Growth of 1000 cells. I ❤️ NY Cookbook. " +
                "Rock ♥︎ Roll. Top 1️⃣0️⃣ recetas. Notion™️ para todos."
        )

        val other = ReadPage("https://other.example.org", "Nada que ver aquí.")

        val apart = listOf(
            "- Learning C#",
            "- Learning C++",
            "- Growth of 100%",
            "- गोदान की कहानी",
            "- Learning C#️",
            "- Growth of 100%️",
            "- गोदान की कहानी️",
            "- Learning C#️⃣",
            "- La quinta est"
        )

        val cited = listOf(
            "- \"Learning curves.\"",
            "- 📚 La quinta estación",
            "- ✅ La quinta estación",
            "- ★ La quinta estación",
            "• La quinta estación",
            "- * La quinta estación *",
            "- → La quinta estación",
            "- La quinta estación¹",
            "- La quinta estación 🌋",
            "- La quinta estación ❤️",
            "- La quinta estación ✔️",
            "- La quinta estación ⭐️",
            "- La quinta estación ♥︎",
            "- La quinta estación 👩🏽‍💻",
            "- 1️⃣ La quinta estación",
            "**1️⃣ La quinta estación**",
            "- La quinta estación 1️⃣",
            "- La quinta estación ℹ️",
            "- I ❤️ NY Cookbook",
            "- Rock ♥︎ Roll",
            "- Top 1️⃣0️⃣ recetas",
            "- Notion™️ para todos",
            "- La quinta estación︎",
            "- La quinta estación️",
            "- Rock ♥︎ Roll︎",
            "- 「소년이 온다」",
            "- 《三体 II》"
        )

        assertEquals(
            apart + cited.map { "$it\n\n[books.example.org](${page.address})" },
            (apart + cited).map {
                PageCited.underOf(it, listOf(other), listOf(page))
            }
        )
    }

    @Test
    fun `a title in a script with no spaces between words is found inside a longer run`() {
        val page = ReadPage("https://books.example.org", "村上春樹の『海辺の カフカ』は長編小説。我读了三体 黑暗森林两遍。")
        val other = ReadPage("https://other.example.org", "Nada que ver aquí.")
        val titles = listOf("- 海辺の カフカ", "- 三体 黑暗森林")

        assertEquals(
            titles.map { "$it\n\n[books.example.org](${page.address})" },
            titles.map {
                PageCited.underOf(it, listOf(other), listOf(page))
            }
        )
    }

    // The eighteenth review of 2026-12-20: the sixteenth review's `.` before U+FE0F took a title's last letter with
    // it, so "Deep Work" ended "Deep Wor" and a page about "Deep Worry" was cited; a selector takes no letter now.
    @Test
    fun `a selector after a title's last letter takes no letter with it`() {
        val page = ReadPage(
            "https://books.example.org",
            "Deep Worry, and 三体 IV in stores."
        )

        val other = ReadPage("https://other.example.org", "Nada que ver aquí.")
        val apart = listOf("- Deep Work️", "- 三体 II️")

        assertEquals(
            apart,
            apart.map {
                PageCited.underOf(it, listOf(other), listOf(page))
            }
        )
    }
}
