package app.notekea.feature.chat.domain.tools.change

import app.notekea.core.notes.domain.files.NoteFixtures.VAULT
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.tools.ToolCall
import app.notekea.feature.chat.domain.tools.ToolContext
import app.notekea.feature.chat.domain.turn.TurnTask
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class TrashLimitTest {
    private val notes = (1..12).map { "Notes/Note $it.md" }

    private suspend fun trashedOf(vararg calls: List<String>): Int {
        val context = ToolContext(
            VAULT,
            notes.map { entry(it) },
            TurnTask("borra todas mis notas"),
            null
        )

        calls.forEach { names ->
            ChangeTools.trash.run(ToolCall(ChangeTools.trash.name, mapOf("notes" to names.joinToString("\n"))), context)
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

    @Test
    fun `past the limit only the trash is taken out, the other changes to those notes kept`() = runTest {
        val context = ToolContext(
            VAULT,
            notes.map { entry(it) },
            TurnTask("set the status of Note 1 to done, then trash all my notes"),
            null
        )

        val property = ToolCall(
            ChangeTools.setProperty.name,
            mapOf("notes" to "Notes/Note 1", "property" to "status", "value" to "done")
        )

        ChangeTools.setProperty.run(property, context)

        notes.chunked(size = 6).forEach { part ->
            val names = part.joinToString("\n") { it.removeSuffix(".md") }

            ChangeTools.trash.run(ToolCall(ChangeTools.trash.name, mapOf("notes" to names)), context)
        }

        assertEquals(
            listOf(ActionKind.SET_PROPERTY to listOf("Notes/Note 1")),
            context.work.changes.map {
                it.kind to it.notes
            }
        )
    }
}
