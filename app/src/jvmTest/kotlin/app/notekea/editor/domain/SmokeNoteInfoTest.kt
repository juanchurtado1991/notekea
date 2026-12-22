package app.notekea.editor.domain

import app.notekea.core.notes.data.JetBrainsMarkdownLinkFinder
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyKeys
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The Note info case of `MVP_SMOKE_TEST.md` (1.14) on the smoke data itself: what `Tasks and callouts` holds. */
class SmokeNoteInfoTest {
    @Test
    fun `1_14-08 Note info counts the words, links, tags and tasks of Tasks and callouts`() {
        val document = NoteDocument.fromText(File(NOTE).readText())

        val properties = FrontmatterReader().read(
            header = document.header
        ) as FrontmatterContent.Properties

        val tags = properties
            .properties
            .filter { PropertyKeys.isTags(it.key) }
            .flatMap { (it.value as PropertyValue.Items).items }

        assertEquals(
            NoteStats(236, 0, 2, 9, 4),
            GetNoteStatsUseCase(linkFinder = JetBrainsMarkdownLinkFinder())(
                document.body,
                tags
            )
        )
    }

    companion object {
        private const val NOTE = "../smoke-data/notes/Tasks and callouts.md"
    }
}
