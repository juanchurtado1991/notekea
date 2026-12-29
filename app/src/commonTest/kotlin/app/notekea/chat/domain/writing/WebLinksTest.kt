package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the chat writes links only where the turn has been, and cites only what it opened. */
class WebLinksTest {
    private val flights = "https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisboa.html"
    private val train = "https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-sintra/"
    private val next = "https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-sintra/2"

    private val pages = listOf(
        ReadPage(flights, "Vuelos desde 25 €."),
        ReadPage(train, "Tren desde Rossio. Sigue en $next")
    )

    private val garden = ReadPage("https://garden.org/a", "Roses. More at [Roses](https://roses.net/prune).")

    @Test
    fun `an address a letter off a page's is set back to it, its case too`() {
        val texts = listOf(
            "Vuelo a 25 € [fuente](https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisbo.html).",
            "Tren: https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-Sintra/"
        )

        assertEquals(
            listOf("Vuelo a 25 € [fuente]($flights).", "Tren: $train"),
            texts.map { WebLinks(pages).kept(it) }
        )
    }

    @Test
    fun `a right address keeps the marks around it, and one a page writes stays`() {
        val texts = listOf(
            "`$flights` y **$train**, | $flights|",
            "Sigue en $next"
        )

        assertEquals(
            texts,
            texts.map { WebLinks(pages).kept(it) }
        )
    }

    @Test
    fun `a note written from notes alone keeps their address, and no other`() {
        val text = "Ver $flights"

        assertEquals(
            listOf(text, "Ver"),
            listOf(listOf(text), emptyList()).map { WebLinks(own = it).kept(text) }
        )
    }

    // Review: an address with brackets of its own, as Wikipedia's, is unwrapped too.
    @Test
    fun `a page's link wrapped as a note's is unwrapped, brackets in its address and all`() {
        val address = "https://es.wikipedia.org/wiki/Ocimum_(planta)"
        val page = ReadPage(address, "Ocimum.")
        val text = "- Albahaca [[es.wikipedia.org]($address)]."
        val expected = "- Albahaca [es.wikipedia.org]($address)."
        val kept = WebLinks(listOf(page)).kept(text)
        assertEquals(expected, kept)
    }

    // Of an open set of web tasks (2026-12-28): an address altered in one place led nowhere.
    @Test
    fun `an address never seen becomes the one page opened on its site, and goes when there are two or none`() {
        val other = ReadPage("https://www.skyscanner.es/hoteles", "Hoteles.")
        val written = "Hay vuelos baratos [skyscanner.es](https://www.skyscanner.es/rutas/mad-xqzlis)."

        assertEquals(
            listOf("Hay vuelos baratos [skyscanner.es]($flights).", "Hay vuelos baratos.", "Hay vuelos baratos."),
            listOf(pages, pages + other, emptyList()).map { WebLinks(it).kept(written) }
        )
    }

    @Test
    fun `an address is the one known but for its query only when no other is`() {
        val known = listOf("https://shop.org/tea?id=1", "https://shop.org/tea?id=2")
        val written = "Try [the green tea](https://shop.org/tea?utm=chat) now."

        assertEquals(
            listOf("Try [the green tea](${known.first()}) now.", "Try the green tea now."),
            listOf(known.take(1), known).map { WebLinks(own = listOf(it.joinToString("\n"))).kept(written) }
        )
    }

    // A held-out web task (2026-12-28): links seen inside a page read stood as the sources of the answer.
    @Test
    fun `a link only seen in a page is no source, and the page that gave it is`() {
        val texts = listOf(
            "Prune it in March [roses.net](https://roses.net/prune).",
            "Prune it in March ([https://roses.net/prune](https://roses.net/prune)).",
            "According to [roses.net](https://roses.net/prune) it is pruned in March."
        )

        assertEquals(
            listOf(
                "Prune it in March [garden.org](https://garden.org/a).",
                "Prune it in March ([garden.org](https://garden.org/a)).",
                "According to roses.net it is pruned in March. ([garden.org](https://garden.org/a))"
            ),
            texts.map { WebLinks(listOf(garden)).kept(it) }
        )
    }

    @Test
    fun `the page that says the line is its source before the one that holds the link`() {
        val shed = ReadPage("https://shed.org/b", "Climbing roses are pruned in March, before the buds open.")
        val line = "Climbing roses are pruned in March before buds open"

        assertEquals(
            "$line [shed.org](${shed.address}).",
            WebLinks(listOf(garden, shed)).kept("$line [roses.net](https://roses.net/prune).")
        )
    }

    @Test
    fun `a link two pages hold is no source of either, and its line is left with no link`() {
        val twin = ReadPage("https://twin.org/c", garden.text)

        assertEquals(
            "Prune it in March.",
            WebLinks(listOf(garden, twin)).kept("Prune it in March [roses.net](https://roses.net/prune).")
        )
    }

    @Test
    fun `a link asked for stays, alone in its item or its cell, or by a name of its own`() {
        val texts = listOf(
            "- [roses.net](https://roses.net/prune)",
            "2. https://roses.net/prune",
            "> [roses.net](https://roses.net/prune)",
            "| Roses | [roses.net](https://roses.net/prune) |",
            "See the [guide to pruning](https://roses.net/prune) too."
        )

        assertEquals(texts, texts.map { WebLinks(listOf(garden)).kept(it) })
    }

    @Test
    fun `a cell and a quote are checked as any line is, and code is left as written`() {
        val texts = listOf(
            "| March | cut low [garden.org](https://garden.org/aa) |",
            "> Prune it [garden.org](https://garden.org/aa).",
            "Call `get(\"https://garden.org/aa\")`",
            "```\nhttps://garden.org/aa\n```"
        )

        assertEquals(
            texts.take(2).map { it.replace("/aa", "/a") } + texts.drop(2),
            texts.map { WebLinks(listOf(garden)).kept(it) }
        )
    }

    @Test
    fun `an address with brackets in it is whole, in a link and alone`() {
        val page = ReadPage("https://en.wikipedia.org/wiki/Mint_(plant)", "Mint.")

        assertEquals(
            listOf("It spreads [mint](${page.address}).", "(see ${page.address})", "See."),
            listOf(
                "It spreads [mint](https://en.wikipedia.org/wiki/Mint_(plnt)).",
                "(see https://en.wikipedia.org/wiki/Mint_(plnt))",
                "See <https://made.up/x>."
            ).map { WebLinks(listOf(page)).kept(it) }
        )
    }

    @Test
    fun `in a script with no spaces the words beside an address stay`() {
        val tower = ReadPage("https://tower.jp/about", "東京タワーの高さは333メートルです。")

        assertEquals(
            listOf(
                "高さは333メートルです[tower.jp](${tower.address})。",
                "詳細は${tower.address}です。",
                "詳細は${tower.address}です。",
                "東京タワーは333メートルです。",
                "高いのは東京タワー。"
            ),
            listOf(
                "高さは333メートルです[tower.jp](https://tower.jp/abaut)。",
                "詳細は${tower.address}です。",
                "詳細はhttps://tower.jp/abautです。",
                "[東京タワー](https://made.up/x)は333メートルです。",
                "高いのは[東京タワー](https://made.up/x)。"
            ).map { WebLinks(listOf(tower)).kept(it) }
        )
    }

    @Test
    fun `a label that names another address takes the site it leads to`() {
        assertEquals(
            listOf("Prune it [garden.org](https://garden.org/a).", "Prune it [the guide](https://garden.org/a)."),
            listOf(
                "Prune it [roses.net](https://garden.org/a).",
                "Prune it [the guide](https://garden.org/a)."
            ).map { WebLinks(listOf(garden)).kept(it) }
        )
    }

    @Test
    fun `a line that was a made-up link alone goes, and one that says something is cited by what it says`() {
        val said = "Climbing roses need a wall, plenty of water and sun."
        val page = ReadPage("https://wall.org/roses", said)

        val cited = "- $said ([wall.org](${page.address}))"
        val linked = "- See [the wall](${page.address})."

        assertEquals(
            listOf(cited, "$linked\n$cited"),
            listOf("- [made.up](https://made.up/x)", linked).map {
                WebLinks(listOf(page)).kept("$it\n- $said [made.up](https://made.up/y)")
            }
        )
    }

    @Test
    fun `a link to a site the turn never saw is taken out, and a page read keeps its link`() {
        val known = "read \"Greenhouse\": status active\nread \"Budget 2026\": total 9,600 USD\n" +
            "fetch https://en.wikipedia.org/wiki/Lisbon: 545,000"

        assertEquals(
            listOf(
                "The status is **active**.",
                "The total is **9,600 USD**, in Budget 2026.",
                "Rosa's phone is **8855-2310**.",
                "Lisbon has 545,000 people [Wikipedia](https://en.wikipedia.org/wiki/Lisbon)."
            ),
            listOf(
                "The status is **active** [site](https://example.com/greenhouse).",
                "The total is **9,600 USD**, in [Budget 2026](https://example.com/budget-2026).",
                "Rosa's phone is **8855-2310** [read \"Rosa Quesada\"](https://example.com/notes/Rosa%20Quesada).",
                "Lisbon has 545,000 people [Wikipedia](https://en.wikipedia.org/wiki/Lisbon)."
            ).map { WebLinks(own = listOf(known)).kept(it) }
        )
    }

    // Case 3.3-10 (2026-12-28): a note's path written as an address, spaces and all, was no link to look at.
    @Test
    fun `a note's path written as a web address is its name alone, and a link within the vault stays`() {
        assertEquals(
            "Ci sono Recipes/Pasta e fagioli e [Dune](Books/My Dune.md).",
            WebLinks(own = listOf("Recipes: 1 note (Pasta e fagioli)")).kept(
                "Ci sono [Recipes/Pasta e fagioli](https://Recipes/Pasta e fagioli) e [Dune](Books/My Dune.md)."
            )
        )
    }

    // Step 9 of the review of 2026-12-19: no list of empty words, in two languages, says which words of a made-up
    // link go; those the turn never saw go with it, in any language, and those it read stay.
    @Test
    fun `a made-up link's words stay only when the turn has seen them`() {
        val known = "read \"Arepas\": corn flour and salt"

        assertEquals(
            listOf("Corn flour, from Arepas.", "Corn flour."),
            listOf(
                "Corn flour, from [Arepas](https://example.com/arepas).",
                "Corn flour [Quelle](https://example.com/arepas)."
            ).map { WebLinks(own = listOf(known)).kept(it) }
        )
    }

    // The code review of 2026-11-22: a page read at an address with a query and no path was a site of its own, and the
    // links to it were taken out.
    @Test
    fun `a link to a site the turn read leads to its page, however that address ended or was written`() {
        val page = ReadPage("https://FAO.org?lang=en", "2.3 million tonnes")

        assertEquals(
            listOf("It grows 2.3 million tonnes [FAO](${page.address}).", "[FAO](${page.address})"),
            listOf(
                "It grows 2.3 million tonnes [FAO](https://www.fao.org/data).",
                "[FAO](https://fao.org/)"
            ).map { WebLinks(listOf(page)).kept(it) }
        )
    }

    // The first batch's web 4 (2026-12-15): "09:30-17:30 [https://…/hours]" could not be opened.
    @Test
    fun `an address in brackets alone is made a link, and a whole link stays as it is`() {
        val answers = listOf(
            "Open 09:30 [https://abbey.pt/hours].",
            "Open 09:30 [https://abbey.pt/hours](https://abbey.pt/hours)."
        )

        assertEquals(
            listOf("Open 09:30 [abbey.pt](https://abbey.pt/hours).", answers.last()),
            answers.map {
                WebLinks(listOf(ReadPage("https://abbey.pt/hours", "Open 09:30"))).kept(it)
            }
        )
    }

    // Review 2026-12-11: every "[ ]" and "()" of an answer went, a task's box and a call's brackets too.
    @Test
    fun `only the brackets a dropped link left behind go, a task's box and a call's stay`() {
        assertEquals(
            listOf(
                "- [ ] Buy milk\n- [ ] Call `save()`",
                "The status is active."
            ),
            listOf(
                "- [ ] Buy milk\n- [ ] Call `save()`",
                "The status is active ([site](https://example.com/greenhouse))."
            ).map { WebLinks().kept(it) }
        )
    }
}
