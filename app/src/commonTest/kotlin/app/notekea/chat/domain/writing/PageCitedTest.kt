package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Held-out web 5 (batch 17b, 2026-12-12): a note of companion plants written from three pages had a callout of
 * plants to avoid with no link. A line a page backs cites it; a line none backs, a heading or a linked line do not.
 */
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

    // The eleventh review of 2026-12-20: every sign at a title's ends was trimmed, so "Learning C#" was read as
    // "Learning C" and cited a page about learning curves. The twelfth and thirteenth: a name's own sign is kept
    // (`C#`), a word's combining mark too (a Devanagari vowel sign, so "कहानी" is not "कहान" of "कहानियाँ"), and
    // every other mark at a title's ends is trimmed again: a bullet, a star, an emoji, CJK brackets, a note's number.
    // The fourteenth: `+` and `%` are kept too (`C++`, `100%`), and an emoji's variation selector, joiner and skin
    // tone are no word's marks: `❤️` and `👩🏽‍💻` are trimmed as `🌋` is. The fifteenth: a keycap (`1️⃣`) is no
    // digit and a letter-like symbol shown as emoji (`ℹ️`) no letter, both trimmed. The sixteenth: only at a title's
    // ends, its middle kept as written (`I ❤️ NY Cookbook`, `Top 1️⃣0️⃣ recetas`). The seventeenth: a selector right
    // after the last letter is no word's mark (`estación︎`), a name's sign keeps its place before one (`C#️`,
    // `100%️`), and only a symbol is shown as emoji, so a letter's vowel sign before U+FE0F stays (`कहानी️`). The
    // eighteenth: a lone U+FE0F after the last letter is trimmed too (`estación️`), and a keycap is never a name's
    // sign, so `- Learning C#️⃣` reads "Learning C" and a page about learning curves is cited (a limit, documented).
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
            "- गोदान की कहानी️"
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
            "- Learning C#️⃣",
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
