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
    private val fixture = ChatRunnerFixture(hasDefaults = true)

    @Test
    fun `a written note gets the default properties, a chart and a note with its own do not`() =
        runTest {
            fixture.run(
                notes = emptyList(),
                ActionStep(
                    kind = ActionKind.WRITE_FROM_NOTES,
                    content = listOf(
                        NoteDraft(path = FROGS, text = "# Frogs\n\nThey jump.\n"),
                        NoteDraft(
                            path = CLIPPED,
                            text = "---\nsource: https://example.com\n---\n# Page\n"
                        ),
                        NoteDraft(path = CHART, text = "{}")
                    )
                )
            )

            assertEquals(
                expected = listOf(
                    "---\ncreated: 2026-11-10\n---\n# Frogs\n\nThey jump.\n",
                    "---\nsource: https://example.com\n---\n# Page\n",
                    "{}"
                ),
                actual = listOf(FROGS, CLIPPED, CHART).map {
                    fixture.store.texts[it]
                }
            )
        }

    private companion object {
        val FROGS = RelativePath(value = "Frogs.md")
        val CLIPPED = RelativePath(value = "Page.md")
        val CHART = RelativePath(value = "Flow.canvas")
    }
}
