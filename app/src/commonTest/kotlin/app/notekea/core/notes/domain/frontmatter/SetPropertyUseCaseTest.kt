package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.links.ApplyLinkUpdatesUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** A property written to a note: changed in place, or added, the rest of the note kept. */
class SetPropertyUseCaseTest {
    private val store = FakeNoteContentStore()
    private val setProperty = SetPropertyUseCase(
        store,
        ApplyLinkUpdatesUseCase(store)
    )

    @Test
    fun `a property changes in place and the rest of the note stays`() = runTest {
        store.texts[NOTE] = "---\n# mine\nrating: 3\nauthor: 'Ana'\n---\nDune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                "rating",
                PropertyValue.Number("5")
            )
        )

        assertEquals(
            "---\n# mine\nrating: 5\nauthor: 'Ana'\n---\nDune\n",
            store.texts[NOTE]
        )
    }

    // Code review of 2026-12-14: a card moved on the board wrote `status` beside an Obsidian note's `Status`.
    @Test
    fun `a property is changed under the key as the note writes it, in any case`() = runTest {
        store.texts[NOTE] = "---\nStatus: TODO\n---\nDune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                "status",
                PropertyValue.Text("DONE")
            )
        )

        assertEquals(
            "---\nStatus: DONE\n---\nDune\n",
            store.texts[NOTE]
        )
    }

    @Test
    fun `a property the note lacks is added, with a frontmatter if it had none`() = runTest {
        store.texts[NOTE] = "Dune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                "rating",
                PropertyValue.Number("5")
            )
        )

        assertEquals(
            "---\nrating: 5\n---\nDune\n",
            store.texts[NOTE]
        )
    }

    @Test
    fun `a value the note already holds is no second key`() = runTest {
        store.texts[NOTE] = "---\nfinished: true\n---\nDune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                "finished",
                PropertyValue.Checkbox(true)
            )
        )

        assertEquals(
            "---\nfinished: true\n---\nDune\n",
            store.texts[NOTE]
        )
    }

    @Test
    fun `a frontmatter added to a note with Windows line breaks uses them`() = runTest {
        store.texts[NOTE] = "Dune\r\nHerbert\r\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                "rating",
                PropertyValue.Number("5")
            )
        )

        assertEquals(
            "---\r\nrating: 5\r\n---\r\nDune\r\nHerbert\r\n",
            store.texts[NOTE]
        )
    }

    // A line that is no YAML was taken for part of the property above, and went with its old value.
    @Test
    fun `a line that cannot be read under a property stays when the property changes`() = runTest {
        listOf("created:2026-01-05", "dc:title: Dune").forEach { line ->
            store.texts[NOTE] = "---\nstatus: draft\n$line\n  under it\n---\nDune\n"

            setProperty(VAULT, NOTE, NoteProperty("status", PropertyValue.Text("done")))

            assertEquals("---\nstatus: done\n$line\n  under it\n---\nDune\n", store.texts[NOTE])
        }
    }

    @Test
    fun `a list never closed does not take the line under it`() = runTest {
        store.texts[NOTE] = "---\ntags: [a, b\ncreated:2026-01-05\n---\nDune\n"

        setProperty(VAULT, NOTE, NoteProperty("tags", PropertyValue.Text("x")))

        assertEquals("---\ntags: x\ncreated:2026-01-05\n---\nDune\n", store.texts[NOTE])
    }

    @Test
    fun `a note that cannot be read is left alone`() = runTest {
        val rewrite = setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                "rating",
                PropertyValue.Number("5")
            )
        )

        assertNull(rewrite)
    }

    private companion object {
        const val VAULT = "/vault"
        val NOTE = RelativePath("Books/Dune.md")
    }
}
