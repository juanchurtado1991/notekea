package app.notekea.cards.domain

import app.notekea.cards.data.GhostCardsReader
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteSections
import app.notekea.core.notes.domain.OutlineFinder
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 15 and a fresh batch's 13, 2026-12-13: the cards of the garden plan had none for "season: spring" and
 * "status: planning", as the model chose its body's lines alone. A property of the note's own is studied by the
 * code's choice; Obsidian's own (tags) are not.
 */
class PropertyCardsTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()

    private val makeCards = MakeCardsUseCase(
        llmEngine = engine,
        reader = GhostCardsReader(),
        noteContentStore = store,
        noteSections = NoteSections(outlineFinder = OutlineFinder())
    )

    @Test
    fun `a note's own properties are studied though the model chose its body alone`() = runTest {
        val note = RelativePath(value = "Projects/Garden plan.md")

        store.texts[note] =
            "---\nstatus: planning\nseason: spring\ntags: [garden]\n---\n# Garden plan\n\nTomatoes go by the fence."

        val written = mutableListOf<String>()
        engine.scoreOf = { _, _ -> 2f }

        engine.reply = { messages ->
            val task = messages.first().text

            val line = messages
                .last()
                .text
                .substringAfter(delimiter = "Line: ")
                .lineSequence()
                .first()

            when {
                task.startsWith(prefix = CHOOSING) -> "{\"language\":\"English\",\"lines\":[3]}"
                task.startsWith(prefix = SORTING) -> "{\"kind\":\"${CardKind.KNOWLEDGE.id}\"}"
                else -> "{\"cards\":[]}".also { written += line }
            }
        }

        makeCards.judged(vaultPath = VAULT, note = note)

        assertEquals(
            expected = listOf(
                "status: planning",
                "season: spring",
                "Tomatoes go by the fence."
            ),
            actual = written
        )
    }

    private companion object {
        const val CHOOSING = "You choose the lines"
        const val SORTING = "You sort a study flashcard"
    }
}
