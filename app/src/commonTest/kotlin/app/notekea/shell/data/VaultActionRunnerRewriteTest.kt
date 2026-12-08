package app.notekea.shell.data

import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.NoteDraft
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A note written again by the chat (`rewrite_note`): its text replaced at Do it, its properties kept, Undo's back. */
class VaultActionRunnerRewriteTest {
    private val fixture = ChatRunnerFixture()
    private val store = fixture.store

    @Test
    fun `the note's text is written again, its properties kept, Undo's back`() = runTest {
        val before = "---\nauthor: Daniela\n---\nDaniela. Proyectos web.\n"
        store.texts[CV] = before

        val done = fixture.run(
            listOf(entry(path = CV.value)),
            ActionStep(
                kind = ActionKind.REWRITE_NOTE,
                notes = listOf(CV),
                text = "formatéala",
                content = listOf(NoteDraft(path = CV, text = "## Perfil\n\n- Proyectos web\n"))
            )
        )

        val after = store.texts[CV]
        fixture.undo(done = done)

        assertEquals(
            expected = listOf("---\nauthor: Daniela\n---\n## Perfil\n\n- Proyectos web\n", before),
            actual = listOf(after, store.texts[CV])
        )
    }

    private companion object {
        val CV = RelativePath(value = "CV Daniela.md")
    }
}
