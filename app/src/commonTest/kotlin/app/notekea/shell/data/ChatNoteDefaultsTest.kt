package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A note the chat writes starts with its creation date, as one made by hand (the developer, 2026-12-14: only
 * notes created empty had them); a chart is no note, and a page clipped keeps its own properties.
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

    private companion object {
        val FROGS = RelativePath("Frogs.md")
        val CLIPPED = RelativePath("Page.md")
        val CHART = RelativePath("Flow.canvas")
    }
}
