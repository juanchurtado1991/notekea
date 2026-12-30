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

class FollowedValueTest {
    private suspend fun rated(task: TurnTask, set: List<String> = emptyList()): Int {
        val context = ToolContext(
            VAULT,
            listOf("Books/Sapiens.md", "Books/Dune.md").map { entry(it) },
            task,
            null,
            lastProperties = set
        )

        val call = ToolCall(
            ChangeTools.setProperty.name,
            mapOf("notes" to "Books/Sapiens", "property" to "rating", "value" to "5")
        )

        // Called twice: a property the task does not write is held only once.
        repeat(2) { ChangeTools.setProperty.run(call, context) }

        return context.work.changes.count { it.kind == ActionKind.SET_PROPERTY }
    }

    @Test
    fun `a follow-up sets a value the earlier request chose by only if that turn set it`() = runTest {
        val moved = TurnTask("pasa los libros de 5 estrellas a favoritos")

        assertEquals(
            listOf(0, 1, 1, 1),
            listOf(
                rated(moved.goingOn("sapiens también")),
                rated(TurnTask("ponle rating 5 a dune").goingOn("sapiens también"), listOf("rating")),
                rated(moved.goingOn("sapiens también, con rating 5")),
                rated(TurnTask("ponle rating 5 a sapiens"))
            )
        )
    }
}
