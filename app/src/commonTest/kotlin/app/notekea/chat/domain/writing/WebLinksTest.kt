package app.notekea.chat.domain.writing

import kotlin.test.Test
import kotlin.test.assertEquals

/** What the chat writes links only to addresses the turn knows, and cites the page opened that says a line. */
class WebLinksTest {
    private val flights = "https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisboa.html"
    private val train = "https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-sintra/"
    private val next = "https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-sintra/2"

    private val pages = listOf(
        ReadPage(flights, "Vuelos desde 25 €."),
        ReadPage(train, "Tren desde Rossio. Sigue en $next")
    )

    private val climbers = ReadPage(
        "https://garden.org/a",
        "Climbing roses are pruned in March, before the buds open, says [a club](https://club.org).\n$APART\nMore at [Roses]($SEEN)."
    )

    @Test
    fun `an address a letter off a page's is set back to it, its case too`() {
        val texts = listOf(
            "Vuelo a 25 € [skyscanner.es](https://www.skyscanner.es/rutas-aereas/mad/lis/madrid-barajas-a-lisbo.html).",
            "Tren: [site](https://www.viajeroscallejeros.com/como-ir-de-lisboa-a-Sintra/)"
        )

        assertEquals(
            listOf("Vuelo a 25 € [skyscanner.es]($flights).", "Tren: [viajeroscallejeros.com]($train)"),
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
            listOf(text, "Ver skyscanner.es"),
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
            listOf("Hay vuelos baratos [skyscanner.es]($flights).") +
                List(2) { "Hay vuelos baratos skyscanner.es." },
            listOf(pages, pages + other, emptyList()).map { WebLinks(it).kept(written) }
        )
    }

    @Test
    fun `an item under another is no code, however deep, nor a line under text`() {
        val link = "[garden.org](https://garden.org/aa)"
        val text = "- Trip\n\n    - $link\n\nMore at\n    $link"
        assertEquals(text.replace("/aa", "/a"), WebLinks(listOf(climbers)).kept(text))
    }

    @Test
    fun `a cell and a quote are checked as any line is, and code is left as written`() {
        val texts = listOf(
            "| March | cut low [garden.org](https://garden.org/aa) |",
            "> Prune it [garden.org](https://garden.org/aa).",
            "Call `get(\"https://garden.org/aa\")`",
            "```\nhttps://garden.org/aa\n```",
            "So:\n\n    curl https://garden.org/aa\n\n    curl https://garden.org/ab"
        )

        assertEquals(
            texts.take(2).map { it.replace("/aa", "/a") } + texts.drop(2),
            texts.map { WebLinks(listOf(climbers)).kept(it) }
        )
    }

    @Test
    fun `an address with brackets in it is whole, in a link and alone`() {
        val page = ReadPage("https://en.wikipedia.org/wiki/Mint_(plant)", "Mint.")

        assertEquals(
            listOf("It spreads mint.", "(see en.wikipedia.org)", "[mint](${page.address})", "See made.up."),
            listOf(
                "It spreads [mint](https://en.wikipedia.org/wiki/Mint_(plnt)).",
                "(see https://en.wikipedia.org/wiki/Mint_(plnt))",
                "[mint](${page.address})",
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
                "詳細はtower.jpです。",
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
    fun `a link to a site the turn never saw is taken out, and a page read keeps its link`() {
        val known = "read \"Greenhouse\": status active\nread \"Budget 2026\": total 9,600 USD\n" +
            "fetch https://en.wikipedia.org/wiki/Lisbon: 545,000"

        assertEquals(
            listOf(
                "The status is **active** site.",
                "The total is **9,600 USD**, in Budget 2026.",
                "Rosa's phone is **8855-2310** read \"Rosa Quesada\".",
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

    // A held-out web task (2026-12-28): links seen inside a page read stood as the sources of the answer.
    @Test
    fun `a source only seen inside a page leads to the opened page that says its line`() {
        val said = "Climbing roses are pruned in March before buds open"
        val linked = "([garden.org](${climbers.address}))"

        assertEquals(
            List(3) { "$said $linked." } + listOf("| $said | [garden.org](${climbers.address}) |"),
            listOf(
                "$said ([roses.net]($SEEN)).",
                "$said ([$SEEN]($SEEN)).",
                "$said ([site]($SEEN)).",
                "| $said | [roses.net]($SEEN) |"
            ).map { WebLinks(listOf(climbers)).kept(it) }
        )
    }

    // A web task (2026-12-29): an address copied wrong left the word "site" where the source should be.
    @Test
    fun `a source copied wrong leads to the opened page that says its line, and to none when no page does`() {
        val said = "Climbing roses are pruned in March before buds open"

        assertEquals(
            listOf("$said ([garden.org](${climbers.address})).", "Lavender likes dry sunny ground (site)."),
            listOf("$said ([site]($MADE_UP)).", "Lavender likes dry sunny ground ([site]($MADE_UP)).")
                .map { WebLinks(listOf(climbers)).kept(it) }
        )
    }

    @Test
    fun `a link the turn knows stays, unless it is such a source`() {
        val said = "Climbing roses are pruned in March before buds open"

        val texts = listOf(
            "- [roses.net]($SEEN)",
            "The official site is [roses.net]($SEEN).",
            "$said, says the [guide to pruning]($SEEN).",
            "* **$said** ([roses.net]($SEEN#when \"Pruning\"))"
        )

        val asSeen = texts.take(3).map { WebLinks(listOf(climbers)).kept(it) }
        val asResult = WebLinks(listOf(climbers), results = listOf("Pruning\n$SEEN\nIn March.")).kept(texts.last())
        assertEquals(texts, asSeen + asResult)
    }

    // The second review of 2026-12-29: what the page tells of is the link itself, and it became the page's own.
    @Test
    fun `a link the page gives where it says the line stays`() {
        val lines = listOf(
            "The official site of Pena Palace is [parquesdesintra.pt](https://parquesdesintra.pt/en).",
            "Buy climbing roses and lavender seeds at [roses.net](https://roses.net/shop).",
            "- The Prado Museum shows Spanish paintings by Goya [museodelprado.es](https://www.museodelprado.es/)",
            "- The Thyssen Museum shows modern paintings by Hopper [museothyssen.org](https://www.museothyssen.org/)"
        )

        val blog = ReadPage(
            "https://blog.org/spain",
            "The official site of Pena Palace is [Parques de Sintra](https://parquesdesintra.pt/en). $APART\n" +
                "Buy climbing roses and lavender seeds at [the shop](https://roses.net/shop). $APART\n" +
                "- [Prado Museum](https://www.museodelprado.es/): Spanish paintings, by Goya\n" +
                "- [Thyssen Museum](https://www.museothyssen.org/): modern paintings, by Hopper"
        )

        assertEquals(lines, lines.map { WebLinks(listOf(blog)).kept(it) })
    }

    @Test
    fun `an address with no path leads to the one page opened on its site`() {
        assertEquals(
            "More at ${climbers.address} or [garden.org](${climbers.address}).",
            WebLinks(
                listOf(climbers)
            ).kept("More at https://garden.org or [https://garden.org/](https://garden.org/b).")
        )
    }

    // The review of 2026-12-29: a link's words led to another page, or went with it.
    @Test
    fun `the words of a link to nowhere always stay, and never lead to another page`() {
        val arepa = ReadPage("https://es.wikipedia.org/wiki/Arepa", "Arepa.")
        val site = "https://es.wikipedia.org/wiki"

        assertEquals(
            listOf(
                "Como la Cachapa.",
                "- Dune: a desert planet",
                "Read Dune, Emma and Ulysses.",
                "## Sources\n- made.up",
                "What is it?::made.up",
                "[2]: made.up",
                "<a href=\"made.up\">Dune</a>",
                "Its official site is kotlinlang.org.",
                "Open localhost:8080 in the browser",
                "Run curl api.github.com to list them",
                "The status is active (site).",
                "See Dune (made.up) now",
                "Cachapa: es.wikipedia.org",
                "See Official site: ${arepa.address}"
            ),
            listOf(
                "Como la [Cachapa]($site/Cachapa).",
                "- [Dune]($MADE_UP): a desert planet",
                "Read [Dune]($MADE_UP), [Emma]($MADE_UP) and [Ulysses]($MADE_UP).",
                "## Sources\n- [$MADE_UP]($MADE_UP)",
                "What is it?::$MADE_UP",
                "[2]: $MADE_UP",
                "<a href=\"$MADE_UP\">Dune</a>",
                "Its official site is https://kotlinlang.org.",
                "Open http://localhost:8080 in the browser",
                "Run curl https://api.github.com/users to list them",
                "The status is active ([site]($MADE_UP)).",
                "See [Dune ($MADE_UP)]($MADE_UP) now",
                "Cachapa: $site/Cachapa",
                "See [Official site: https://es.wikipedia.org]($site/Cachapa)"
            ).map { WebLinks(listOf(arepa)).kept(it) }
        )
    }

    @Test
    fun `a site the person writes with no scheme is theirs`() {
        val links = WebLinks(own = listOf("add cp.pt to my trip note, and www.renfe.com/es too"))
        val text = "- [cp.pt](https://www.cp.pt/)\n- [Renfe](https://www.renfe.com/es)"
        assertEquals(text, links.kept(text))
    }

    @Test
    fun `an address with letters of a script with no spaces is known whole`() {
        val tokyo = ReadPage("https://a.jp/東京", "Tokyo.")
        assertEquals("https://a.jp/東京です", WebLinks(listOf(tokyo)).kept("https://a.jp/東京です"))
    }

    @Test
    fun `a page known by another query is another page`() {
        val shop = "https://shop.org/tea?id=1"

        assertEquals(
            "Try the green tea or [the black]($shop).",
            WebLinks(own = listOf(shop)).kept("Try [the green tea](https://shop.org/tea?id=2) or [the black]($shop).")
        )
    }

    @Test
    fun `a known address keeps its place in the page and title, and case counts but in its site`() {
        val texts = listOf("[Roses](https://Garden.org/a#March \"Roses\")", "[Roses](https://garden.org/A)")

        assertEquals(
            listOf(texts.first(), "Roses"),
            texts.map { WebLinks(listOf(climbers)).kept(it) }
        )
    }

    // Four thousand spaces took 0.66 s and twenty thousand 29: read again from each of these, they would not end.
    @Test
    fun `a long run of spaces is read once`() {
        val spaces = " ".repeat(2_000_000)
        assertEquals("a${spaces}made.up", WebLinks().kept("a$spaces$MADE_UP"))
    }

    private companion object {
        // More words than one stretch of a page holds.
        val APART = List(60) { "${1000 + it}" }.joinToString(" ")

        const val SEEN = "https://roses.net/prune"
        const val MADE_UP = "https://made.up/x"
    }
}
