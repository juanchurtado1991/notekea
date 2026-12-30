package app.notekea.feature.editor.domain.attachments

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.attachments.AttachmentFolder
import app.notekea.core.notes.domain.attachments.AttachmentKind
import app.notekea.core.notes.domain.links.LinkResolver
import app.notekea.feature.editor.domain.embeds.Embed
import app.notekea.feature.editor.domain.embeds.EmbedKind
import app.notekea.feature.editor.domain.embeds.EmbedText
import kotlin.test.Test
import kotlin.test.assertEquals

class AttachmentRulesTest {
    @Test
    fun `images are the formats Notekea can draw, videos those a player plays, everything else is a file`() {
        assertEquals(
            listOf(
                AttachmentKind.IMAGE,
                AttachmentKind.IMAGE,
                AttachmentKind.VIDEO,
                AttachmentKind.VIDEO,
                AttachmentKind.VIDEO,
                AttachmentKind.OTHER,
                AttachmentKind.OTHER
            ),
            listOf("a.PNG", "b.jpeg", "trip.mp4", "talk.MOV", "clip.webm", "c.svg", "d.pdf").map {
                AttachmentKind.of(it)
            }
        )
    }

    @Test
    fun `the attachments folder follows Obsidian's setting, attachments by default`() {
        val note = RelativePath("Recipes/Arepas.md")

        assertEquals(
            listOf("attachments", "", "Recipes", "Recipes/images", "Assets/img"),
            listOf(null, "/", "./", "./images", "Assets/img").map {
                AttachmentFolder(setting = it).folderFor(note).value
            }
        )
    }

    @Test
    fun `an embed finds its file by path or by name, nearest the note first, ignoring letter case`() {
        val files = listOf(
            "attachments/plate.png",
            "Recipes/plate.png",
            "Other/plate.png",
            "Travel/lisbon.jpg",
            "Recipes/images/dough.png"
        ).map { RelativePath(it) }

        val resolver = LinkResolver(emptyList(), files)

        val note = RelativePath("Recipes/Arepas.md")

        val embed = { target: String, kind: EmbedKind ->
            Embed(
                0..0,
                target,
                kind,
                true
            )
        }

        assertEquals(
            listOf(
                "Recipes/plate.png",
                "attachments/plate.png",
                "Travel/lisbon.jpg",
                "Recipes/images/dough.png",
                null
            ),
            listOf(
                embed("Plate.PNG", EmbedKind.WIKI).fileAmong(resolver, note),
                embed("plate.png", EmbedKind.WIKI).fileAmong(resolver, RelativePath("Journal/Day.md")),
                embed("Travel/lisbon.jpg", EmbedKind.WIKI).fileAmong(resolver, note),
                embed("images/dough.png", EmbedKind.MARKDOWN).fileAmong(resolver, note),
                embed("missing.png", EmbedKind.WIKI).fileAmong(resolver, note)
            ).map { it?.value }
        )
    }

    @Test
    fun `an embed shows the file of the attachments folder before one at the root`() {
        val files = listOf("pic.png", "attachments/pic.png", "Media/pic.png").map { RelativePath(it) }
        val note = RelativePath("Recipes/Arepas.md")

        val found = listOf(null, "Media", "/").flatMap { setting ->
            val resolver = LinkResolver(emptyList(), files, AttachmentFolder(setting))
            EmbedKind.entries.map { Embed(0..0, "pic.png", it, true).fileAmong(resolver, note)?.value }
        }

        val shown = listOf("attachments/pic.png", "Media/pic.png", "pic.png")
        assertEquals(shown.flatMap { path -> EmbedKind.entries.map { path } }, found)
    }

    @Test
    fun `a file missing from the listing is embedded by its path, which leads to it whatever the vault holds`() {
        val text = EmbedText(listOf(RelativePath("attachments/lisbon.jpg")))

        assertEquals(
            "![[attachments/plate.png]]",
            text.of(RelativePath("attachments/plate.png"), RelativePath("Home.md"))
        )
    }

    @Test
    fun `a new embed is written by name when it is unique, by path otherwise, with its width`() {
        val files = listOf(
            "attachments/plate.png",
            "Recipes/plate.png",
            "attachments/lisbon.jpg"
        ).map { RelativePath(it) }

        val text = EmbedText(files)

        assertEquals(
            listOf("![[lisbon.jpg]]", "![[attachments/plate.png|300]]"),
            listOf(
                text.of(RelativePath("attachments/lisbon.jpg"), RelativePath("Home.md")),
                text.of(RelativePath("attachments/plate.png"), RelativePath("Home.md"), 300)
            )
        )
    }

    @Test
    fun `a top-level file that shares its name is embedded so that it shows in a note of any folder`() {
        val files = listOf("plate.png", "Recipes/plate.png").map { RelativePath(it) }
        val note = RelativePath("Recipes/Soup.md")
        val embed = EmbedText(files).of(files.first(), note)

        val found = Embed(0..1, embed.removeSurrounding("![[", "]]"), EmbedKind.WIKI, true)
            .fileAmong(LinkResolver(emptyList(), files), note)

        assertEquals("![[../plate.png]]" to files.first(), embed to found)
    }

    @Test
    fun `an embed finds its file whichever way its accents are written`() {
        val file = RelativePath("Fotos/Plata\u0301.png")
        val resolver = LinkResolver(emptyList(), listOf(file))
        val note = RelativePath("Home.md")

        val found = listOf(
            Embed(0..1, "Plat\u00E1.png", EmbedKind.WIKI, true),
            Embed(0..1, "Fotos/Plat\u00E1.png", EmbedKind.MARKDOWN, true)
        ).map { it.fileAmong(resolver, note) }

        assertEquals(listOf(file, file), found)
    }
}
