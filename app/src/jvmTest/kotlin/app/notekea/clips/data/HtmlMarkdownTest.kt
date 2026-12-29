package app.notekea.clips.data

import app.notekea.clips.domain.FetchedPage
import app.notekea.core.domain.Outcome
import org.jsoup.Jsoup
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A clipped article keeps its shape as Markdown: headings, lists, code and tables, without the site's menu and buttons.
 */
class HtmlMarkdownTest {
    private val filler =
        "This tutorial explains in full sentences how a theme is made from its first file to its last. "

    private val html =
        """
        <html><head><title>Make a theme</title></head><body>
        <nav><a href="/">Home</a><a href="/docs">Docs</a></nav>
        <main>
          <h1>Make a theme</h1>
          <div class="breadcrumbs"><a href="/docs">Docs</a></div>
          <p>A <strong>theme</strong> is made of <em>files</em>, see <a href="/docs/files">the files</a>.</p>
          <p>${filler.repeat(6)}</p>
          <h2>Steps</h2>
          <ol><li>Create <code>style.css</code><ul><li>Add a header</li></ul></li><li>Activate it</li></ol>
          <pre><code class="language-php"><span class="line">&lt;?php</span><span class="line">get_header();</span></code></pre>
          <table><tr><th>File</th><th>Use</th></tr><tr><td>style.css</td><td>Styles</td></tr></table>
          <blockquote><p>Keep it small.</p></blockquote>
          <div style="display: none">Hidden words</div>
          <button>Copy</button>
        </main>
        <footer>Footer words</footer>
        </body></html>
        """.trimIndent()

    @Test
    fun `headings, lists, code, a table, a quote and links are written as Markdown, the page's chrome left out`() {
        val article = HtmlArticleExtractor().extract(
            page = FetchedPage("https://x.com/docs/theme", html)
        ) as Outcome.Success

        assertEquals(
            listOf(
                // One link alone may be the article's: nothing but its class says it is not.
                "[Docs](https://x.com/docs)",
                "A **theme** is made of *files*, see [the files](https://x.com/docs/files).",
                filler.repeat(6).trim(),
                "### Steps",
                "1. Create `style.css`\n   - Add a header\n2. Activate it",
                "```php\n<?php\nget_header();\n```",
                "| File | Use |\n| --- | --- |\n| style.css | Styles |",
                "> Keep it small."
            ),
            article.value.paragraphs
        )
    }

    // The words are in no list: a hidden part of a heading, a button, and links alone to this page or a copy of it.
    @Test
    fun `buttons and links to the page itself are left out in any language, a heading's and a list's links kept`() {
        val page =
            """
            <html><head><title>Making screens</title></head><body><main>
              <div><a href="/docs">Docs</a></div>
              <ul><li><a href="/guides">Guides</a></li><li><a href="/reference">Reference</a></li></ul>
              <h2>Layouts <span><x-actions hidden>Stay organized with collections</x-actions></span></h2>
              <div><a href="#top">Nach oben</a></div>
              <p>Compose lays out <a href="/rows">rows</a> and columns, as <a href="#rows">said here</a>.</p>
              <p>${filler.repeat(6)}</p>
              <div role="button">Kopieren</div>
              <p><a href="https://github.com/x/site/edit/main/docs/layouts.md">Bearbeiten</a></p>
              <h2><a href="#rows">Rows</a></h2>
              <ul><li><a href="/rows">Rows</a></li></ul>
              <p><a href="/docs/columns">Columns</a></p>
            </main></body></html>
            """.trimIndent()

        val article = HtmlArticleExtractor().extract(
            page = FetchedPage("https://x.com/docs/layouts", page)
        ) as Outcome.Success

        assertEquals(
            listOf(
                "### Layouts",
                "Compose lays out [rows](https://x.com/rows) and columns, as said here.",
                filler.repeat(6).trim(),
                "### Rows",
                "- [Rows](https://x.com/rows)",
                "[Columns](https://x.com/docs/columns)"
            ),
            article.value.paragraphs
        )
    }

    // Any element with "cookie", "sidebar" or "feedback" in its class or id was removed, whatever it held.
    @Test
    fun `an article keeps its text whatever its page calls its parts, without its table of contents`() {
        val page =
            """
            <html><head><title>Galletas de avena</title></head><body><main>
              <h1>Galletas de avena</h1>
              <div><a href="/">Inicio</a> › <a href="/recetas">Recetas</a></div>
              <ul><li><a href="#masa">La masa</a></li><li><a href="#horno">El horno</a></li></ul>
              <div class="cookie-recipe"><h2 id="masa">1. La masa</h2><p>${filler.repeat(6)}</p></div>
              <div id="sidebar-story" class="feedback">
                <h2 id="horno">El horno</h2><p>Doce minutos a 180 grados.</p>
              </div>
              <ul><li><a href="#masa">La masa</a> lleva avena</li><li><a href="#nota">Una nota aparte</a></li></ul>
              <div role="dialog">Aceptar todas</div>
            </main></body></html>
            """.trimIndent()

        val article = HtmlArticleExtractor().extract(
            page = FetchedPage("https://x.com/recetas/galletas", page)
        ) as Outcome.Success

        assertEquals(
            listOf(
                "### 1. La masa",
                filler.repeat(6).trim(),
                "### El horno",
                "Doce minutos a 180 grados.",
                "- La masa lleva avena\n- Una nota aparte"
            ),
            article.value.paragraphs
        )
    }

    // The review of the word lists: a paragraph that was only a link to a page above this one was taken for its trail.
    @Test
    fun `a link to a page above stays in the article, alone before it or among others after its first words`() {
        val page =
            """
            <html><head><title>Galletas de avena</title></head><body><main>
              <h1>Galletas de avena</h1>
              <div><a href="/">Inicio</a> › <a href="/recetas">Recetas</a></div>
              <h2>Antes</h2>
              <p><a href="/recetas">Lee antes la masa base</a></p>
              <p>${filler.repeat(6)}</p>
              <p><a href="/">Portada</a> <a href="/recetas">Más recetas</a></p>
            </main></body></html>
            """.trimIndent()

        val article = HtmlArticleExtractor().extract(
            page = FetchedPage("https://x.com/recetas/galletas", page)
        ) as Outcome.Success

        assertEquals(
            listOf(
                "### Antes",
                "[Lee antes la masa base](https://x.com/recetas)",
                filler.repeat(6).trim(),
                "[Portada](https://x.com/) [Más recetas](https://x.com/recetas)"
            ),
            article.value.paragraphs
        )
    }

    // With no class name to tell a menu by, one of long links in <main> passed for the article.
    @Test
    fun `a menu of long links is not taken for the article beside it`() {
        val menu = (1..60).joinToString("") { number ->
            "<li><a href=\"/recetas/$number\">Cómo se hacen las galletas número $number</a></li>"
        }

        val prose = (1..8).joinToString("") { "<p>${filler.repeat(6)}</p>" }

        val page = "<html><head><title>Galletas de avena</title></head><body><main><ul>$menu</ul></main>" +
            "<div><h1>Galletas de avena</h1>$prose</div></body></html>"

        val article = HtmlArticleExtractor().extract(
            page = FetchedPage("https://x.com/recetas/galletas", page)
        ) as Outcome.Success

        assertEquals(List(8) { filler.repeat(6).trim() }, article.value.paragraphs)
    }

    // Any short raised text was taken for a footnote: "10<sup>6</sup>" was clipped as "10".
    @Test
    fun `an exponent stays raised, and a footnote's number is left out`() {
        val texts = listOf(
            "10<sup>6</sup> m<sup>2</sup>, 10<sup>-3</sup>, the 4<sup>th</sup>",
            "Bees dance<sup>[12]</sup> and sleep<sup><a href='#note-3'>3</a></sup>."
        ).map { HtmlInline.of(Jsoup.parseBodyFragment(it).body()) }

        assertEquals(
            listOf("10⁶ m², 10⁻³, the 4th", "Bees dance and sleep."),
            texts
        )
    }

    // Each run of text lost the spaces at its ends, so an item's words were glued and its bold never closed.
    @Test
    fun `the words of an item's parts keep the spaces between them`() {
        val items = listOf(
            "<li><b>Name: </b>value</li>",
            "<li><span>Hello </span><span>world</span></li>",
            "<li>See<a href='https://x.com/rows'> rows </a>first</li>"
        )

        val list = Jsoup.parseBodyFragment("<ul>${items.joinToString("")}</ul>").body()

        assertEquals(
            listOf("- **Name:** value\n- Hello world\n- See [rows](https://x.com/rows) first"),
            HtmlMarkdown.blocksOf(list)
        )
    }

    // Whatever a page said twice was kept the first time only: a second method lost its "Parameters" and its code.
    @Test
    fun `a heading, a word or a code block said again is kept each time`() {
        val method = "<h3>Parameters</h3><p>None.</p><pre>run()</pre>"

        val article = HtmlArticleExtractor().extract(
            FetchedPage(
                "https://x.com/api",
                "<title>API</title><main><h1>API</h1><p>${filler.repeat(6)}</p>" +
                    "<h2>open</h2>$method<h2>close</h2>$method</main>"
            )
        ) as Outcome.Success

        val said = listOf("#### Parameters", "None.", "```\nrun()\n```")

        assertEquals(
            listOf(filler.repeat(6).trim(), "### open") + said + "### close" + said,
            article.value.paragraphs
        )
    }

    // A cell drawn over two rows was written in the first alone, and the second's moved one column to the left.
    @Test
    fun `a table's cell drawn over several rows or columns is written in each, the others under their heading`() {
        val rows = listOf(
            "<tr><th>Country</th><th>Year</th><th colspan='2'>Total</th></tr>",
            "<tr><td rowspan='2'>Spain</td><td>2020</td><td>4</td><td>5</td></tr>",
            "<tr><td>2021</td><td>6</td><td>7</td></tr>",
            "<tr><td>Peru</td><td>2020</td><td>8</td><td>9</td></tr>"
        )

        val table = Jsoup.parseBodyFragment("<table>${rows.joinToString("")}</table>").body()

        assertEquals(
            listOf(
                "| Country | Year | Total | Total |\n| --- | --- | --- | --- |\n| Spain | 2020 | 4 | 5 |\n" +
                    "| Spain | 2021 | 6 | 7 |\n| Peru | 2020 | 8 | 9 |"
            ),
            HtmlMarkdown.blocksOf(table)
        )
    }

    // "Install .NET 8" was clipped as "Install.NET 8".
    @Test
    fun `a point that starts a word keeps the space before it`() {
        val text = "Install .NET 8, then the .env file; a gap of .5 mm."
        assertEquals(text, HtmlInline.of(Jsoup.parseBodyFragment(text).body()))
    }

    @Test
    fun `a cell that reaches down keeps its column past a short row, and ends with its group`() {
        val table = Jsoup
            .parseBodyFragment(
                "<table><thead><tr><th rowspan='3'>A</th><th>B</th><th>C</th></tr></thead><tbody>" +
                    "<tr><td>a</td><td>b</td><td rowspan='2'>c</td></tr><tr><td>d</td></tr>" +
                    "<tr><td>e</td><td>f</td><td>g</td></tr><tr><td rowspan='0'>h</td><td>i</td><td>j</td></tr>" +
                    "<tr><td>k</td><td>l</td></tr></tbody></table>"
            ).body()

        assertEquals(
            listOf(
                "| A | B | C |\n| --- | --- | --- |\n| a | b | c |\n| d |  | c |\n" +
                    "| e | f | g |\n| h | i | j |\n| h | k | l |"
            ),
            HtmlMarkdown.blocksOf(table)
        )
    }
}
