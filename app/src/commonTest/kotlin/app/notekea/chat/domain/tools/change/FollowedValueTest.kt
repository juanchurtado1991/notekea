package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.chat.domain.writing.PastedText
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The held-out suite of 2026-12-09: "pasa los libros de 5 estrellas a favoritos", then "sapiens también", rated
 * Sapiens 5 besides moving it. A follow-up carries on the earlier change, not the value it chose notes by.
 */
class FollowedValueTest {
    // How many changes the proposal holds after Sapiens is rated 5 for [task], the last answer having set [set].
    private suspend fun rated(task: String, set: List<String> = emptyList()): Int {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf("Books/Sapiens.md", "Books/Dune.md").map { entry(path = it) },
            task = task,
            openNote = null,
            lastProperties = set
        )

        val call = ToolCall(
            name = ChangeTools.setProperty.name,
            arguments = mapOf("notes" to "Books/Sapiens", "property" to "rating", "value" to "5")
        )

        // Called again, as the E4B did: a property the task does not write is held only once.
        repeat(times = 2) { ChangeTools.setProperty.run(call = call, context = context) }

        return context.work.changes.count { it.kind == ActionKind.SET_PROPERTY }
    }

    @Test
    fun `a follow-up sets a value the earlier request chose by only if that turn set it`() =
        runTest {
            val goes = PastedText.GOES_ON
            val moved = "pasa los libros de 5 estrellas a favoritos"

            assertEquals(
                expected = listOf(0, 1, 1, 1),
                actual = listOf(
                    rated(task = "$moved${goes}sapiens también"),
                    rated(
                        task = "ponle rating 5 a dune${goes}sapiens también",
                        set = listOf("rating")
                    ),
                    rated(task = "$moved${goes}sapiens también, con rating 5"),
                    rated(task = "ponle rating 5 a sapiens")
                )
            )
        }
}
