package app.notekea.editor.presentation.reading

import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.editor.presentation.model.EditorIntent
import kotlin.test.Test
import kotlin.test.assertEquals

class ReadModeLinksTest {
    private val links = ReadModeLinks()

    @Test
    fun `wiki links become links to their note, shown with their alias or as written`() {
        assertEquals(
            "Cook [Arepas](notekea:Arepas), [the arepas](notekea:Recipes/Arepas) and " +
                "[Arepas#Dough](notekea:Arepas), see [Café con leche](notekea:Caf%C3%A9%20con%20leche).",
            links.prepare(
                "Cook [[Arepas]], [[Recipes/Arepas|the arepas]] and [[Arepas#Dough]], see ![[Café con leche]]."
            )
        )
    }

    @Test
    fun `code and links to a heading of the same note are left as they are`() {
        val body = "Inline `[[not a link]]` and [[#Dough]]\n```\n[[Arepas]]\n```\n[[Arepas]]"

        assertEquals(
            "Inline `[[not a link]]` and [[#Dough]]\n```\n[[Arepas]]\n```\n[Arepas](notekea:Arepas)",
            links.prepare(body)
        )
    }

    @Test
    fun `a wiki link with its pipe escaped in a table leads to its note, shown with its alias`() {
        assertEquals(
            "| [the arepas](notekea:Arepas) | 2 |",
            links.prepare("| [[Arepas\\|the arepas]] | 2 |")
        )
    }

    @Test
    fun `tags become links that search them, nested and accented tags too`() {
        assertEquals(
            "Dinner [#recipe](notekea-tag:recipe) and [#café/morning](notekea-tag:caf%C3%A9/morning).",
            links.prepare("Dinner #recipe and #café/morning.")
        )
    }

    @Test
    fun `the tag that makes a note a deck is not shown, the others are`() {
        assertEquals(
            "\nUse [#recipe](notekea-tag:recipe) and [#flashcards/corn](notekea-tag:flashcards/corn)",
            links.prepare("#flashcards\nUse #recipe and #flashcards/corn")
        )
    }

    @Test
    fun `tags inside code, links and web addresses, headings and numbers stay as they are`() {
        val body = "`#code` [#label](https://a.com) [[Note#Part]] <https://a.com/#x> https://a.com/#y\n" +
            "# Heading\n#2026 and issue#5\n```\n#fenced\n```"

        assertEquals(
            "`#code` [#label](https://a.com) [Note#Part](notekea:Note) <https://a.com/#x> " +
                "https://a.com/#y\n# Heading\n#2026 and issue#5\n```\n#fenced\n```",
            links.prepare(body)
        )
    }

    @Test
    fun `a clicked link is a note, a note path or an external address`() {
        assertEquals(
            listOf(
                ReadLink.Tag("café/morning"),
                ReadLink.Note("Café con leche", LinkKind.WIKI),
                ReadLink.Note(
                    "Recipes/Arepas%20reina.md",
                    LinkKind.MARKDOWN_ENCODED
                ),
                ReadLink.External("https://example.com/a#b"),
                ReadLink.External("mailto:ana@example.com"),
                null
            ),
            listOf(
                "notekea-tag:caf%C3%A9/morning",
                "notekea:Caf%C3%A9%20con%20leche",
                "Recipes/Arepas%20reina.md#Dough",
                "https://example.com/a#b",
                "mailto:ana@example.com",
                "#Dough"
            ).map { links.classify(it) }
        )
    }

    @Test
    fun `files embedded in a paragraph or a table cell become images with their width, or links that open them`() {
        assertEquals(
            "| Arepas | ![Arepas plate.png](notekea-file:Arepas%20plate.png?width=80) |\n" +
                "See ![img/a.png](notekea-file:img/a.png) and [the menu](notekea-file:Weekly%20menu.pdf).",
            links.prepare(
                "| Arepas | ![[Arepas plate.png\\|80]] |\nSee ![[img/a.png]] and ![[Weekly menu.pdf|the menu]]."
            )
        )

        assertEquals(
            listOf("Arepas plate.png" to 80, "Weekly menu.pdf" to null),
            listOf(
                "notekea-file:Arepas%20plate.png?width=80",
                "notekea-file:Weekly%20menu.pdf"
            ).map { links.fileOf(it) }
        )

        assertEquals(
            ReadLink.File("Arepas plate.png"),
            links.classify("notekea-file:Arepas%20plate.png?width=80")
        )
    }

    @Test
    fun `an embedded picture with a caption and a width is drawn at it, its caption without it`() {
        assertEquals(
            "| ![The dough](notekea-file:a.png?width=80) | ![The dough](notekea-file:a.png?width=80) |",
            links.prepare("| ![[a.png\\|The dough\\|80]] | ![[a.png|The dough|80x60]] |")
        )
    }

    @Test
    fun `a shorter fence inside a longer one does not end the code`() {
        val body = "````\n```\n[[Inside]]\n````"

        assertEquals(
            body,
            ReadModeLinks().prepare(body)
        )
    }

    @Test
    fun `an embed named as a file that the note did not find as one opens as the link to its note`() {
        val sent = mutableListOf<EditorIntent>()

        openLink(ReadLink.File("Node.js#Usage"), emptyList()) { sent += it }

        assertEquals(
            listOf<EditorIntent>(
                EditorIntent.OnLinkClick(
                    ReadLink.Note("Node.js", LinkKind.WIKI)
                )
            ),
            sent
        )
    }

    @Test
    fun `a file embedded with spaces around its name is drawn as the file`() {
        assertEquals(
            "See ![photo.png](notekea-file:photo.png).",
            links.prepare("See ![[ photo.png ]].")
        )
    }
}
