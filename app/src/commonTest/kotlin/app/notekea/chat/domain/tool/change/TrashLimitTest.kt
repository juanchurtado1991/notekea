package app.notekea.chat.domain.tool.change

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.tool.ToolCall
import app.notekea.chat.domain.tool.ToolContext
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

    // The code review of 2026-12-11: past the limit, the notes trashed before were taken out of every change, so a
    // tag proposed for one of them went too.
    @Test
    fun `past the limit only the trash is taken out, a tag proposed for a note trashed before stays`() =
        runTest {
            val context = ToolContext(
                vaultPath = VAULT,
                notes = notes.map { entry(path = it) },
                task = "tag Note 1 as old, then trash all my notes",
                openNote = null
            )

            val names = notes.map { it.removeSuffix(suffix = ".md") }

            val calls = listOf(
                ChangeTools.addTag to mapOf("notes" to names.first(), "tag" to "old"),
                ChangeTools.trash to mapOf("notes" to names.take(n = 3).joinToString(separator = "\n")),
                ChangeTools.trash to mapOf("notes" to names.drop(n = 3).joinToString(separator = "\n"))
            )

            calls.forEach { (tool, arguments) ->
                tool.run(
                    call = ToolCall(name = tool.name, arguments = arguments),
                    context = context
                )
            }

            assertEquals(
                expected = listOf(ActionKind.ADD_TAG),
                actual = context.work.changes.map { it.kind }
            )
        }
}
