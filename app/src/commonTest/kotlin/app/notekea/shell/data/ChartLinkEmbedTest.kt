package app.notekea.shell.data

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.actions.ActionStep
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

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

        assertEquals("# Qwen 4\n\n![[Ecosistema Qwen.canvas]]\n", fixture.store.texts[note])
    }
}
