package app.notekea.chat.domain.tools.change

import app.notekea.chat.domain.tools.ToolCall
import app.notekea.chat.domain.tools.ToolContext
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The code review of 2026-12-11: "none" in a field is what a model writes in one it leaves empty, so "set priority to
 * none" was refused as no value every time. A "none" the task writes is the value.
 */
class NoneValueTest {
    private suspend fun said(task: String): String {
        val context = ToolContext(
            vaultPath = VAULT,
            notes = listOf(entry(path = "Home.md")),
            task = task,
            openNote = null
        )

        return ChangeTools
            .setProperty
            .run(
                call = ToolCall(
                    name = ChangeTools.setProperty.name,
                    arguments = mapOf("notes" to "Home", "property" to "priority", "value" to "none")
                ),
                context = context
            )
            .forModel
            .substringBefore(delimiter = ".")
    }

    @Test
    fun `a none the task writes is the value, one it does not write is no value`() = runTest {
        assertEquals(
            expected = listOf(
                "set_property: added",
                "set_property: not added, the value \"none\" says no value"
            ),
            actual = listOf(
                said(task = "set the priority of Home to none"),
                said(task = "set a priority on Home")
            )
        )
    }
}
