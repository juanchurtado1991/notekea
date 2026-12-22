package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.turn.TurnTask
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

/** A ticked box and the property of the note it names are told apart when they differ. */
class TicksApartTest {
    private val list = listOf("Dune" to false, "Sapiens" to false, "Call the library" to true).let { lines ->
        entry(
            "Books/Reading list.md",
            metadata = NoteMetadata.NONE.copy(
                tasks = lines.map { (text, isDone) ->
                    NoteTask(0, 0, text, isDone)
                }
            )
        )
    }

    private val dune = book(name = "Dune", "finished" to true)
    private val sapiens = book(name = "Sapiens", "finished" to false)

    private fun book(name: String, vararg checked: Pair<String, Boolean>): NoteEntry = entry(
        "Books/$name.md",
        metadata = NoteMetadata.NONE.copy(
            properties = checked.map { (key, isChecked) ->
                NoteProperty(
                    key,
                    PropertyValue.Checkbox(isChecked)
                )
            }
        )
    )

    private fun saidOf(
        note: NoteEntry,
        notes: List<NoteEntry> = listOf(list, dune, sapiens),
        routed: WorkKind = WorkKind.ASK
    ): String = TicksApart.of(
        note,
        ToolContext(
            VAULT,
            notes,
            TurnTask("what's left on my reading list?"),
            null,
            routed = routed
        )
    )

    @Test
    fun `a box and the property of the note it names are told when they differ, from either of the two`() {
        val told = "Dune is not ticked in Books/Reading list, its own note says finished: true"

        assertEquals(
            listOf(true, true, false),
            listOf(list, dune, sapiens).map {
                told in saidOf(it)
            }
        )

        assertEquals(
            false,
            "Sapiens" in saidOf(list)
        )
    }

    @Test
    fun `nothing is told to a change, of a note with two such properties, or of a name two notes share`() {
        val twice = book(name = "Dune", "finished" to true, "owned" to true)
        val other = entry("Films/Dune.md", metadata = dune.metadata)

        assertEquals(
            listOf("", "", ""),
            listOf(
                saidOf(list, routed = WorkKind.ORGANIZE),
                saidOf(
                    list,
                    listOf(list, twice)
                ),
                saidOf(
                    list,
                    listOf(list, dune, other)
                )
            )
        )
    }
}
