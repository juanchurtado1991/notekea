package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.links.LinkKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.core.notes.domain.links.NoteLink
import app.notekea.core.notes.domain.links.ResolvedLink
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkResolverTest {
    @Test
    fun `a new wiki link names a note by its name when unique, and by its path when another shares it`() {
        val resolver = LinkResolver(
            listOf("Recipes/Arepas.md", "Ideas/Soup.md", "Recipes/Soup.md").map {
                RelativePath(it)
            }
        )

        assertEquals(
            listOf("Arepas", "Ideas/Soup", "Recipes/Soup"),
            listOf("Recipes/Arepas.md", "Ideas/Soup.md", "Recipes/Soup.md").map {
                resolver.wikiTarget(RelativePath(it), A_NOTE)
            }
        )
    }

    // Audit: Markdown links were case-sensitive and tried only two folders, so these opened nothing and broke silently.
    @Test
    fun `a markdown link ignores letter case, then falls back on a name only one note has`() {
        val resolver = resolver("Recipes/Arepas.md", "C/Note.md", "A/b.md")

        assertEquals(
            listOf(
                ResolvedLink(
                    RelativePath("Recipes/Arepas.md"),
                    true
                ),
                ResolvedLink(
                    RelativePath("Recipes/Arepas.md"),
                    false
                ),
                ResolvedLink(RelativePath("C/Note.md"), false)
            ),
            listOf(
                resolver.resolve(
                    markdownLink("arepas.md"),
                    RelativePath("Recipes/x.md")
                ),
                resolver.resolve(
                    markdownLink("recipes/AREPAS.md"),
                    A_NOTE
                ),
                resolver.resolve(markdownLink("Note.md"), A_NOTE)
            )
        )
    }

    @Test
    fun `a markdown link prefers the path written exactly, and a name two notes share is no link`() {
        val resolver = resolver("note.md", "Note.md", "C/Soup.md", "D/Soup.md", "A/b.md")

        assertEquals(
            RelativePath("Note.md"),
            resolver
                .resolve(
                    markdownLink("Note.md"),
                    A_NOTE
                )?.target
        )

        assertEquals(
            null,
            resolver.resolve(markdownLink("Soup.md"), A_NOTE)
        )
    }

    // Bug hunt 2026-11-17 (G7): `/Note.md` opened `A/Note.md` from a note in `A`, before the vault's own `Note.md`.
    @Test
    fun `a markdown link starting with a slash is read from the vault root only`() {
        val resolver = resolver("Note.md", "A/Note.md", "A/b.md")

        assertEquals(
            ResolvedLink(
                RelativePath("Note.md"),
                false
            ),
            resolver.resolve(markdownLink("/Note.md"), A_NOTE)
        )
    }

    // Bug hunt 2026-11-17 (G5): `[text](Note)` opened a note found by its name, not the one beside it.
    @Test
    fun `a markdown link with no extension leads to the note beside the linking one`() {
        val resolver = resolver("Note.md", "A/Note.md", "A/b.md")

        assertEquals(
            ResolvedLink(
                RelativePath("A/Note.md"),
                true
            ),
            resolver.resolve(markdownLink("Note"), A_NOTE)
        )
    }

    // Any dot was read as an extension, so the note beside was missed and a rename wrote its path from the root.
    @Test
    fun `a markdown link to a name with a dot leads to the note beside the linking one`() {
        val resolver = resolver("Soup v1.2.md", "A/Soup v1.2.md", "A/b.md")

        assertEquals(
            ResolvedLink(
                RelativePath("A/Soup v1.2.md"),
                true
            ),
            resolver.resolve(markdownLink("Soup v1.2"), A_NOTE)
        )
    }

    // Bug hunt 2026-11-17 (A5): links and embeds to attachments resolved to nothing, so a rename left them broken.
    @Test
    fun `links and embeds to an attachment it knows resolve to it`() {
        val pic = RelativePath("assets/pic.png")

        val resolver = LinkResolver(listOf(A_NOTE), listOf(pic))

        val links = listOf(
            markdownLink("../assets/pic.png"),
            wikiLink("pic.png"),
            wikiLink("assets/pic.png")
        )

        assertEquals(
            listOf(pic, pic, pic),
            links.map { resolver.resolve(it, A_NOTE)?.target }
        )
    }

    // Another computer's disk may hold the accent apart from its letter, where a keyboard types the two as one.
    @Test
    fun `a link finds a note, a folder or a file whichever way their accents are written`() {
        val note = RelativePath("Menu\u0301/Cafe\u0301.md")
        val picture = RelativePath("Menu\u0301/Plata\u0301.png")
        val resolver = LinkResolver(listOf(note, A_NOTE), listOf(picture))

        assertEquals(
            listOf(note, note, note, picture, note),
            listOf(
                resolver.resolve(wikiLink("Caf\u00E9"), A_NOTE)?.target,
                resolver.resolve(wikiLink("men\u00FA/caf\u00E9"), A_NOTE)?.target,
                resolver.resolve(markdownLink("../Men\u00FA/Caf\u00E9.md"), A_NOTE)?.target,
                resolver.resolve(wikiLink("Plat\u00E1.png"), A_NOTE)?.target,
                resolver.closestWiki("Caf\u00E9", A_NOTE)
            )
        )
    }

    private fun wikiLink(target: String) = NoteLink(
        0,
        target.length,
        target,
        LinkKind.WIKI
    )

    private fun resolver(vararg paths: String) = LinkResolver(
        paths.map { RelativePath(it) }
    )

    private fun markdownLink(target: String) = NoteLink(
        0,
        target.length,
        target,
        LinkKind.MARKDOWN_ANGLE
    )

    @Test
    fun `a top-level note that shares its name is linked so that it opens from any folder`() {
        val index = RelativePath("Index.md")
        val picture = RelativePath("Index.png")

        val resolver = LinkResolver(
            listOf(index, RelativePath("A/Index.md"), A_NOTE),
            listOf(picture, RelativePath("A/Index.png"))
        )

        val sources = listOf(A_NOTE, RelativePath("B/c.md"), RelativePath("d.md"))
        val written = sources.map { resolver.wikiTarget(index, it) }

        assertEquals(
            listOf("../Index", "../Index", "Index") to List(3) { index },
            written to written.zip(sources) { target, source -> resolver.resolve(wikiLink(target), source)?.target }
        )

        assertEquals(
            listOf(index, picture),
            listOf(
                resolver.closestWiki("../Index", A_NOTE),
                resolver.resolve(wikiLink(resolver.wikiTarget(picture, A_NOTE)), A_NOTE)?.target
            )
        )
    }

    @Test
    fun `a note not in the vault yet is named by its path when another has its name`() {
        val resolver = LinkResolver(listOf(RelativePath("A/Plan.md")))

        assertEquals(
            listOf("B/Plan", "Plan"),
            listOf("B/Plan.md", "A/Plan.md").map {
                resolver.wikiTarget(RelativePath(it), A_NOTE)
            }
        )
    }

    private companion object {
        val A_NOTE = RelativePath("A/b.md")
    }
}
