package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A "none" the task writes is the value, though a model writes "none" in a field it leaves empty. */
class NoneValueTest {
    private suspend fun said(task: String): String {
        val context = ToolContext(
            VAULT,
            listOf(entry("Home.md")),
            task,
            null
        )

        return ChangeTools
            .setProperty
            .run(
                call = ToolCall(
                    ChangeTools.setProperty.name,
                    mapOf("notes" to "Home", "property" to "priority", "value" to "none")
                ),
                context = context
            ).forModel
            .substringBefore(".")
    }

    @Test
    fun `a none the task writes is the value, one it does not write is no value`() = runTest {
        assertEquals(
            listOf(
                "set_property: added",
                "set_property: not added, the value \"none\" says no value"
            ),
            listOf(
                said("set the priority of Home to none"),
                said("set a priority on Home")
            )
        )
    }
}
