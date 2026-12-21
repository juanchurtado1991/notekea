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
        noteContentStore = store,
        applyLinkUpdates = ApplyLinkUpdatesUseCase(noteContentStore = store)
    )

    @Test
    fun `a property changes in place and the rest of the note stays`() = runTest {
        store.texts[NOTE] = "---\n# mine\nrating: 3\nauthor: 'Ana'\n---\nDune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                key = "rating",
                value = PropertyValue.Number(text = "5")
            )
        )

        assertEquals(
            expected = "---\n# mine\nrating: 5\nauthor: 'Ana'\n---\nDune\n",
            actual = store.texts[NOTE]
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
                key = "status",
                value = PropertyValue.Text(text = "DONE")
            )
        )

        assertEquals(
            expected = "---\nStatus: DONE\n---\nDune\n",
            actual = store.texts[NOTE]
        )
    }

    @Test
    fun `a property the note lacks is added, with a frontmatter if it had none`() = runTest {
        store.texts[NOTE] = "Dune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                key = "rating",
                value = PropertyValue.Number(text = "5")
            )
        )

        assertEquals(
            expected = "---\nrating: 5\n---\nDune\n",
            actual = store.texts[NOTE]
        )
    }

    @Test
    fun `a value the note already holds is no second key`() = runTest {
        store.texts[NOTE] = "---\nfinished: true\n---\nDune\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                key = "finished",
                value = PropertyValue.Checkbox(isChecked = true)
            )
        )

        assertEquals(
            expected = "---\nfinished: true\n---\nDune\n",
            actual = store.texts[NOTE]
        )
    }

    @Test
    fun `a frontmatter added to a note with Windows line breaks uses them`() = runTest {
        store.texts[NOTE] = "Dune\r\nHerbert\r\n"

        setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                key = "rating",
                value = PropertyValue.Number(text = "5")
            )
        )

        assertEquals(
            expected = "---\r\nrating: 5\r\n---\r\nDune\r\nHerbert\r\n",
            actual = store.texts[NOTE]
        )
    }

    @Test
    fun `a note that cannot be read is left alone`() = runTest {
        val rewrite = setProperty(
            VAULT,
            NOTE,
            NoteProperty(
                key = "rating",
                value = PropertyValue.Number(text = "5")
            )
        )

        assertNull(actual = rewrite)
    }

    private companion object {
        const val VAULT = "/vault"
        val NOTE = RelativePath(value = "Books/Dune.md")
    }
}
