package app.notekea.editor.domain

import app.notekea.core.domain.time.CalendarDate
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.frontmatter.FrontmatterContent
import app.notekea.core.notes.domain.frontmatter.FrontmatterPatch
import app.notekea.core.notes.domain.frontmatter.FrontmatterReader
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The properties cases of `MVP_SMOKE_TEST.md` (1.14) on the smoke data itself: `Properties practice` reads one property
 * of each type, the edits of the cases change only their own lines, and `Broken properties` is not valid YAML.
 */
class SmokePropertiesTest {
    private val reader = FrontmatterReader()
    private val patch = FrontmatterPatch()
    private val header = NoteDocument.fromText(File(PRACTICE).readText()).header

    @Test
    fun `1_14-01 Properties practice reads one property of each type, and Broken properties is invalid`() {
        val broken = NoteDocument.fromText(File(BROKEN).readText()).header

        assertEquals(
            listOf(
                "status" to PropertyValue.Text("draft"),
                "rating" to PropertyValue.Number("4"),
                "done" to PropertyValue.Checkbox(false),
                "due" to PropertyValue.Date(
                    CalendarDate(2026, 11, 2)
                ),
                "tags" to PropertyValue.Items(listOf("recipe", "weekend")),
                "aliases" to PropertyValue.Items(listOf("Practice", "Form test")),
                "source" to
                    PropertyValue.Other("source:\n  book: Abuela's notebook\n  page: 12")
            ) to FrontmatterContent.Invalid(2),
            (reader.read(header = header) as FrontmatterContent.Properties)
                .properties
                .map {
                    it.key to it.value
                } to reader.read(broken)
        )
    }

    @Test
    fun `1_14-02 each edit of the case changes only its own line`() {
        val edits = listOf(
            "status" to PropertyValue.Text("ready"),
            "rating" to PropertyValue.Number("5"),
            "done" to PropertyValue.Checkbox(true),
            "due" to PropertyValue.Date(
                CalendarDate(2026, 11, 9)
            ),
            "tags" to PropertyValue.Items(listOf("recipe", "weekend", "brunch")),
            "aliases" to PropertyValue.Items(listOf("Form test", "Notekea"))
        )

        val edited = edits.fold(header) { text, (key, value) ->
            patch.set(text, key, value)
        }

        assertEquals(
            header
                .replace("status: draft", "status: ready")
                .replace("rating: 4", "rating: 5")
                .replace("done: false", "done: true")
                .replace("due: 2026-11-02", "due: 2026-11-09")
                .replace("  - weekend\n", "  - weekend\n  - brunch\n")
                .replace("aliases: [Practice, 'Form test']", "aliases: ['Form test', Notekea]"),
            edited
        )
    }

    companion object {
        private const val BROKEN = "../smoke-data/notes/Broken properties.md"
        private const val PRACTICE = "../smoke-data/notes/Properties practice.md"
    }
}
