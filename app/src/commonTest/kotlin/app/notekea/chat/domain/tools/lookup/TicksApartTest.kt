package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.understand.WorkKind
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteMetadata
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.core.notes.domain.frontmatter.PropertyValue
import app.notekea.core.notes.domain.tasks.NoteTask
import kotlin.test.Test
import kotlin.test.assertEquals

/** The practice of 2026-12-19: "what's left on my reading list?" was answered from the books' property alone. */
class TicksApartTest {
    private val list =
        listOf("Dune" to false, "Sapiens" to false, "Call the library" to true).let { lines ->
            entry(
                path = "Books/Reading list.md",
                metadata = NoteMetadata.NONE.copy(
                    tasks = lines.map { (text, isDone) ->
                        NoteTask(stateIndex = 0, endIndex = 0, text = text, isDone = isDone)
                    }
                )
            )
        }

    private val dune = book(name = "Dune", "finished" to true)
    private val sapiens = book(name = "Sapiens", "finished" to false)

    private fun book(name: String, vararg checked: Pair<String, Boolean>): NoteEntry = entry(
        path = "Books/$name.md",
        metadata = NoteMetadata.NONE.copy(
            properties = checked.map { (key, isChecked) ->
                NoteProperty(
                    key = key,
                    value = PropertyValue.Checkbox(isChecked = isChecked)
                )
            }
        )
    )

    private fun saidOf(
        note: NoteEntry,
        notes: List<NoteEntry> = listOf(list, dune, sapiens),
        routed: WorkKind = WorkKind.ASK
    ): String = TicksApart.of(
        note = note,
        context = ToolContext(
            vaultPath = VAULT,
            notes = notes,
            task = "what's left on my reading list?",
            openNote = null,
            routed = routed
        )
    )

    @Test
    fun `a box and the property of the note it names are told when they differ, from either of the two`() {
        val told = "Dune is not ticked in Books/Reading list, its own note says finished: true"

        assertEquals(
            expected = listOf(true, true, false),
            actual = listOf(list, dune, sapiens).map {
                told in saidOf(note = it)
            }
        )

        assertEquals(
            expected = false,
            actual = "Sapiens" in saidOf(note = list)
        )
    }

    @Test
    fun `nothing is told to a change, of a note with two such properties, or of a name two notes share`() {
        val twice = book(name = "Dune", "finished" to true, "owned" to true)
        val other = entry(path = "Films/Dune.md", metadata = dune.metadata)

        assertEquals(
            expected = listOf("", "", ""),
            actual = listOf(
                saidOf(note = list, routed = WorkKind.ORGANIZE),
                saidOf(
                    note = list,
                    notes = listOf(list, twice)
                ),
                saidOf(
                    note = list,
                    notes = listOf(list, dune, other)
                )
            )
        )
    }
}
