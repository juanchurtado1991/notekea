package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A link to a chart puts the chart in the note by its file's name: a bare name would lead to a note. */
class ChartLinkEmbedTest {
    @Test
    fun `a link to a chart puts the chart in the note`() = runTest {
        val fixture = ChatRunnerFixture()
        val note = RelativePath("Qwen 4.md")
        fixture.store.texts[note] = "# Qwen 4\n"

        fixture.run(
            listOf(entry(note.value)),
            ActionStep(
                ActionKind.LINK_NOTES,
                listOf(note),
                target = RelativePath("Ecosistema Qwen.canvas")
            )
        )

        assertEquals(
            "# Qwen 4\n\n![[Ecosistema Qwen.canvas]]\n",
            fixture.store.texts[note]
        )
    }
}
