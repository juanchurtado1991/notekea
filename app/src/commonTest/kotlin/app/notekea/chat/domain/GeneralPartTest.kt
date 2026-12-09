package app.notekea.chat.domain

import app.notekea.chat.data.GhostTextNotesReader
import app.notekea.chat.domain.plan.ActionKind
import app.notekea.chat.domain.plan.ActionStep
import app.notekea.chat.domain.plan.ComposeNotesUseCase
import app.notekea.chat.domain.prompt.WritePrompt
import app.notekea.core.domain.Outcome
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
 * The developer's choice of 2026-12-09: "crea una nota con la receta de arepas de queso" had no cheese, as the notes
 * have none. What the request asks and the notes lack is written apart, under "No viene de tus notas", and its
 * figures are not checked against the notes.
 */
class GeneralPartTest {
    private val engine = FakeLlmEngine()
    private val store = FakeNoteContentStore()
    private val recipe = RelativePath(value = "Recipes/Arepas.md")

    private val compose = ComposeNotesUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = store),
        notesReader = GhostTextNotesReader()
    )

    @Test
    fun `what the notes lack is set apart under its heading, its figures not refused`() = runTest {
        store.texts[recipe] = "# Arepas\n\n- 2 cups of corn flour\n- 1 teaspoon of salt"

        engine.reply = {
            "- 2 cups of corn flour\n- 1 teaspoon of salt\n${WritePrompt.GENERAL_MARK}\n- 100 g of grated cheese"
        }

        val written = compose(
            ActionStep(
                kind = ActionKind.WRITE_FROM_NOTES,
                notes = listOf(recipe),
                title = "Arepas de queso"
            ),
            "crea una nota con la receta de arepas de queso",
            VAULT,
            listOf(entry(path = recipe.value))
        )

        val text = (written as Outcome.Success).value.content.single().text

        val asked = engine.generated.count {
            it.first().text.startsWith(prefix = "You write the body")
        }

        assertEquals(
            expected = listOf(true, true, false, 1),
            actual = listOf(
                "## No viene de tus notas\n\n- 100 g of grated cheese" in text,
                text.indexOf(string = "[[Arepas]]") < text.indexOf(string = "## No viene"),
                WritePrompt.GENERAL_MARK in text,
                asked
            )
        )
    }
}
