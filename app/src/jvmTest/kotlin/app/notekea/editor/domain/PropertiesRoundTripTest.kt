package app.notekea.editor.domain

import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.frontmatter.FrontmatterBlocks
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.smokeNotes
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Properties on every note of `smoke-data`: its frontmatter reads as properties (but the one
 * broken on purpose), and writing each property back with the value read changes not a byte.
 */
class PropertiesRoundTripTest {
    private val reader = FrontmatterReader()
    private val patch = FrontmatterPatch()

    @Test
    fun `every smoke-data note keeps its frontmatter byte for byte when its properties are written back unchanged`() {
        val changed = smokeNotes().flatMap { file ->
            val header = NoteDocument.fromText(file.readText()).header
            val content = reader.read(header)
            val properties = (content as? FrontmatterContent.Properties)?.properties.orEmpty()

            val unchanged = listOf(FrontmatterBlocks.of(header)?.toHeader() ?: header) +
                properties.map { patch.set(header, it.key, it.value) }

            val isBrokenOnPurpose = file.name == BROKEN_ON_PURPOSE

            val invalid = listOfNotNull(
                file.path.takeIf {
                    content is FrontmatterContent.Invalid && !isBrokenOnPurpose
                }
            )

            invalid + unchanged.filter { it != header }.map {
                file.path + ": " + it
            }
        }

        assertEquals(emptyList(), changed)
    }

    companion object {
        private const val BROKEN_ON_PURPOSE = "Broken properties.md"
    }
}
