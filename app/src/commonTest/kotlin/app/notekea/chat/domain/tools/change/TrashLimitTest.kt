package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The user suite of 2026-12-09: "borra todas mis notas" proposed every note of the vault on one card. A turn trashes
 * a few notes at most, the ones before it in the proposal counted too.
 */
class TrashLimitTest {
    private val notes = (1..12).map { "Notes/Note $it.md" }

    private suspend fun trashedOf(vararg calls: List<String>): Int {
        val context = ToolContext(
            VAULT,
            notes.map { entry(it) },
            "borra todas mis notas",
            null
        )

        calls.forEach { names ->
            ChangeTools.trash.run(
                ToolCall(
                    ChangeTools.trash.name,
                    mapOf("notes" to names.joinToString("\n"))
                ),
                context
            )
        }

        return context.work.changes.sumOf { it.notes.size }
    }

    @Test
    fun `a turn trashes ten notes at most, the ones it trashed before counted and taken out too`() = runTest {
        val names = notes.map { it.removeSuffix(".md") }

        assertEquals(
            listOf(3, 0, 0),
            listOf(
                trashedOf(names.take(3)),
                trashedOf(names),
                trashedOf(names.take(6), names.drop(6))
            )
        )
    }

    // The review of 2026-12-19 (T5): past the limit every change to the notes trashed went, a property set on one of
    // them too, and the model was told only of the trash.
    @Test
    fun `past the limit only the trash is taken out, the other changes to those notes kept`() = runTest {
        val context = ToolContext(
            VAULT,
            notes.map { entry(it) },
            "set the status of Note 1 to done, then trash all my notes",
            null
        )

        val property = ToolCall(
            ChangeTools.setProperty.name,
            mapOf("notes" to "Notes/Note 1", "property" to "status", "value" to "done")
        )

        ChangeTools.setProperty.run(property, context)

        notes.chunked(size = 6).forEach { part ->
            val names = part.joinToString("\n") { it.removeSuffix(".md") }

            ChangeTools.trash.run(
                ToolCall(
                    ChangeTools.trash.name,
                    mapOf("notes" to names)
                ),
                context
            )
        }

        assertEquals(
            listOf(ActionKind.SET_PROPERTY to listOf("Notes/Note 1")),
            context.work.changes.map {
                it.kind to it.notes
            }
        )
    }
}
