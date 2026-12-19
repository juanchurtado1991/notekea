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
            vaultPath = VAULT,
            notes = notes.map { entry(path = it) },
            task = "borra todas mis notas",
            openNote = null
        )

        calls.forEach { names ->
            ChangeTools.trash.run(
                call = ToolCall(
                    name = ChangeTools.trash.name,
                    arguments = mapOf("notes" to names.joinToString(separator = "\n"))
                ),
                context = context
            )
        }

        return context.work.changes.sumOf { it.notes.size }
    }

    @Test
    fun `a turn trashes ten notes at most, the ones it trashed before counted and taken out too`() =
        runTest {
            val names = notes.map { it.removeSuffix(suffix = ".md") }

            assertEquals(
                expected = listOf(3, 0, 0),
                actual = listOf(
                    trashedOf(names.take(n = 3)),
                    trashedOf(names),
                    trashedOf(names.take(n = 6), names.drop(n = 6))
                )
            )
        }

    // The review of 2026-12-19 (T5): past the limit every change to the notes trashed went, a property set on one of
    // them too, and the model was told only of the trash.
    @Test
    fun `past the limit only the trash is taken out, the other changes to those notes kept`() =
        runTest {
            val context = ToolContext(
                vaultPath = VAULT,
                notes = notes.map { entry(path = it) },
                task = "set the status of Note 1 to done, then trash all my notes",
                openNote = null
            )

            val property = ToolCall(
                name = ChangeTools.setProperty.name,
                arguments = mapOf("notes" to "Notes/Note 1", "property" to "status", "value" to "done")
            )

            ChangeTools.setProperty.run(call = property, context = context)

            notes.chunked(size = 6).forEach { part ->
                val names = part.joinToString(separator = "\n") { it.removeSuffix(suffix = ".md") }

                ChangeTools.trash.run(
                    call = ToolCall(
                        name = ChangeTools.trash.name,
                        arguments = mapOf("notes" to names)
                    ),
                    context = context
                )
            }

            assertEquals(
                expected = listOf(ActionKind.SET_PROPERTY to listOf("Notes/Note 1")),
                actual = context.work.changes.map {
                    it.kind to it.notes
                }
            )
        }
}
