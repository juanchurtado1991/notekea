package app.notekea.core.notes.domain

import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.templates.TemplateListing
import app.notekea.core.notes.domain.templates.TemplateSettings
import app.notekea.core.notes.domain.templates.Templates
import kotlin.test.Test
import kotlin.test.assertEquals

class TemplatesTest {
    private val templates = Templates()
    private val tree = listOf(
        "templates/Meeting notes.md",
        "templates/Work/Weekly review.md",
        "templates/Day 10.md",
        "templates/Day 9.md",
        "Ideas.md"
    ).fold(VaultTree.EMPTY) { tree, path -> tree.withNote(entry(path)) }

    @Test
    fun `the notes of the templates folder and its subfolders are the templates, in natural order`() {
        val listing = templates.listing(
            tree = tree,
            settings = TemplateSettings.DEFAULT
        ) as TemplateListing.Found

        assertEquals(
            listOf("Day 9", "Day 10", "Meeting notes", "Work/Weekly review"),
            listing.templates.map {
                templates.nameOf(it, TemplateSettings.DEFAULT)
            }
        )
    }

    // Found in any case, the folder stayed in the names when the vault wrote it otherwise.
    @Test
    fun `a template is named without its folder in whatever case the vault writes it`() {
        assertEquals(
            listOf("Work/Weekly", "Templates/Work/Weekly"),
            listOf(TemplateSettings.DEFAULT, TemplateSettings.DEFAULT.copy("")).map {
                templates.nameOf(RelativePath("Templates/Work/Weekly.MD"), it)
            }
        )
    }

    @Test
    fun `a missing folder, an empty one and the vault root as the folder are told apart`() {
        val elsewhere = TemplateSettings.DEFAULT.copy("Snippets")
        val root = TemplateSettings.DEFAULT.copy("")

        assertEquals(
            listOf(
                TemplateListing.NoFolder,
                TemplateListing.Found(emptyList()),
                5
            ),
            listOf(
                templates.listing(tree, elsewhere),
                templates.listing(
                    tree.withFolder(RelativePath("Snippets")),
                    elsewhere
                ),
                (
                    templates.listing(tree = tree, settings = root) as TemplateListing.Found
                ).templates.size
            )
        )
    }

    @Test
    fun `a template's name is whole in a folder that writes its accents apart`() {
        assertEquals(
            "Work/Weekly",
            templates.nameOf(
                RelativePath("Diseños/Work/Weekly.md".replace("\u00F1", "n\u0303")),
                TemplateSettings.DEFAULT.copy("dise\u00F1os")
            )
        )
    }
}
