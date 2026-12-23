package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note the chat writes starts with its creation date; a chart is no note, and a clipped page keeps its properties.
 */
class ChatNoteDefaultsTest {
    private val fixture = ChatRunnerFixture(true)

    @Test
    fun `a written note gets the default properties, a chart and a note with its own do not`() = runTest {
        fixture.run(
            notes = emptyList(),
            ActionStep(
                ActionKind.WRITE_FROM_NOTES,
                content = listOf(
                    NoteDraft(FROGS, "# Frogs\n\nThey jump.\n"),
                    NoteDraft(
                        CLIPPED,
                        "---\nsource: https://example.com\n---\n# Page\n"
                    ),
                    NoteDraft(CHART, "{}")
                )
            )
        )

        assertEquals(
            listOf(
                "---\ncreated: 2026-11-10\n---\n# Frogs\n\nThey jump.\n",
                "---\nsource: https://example.com\n---\n# Page\n",
                "{}"
            ),
            listOf(FROGS, CLIPPED, CHART).map {
                fixture.store.texts[it]
            }
        )
    }

    @Test
    fun `a note asked for in a folder written in another case is made, and told, where the vault has it`() = runTest {
        fixture.operations.existing += RelativePath("Journal")
        val step = ActionStep(ActionKind.CREATE_NOTE, title = "Lima", folder = RelativePath("journal"))

        val done = fixture.run(notes = emptyList(), step)

        assertEquals(listOf(RelativePath("Journal/Lima.md")), done.valueOrNull()?.created)
    }

    private companion object {
        val FROGS = RelativePath("Frogs.md")
        val CLIPPED = RelativePath("Page.md")
        val CHART = RelativePath("Flow.canvas")
    }
}
