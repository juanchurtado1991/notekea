package app.notekea.shell.data

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.chat.domain.actions.ActionProblem
import app.notekea.chat.domain.actions.ActionStep
import app.notekea.chat.domain.writing.NoteDraft
import app.notekea.core.domain.Outcome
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
            listOf(entry(CV.value)),
            ActionStep(
                ActionKind.REWRITE_NOTE,
                listOf(CV),
                text = "formatéala",
                line = "Daniela. Proyectos web.\n",
                content = listOf(NoteDraft(CV, "## Perfil\n\n- Proyectos web\n"))
            )
        )

        val after = store.texts[CV]
        fixture.undo(done)

        assertEquals(
            listOf("---\nauthor: Daniela\n---\n## Perfil\n\n- Proyectos web\n", before),
            listOf(after, store.texts[CV])
        )
    }

    // The review of 2026-12-07: a line typed after the card was made was lost at Do it, the draft written over it.
    @Test
    fun `a note edited since its card is left as it is`() = runTest {
        val edited = "Daniela. Proyectos web.\nUna línea nueva.\n"
        store.texts[CV] = edited

        val done = fixture.run(
            listOf(entry(CV.value)),
            ActionStep(
                ActionKind.REWRITE_NOTE,
                listOf(CV),
                line = "Daniela. Proyectos web.\n",
                content = listOf(NoteDraft(CV, "## Perfil\n"))
            )
        )

        assertEquals(
            listOf<Any?>(Outcome.Failure(ActionProblem.NoteChanged("CV Daniela")), edited),
            listOf(done, store.texts[CV])
        )
    }

    private companion object {
        val CV = RelativePath("CV Daniela.md")
    }
}
