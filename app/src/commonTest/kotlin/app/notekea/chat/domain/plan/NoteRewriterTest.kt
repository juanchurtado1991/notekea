package app.notekea.chat.domain.plan

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's use of 2026-12-07: "hace bonita la nota y formateala" of a CV could only write a new note, which
 * was there already. The note's own text is written again, its lists numbered as the formatting likes, and a figure
 * it does not write fails it.
 */
class NoteRewriterTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cv = RelativePath(value = "CV Daniela.md")

    private val rewriter = NoteRewriter(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = store)
    )

    private val step = ActionStep(
        kind = ActionKind.REWRITE_NOTE,
        notes = listOf(cv),
        text = "formatéala con secciones"
    )

    private suspend fun rewritten(reply: String): Any = try {
        engine.reply = { reply }
        rewriter.of(step = step, vaultPath = VAULT, notes = listOf(entry(path = cv.value))).text
    } catch (problem: ComposeProblem) {
        problem.problem
    }

    @Test
    fun `a note is written again, and a figure it does not write fails it`() = runTest {
        store.texts[cv] = "Daniela Pérez. Gestión de proyectos, 5 años. Inteligencia artificial."

        val formatted = "## Perfil\n\n1. Gestión de proyectos, 5 años\n2. Inteligencia artificial"
        val invented = "## Perfil\n\nGestión de proyectos, 5 años, 12 clientes."

        assertEquals(
            expected = listOf<Any>("$formatted\n", ActionProblem.NotBacked),
            actual = listOf(rewritten(reply = formatted), rewritten(reply = invented))
        )
    }
}
