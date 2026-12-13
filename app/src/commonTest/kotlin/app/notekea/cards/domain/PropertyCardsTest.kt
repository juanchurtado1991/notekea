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
        val properties = listOf("status: planning", "season: spring", "tags: [garden]")
        val expected = listOf("status: planning", "season: spring", BODY)
        assertEquals(expected = expected, actual = writtenOf(properties = properties))
    }

    @Test
    fun `a time, an id, a link, a flag or a list item alone is not studied`() = runTest {
        val properties = listOf(
            "created: 2026-11-02T10:00",
            "id: 20261102103000",
            "related: \"[[Mortgage]]\"",
            "cssclasses: wide page",
            "aliases:",
            "  - Vegetable patch",
            "source: https://example.com/beds",
            "uid: 3f2a9bc4-1d2e-4f5a-8b6c-7d8e9f0a1b2c",
            "publish: true",
            "planted: 2026-04-02 10:00 AM",
            "season: spring",
            "beds: 3",
            "categoría: huerto"
        )

        val expected = listOf("season: spring", "beds: 3", "categoría: huerto", BODY)
        assertEquals(expected = expected, actual = writtenOf(properties = properties))
    }

    // The lines the cards were asked of, when the model chose the body's line alone.
    private suspend fun writtenOf(properties: List<String>): List<String> {
        val note = RelativePath(value = "Projects/Garden plan.md")
        val front = properties.joinToString(separator = "\n")
        store.texts[note] = "---\n$front\n---\n# Garden plan\n\n$BODY"

        val written = mutableListOf<String>()
        engine.scoreOf = { _, _ -> 2f }

        engine.reply = { messages ->
            val task = messages.first().text
            val asked = messages.last().text
            val line = asked.substringAfter(delimiter = "Line: ").substringBefore(delimiter = "\n")
            val chosen = "{\"language\":\"English\",\"lines\":[${numberOf(asked = asked)}]}"

            when {
                task.startsWith(prefix = CHOOSING) -> chosen
                task.startsWith(prefix = SORTING) -> "{\"kind\":\"${CardKind.KNOWLEDGE.id}\"}"
                else -> "{\"cards\":[]}".also { written += line }
            }
        }

        makeCards.judged(vaultPath = VAULT, note = note)
        return written
    }

    // The number the body's line is shown with.
    private fun numberOf(asked: String): String {
        val match = NUMBERED.find(input = asked)
        return match?.groupValues?.get(index = 1) ?: "0"
    }

    private companion object {
        const val CHOOSING = "You choose the lines"
        const val SORTING = "You sort a study flashcard"
        const val BODY = "Tomatoes go by the fence."
        val NUMBERED = Regex(pattern = "\\[(\\d+)] Tomatoes")
    }
}
