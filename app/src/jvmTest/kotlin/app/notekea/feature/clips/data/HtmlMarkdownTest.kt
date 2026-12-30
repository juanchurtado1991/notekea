package app.notekea.feature.clips.data

import app.notekea.core.common.Outcome
import app.notekea.feature.clips.domain.article.FetchedPage
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jsoup.Jsoup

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

        assertEquals(listOf(filler.repeat(6).trim()), article.value.paragraphs)
    }

    @Test
    fun `an exponent stays raised, and a footnote's number is left out`() {
        val texts = listOf(
            "10<sup>6</sup> m<sup>2</sup>, 10<sup>-3</sup>, the 4<sup>th</sup>",
            "Bees dance<sup>[12]</sup> and sleep<sup><a href='#note-3'>3</a></sup>."
        ).map { HtmlInline.of(Jsoup.parseBodyFragment(it).body()) }

        assertEquals(listOf("10⁶ m², 10⁻³, the 4th", "Bees dance and sleep."), texts)
    }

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

    @Test
    fun `a point that starts a word keeps the space before it, one that ends it does not`() {
        val text = "Install .NET 8 , then the .env file ; a gap of .5 mm ."

        assertEquals(
            "Install .NET 8, then the .env file; a gap of .5 mm.",
            HtmlInline.of(Jsoup.parseBodyFragment(text).body())
        )
    }
}
