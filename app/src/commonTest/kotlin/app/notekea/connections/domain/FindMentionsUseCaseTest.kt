package app.notekea.connections.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.data.JetBrainsMarkdownMentionFinder
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.NoteText
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.mentions.NoteMention
import kotlin.test.Test
import kotlin.test.assertEquals

class FindMentionsUseCaseTest {
    private val findMentions = FindMentionsUseCase(
        JetBrainsMarkdownLinkFinder(),
        JetBrainsMarkdownMentionFinder()
    )

    @Test
    fun `wiki links, embeds and Markdown links to the note are linked mentions, by name, the link highlighted`() {
        val mentions = find(
            "Welcome.md" to "Weekly cooking lives in [[Arepas]] and [[Pasta]].",
            "Journal/Day.md" to
                "Breakfast: [the corn cakes](../Recipes/Arepas.md). Then ![[Arepas#Steps]] twice: [[Arepas]].",
            "Recipes/Arepas.md" to "I link to myself: [[Arepas]].",
            "Ideas.md" to "Nothing about it."
        )

        assertEquals(
            listOf(
                mention(
                    "Journal/Day.md",
                    3,
                    "Breakfast: the corn cakes. Then Arepas#Steps twice: Arepas.",
                    "the corn cakes"
                ),
                mention(
                    "Welcome.md",
                    1,
                    "Weekly cooking lives in Arepas and Pasta.",
                    "Arepas"
                )
            ),
            mentions.linked.map { it.copy(range = IntRange.EMPTY) }
        )
    }

    @Test
    fun `the name or an alias in plain words is an unlinked mention, never in code, links, addresses or tags`() {
        val mentions = find(
            "Lisbon.md" to "We found arepas by the river.",
            "Corn.md" to "Corn cakes, again.",
            "Code.md" to
                "`Arepas` and https://example.com/Arepas and #arepas and [Arepas](https://example.com).",
            "Linked.md" to "Arepas, see [[Arepas]].",
            "Prefix.md" to "Arepasx and xArepas are other words."
        )

        assertEquals(
            Triple(
                listOf("Linked.md"),
                listOf(
                    mention(
                        "Corn.md",
                        1,
                        "Corn cakes, again.",
                        "Corn cakes"
                    ),
                    mention(
                        "Lisbon.md",
                        1,
                        "We found arepas by the river.",
                        "arepas"
                    )
                ),
                listOf(9..14, 0..9)
            ),
            Triple(
                mentions.linked.map { it.source.value },
                mentions.unlinked.map { it.copy(range = IntRange.EMPTY) },
                mentions.unlinked.map { it.range }.reversed()
            )
        )
    }

    @Test
    fun `a long line is shortened around the mention`() {
        val before = "word ".repeat(60)
        val mentions = find("Long.md" to before + "Arepas at last " + "tail ".repeat(60))

        val shown = mentions.unlinked.single()

        assertEquals(
            listOf(true, true, "Arepas"),
            listOf(
                shown.passage.startsWith("…") && shown.passage.endsWith("…"),
                shown.passage.length <= MAX_SHOWN,
                shown.passage.substring(shown.highlight)
            )
        )
    }

    // Audit: a click opened the closest of two notes, yet its Linked tab left the link out, as resolving found no
    // single one.
    @Test
    fun `a link to a name two notes share is linked to the note a click opens, and only to that one`() {
        val shared = "Recipes/Arepas.md"
        val root = "Arepas.md"
        val source = RelativePath("Travel/Lisbon.md")

        val texts = mapOf(
            source to NoteText("Try [[Arepas]].", "try [[arepas]].")
        )

        val notes = texts.keys + RelativePath(root) + RelativePath(shared)

        val linked = listOf(root, shared).map { path ->
            findMentions(entry(path), notes, texts).linked.size
        }

        assertEquals(
            listOf(1, 0),
            linked
        )
    }

    @Test
    fun `a Markdown link never closed is not a link, and finding mentions goes on`() {
        val mentions = find("Travel/Lisbon.md" to "See [x](<Arepas.md>")
        assertEquals(0, mentions.linked.size)
    }

    @Test
    fun `a Markdown link holding the name percent-encoded beyond spaces is a backlink`() {
        val cafe = RelativePath("Recipes/Café (draft).md")
        val source = RelativePath("Welcome.md")
        val body = "Coffee: [the café](Recipes/Caf%C3%A9%20%28draft%29.md)."

        val mentions = findMentions(
            entry(cafe.value),
            listOf(cafe, source),
            mapOf(
                source to NoteText(
                    body,
                    body.lowercase()
                )
            )
        )

        assertEquals(
            listOf(source),
            mentions.linked.map { it.source }
        )
    }

    @Test
    fun `a note named with its accents apart is linked and mentioned by those who write them joined`() {
        val path = "Recipes/Cafe\u0301.md"
        val texts = mapOf("Links.md" to "See [[Caf\u00E9]].", "Words.md" to "A caf\u00E9, please.")
            .map { (source, body) -> RelativePath(source) to NoteText(body, body) }
            .toMap()

        val mentions = findMentions(entry(path), texts.keys + RelativePath(path), texts)

        assertEquals(
            listOf("Links.md") to listOf("Words.md"),
            mentions.linked.map { it.source.value } to mentions.unlinked.map { it.source.value }
        )
    }

    private fun find(vararg notes: Pair<String, String>): NoteMentions {
        val texts = notes.associate { (path, body) ->
            RelativePath(value = path) to
                NoteText(
                    body,
                    body.lowercase()
                )
        }

        return findMentions(
            entry(
                AREPAS,
                metadata = NoteMetadata.NONE.copy(aliases = listOf("Corn cakes"))
            ),
            texts.keys + RelativePath(AREPAS),
            texts
        )
    }

    private fun mention(source: String, count: Int, passage: String, lit: String): NoteMention {
        val start = passage.indexOf(lit)

        return NoteMention(
            RelativePath(source),
            IntRange.EMPTY,
            count,
            passage,
            start until start + lit.length
        )
    }

    private companion object {
        const val AREPAS = "Recipes/Arepas.md"
        const val MAX_SHOWN = 184
    }
}
