package app.notekea.chat.domain

import app.notekea.chat.domain.answer.AnswerSource
import app.notekea.chat.domain.answer.AnswerStep
import app.notekea.chat.domain.replies.ConverseUseCase
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.WebSourcesFolder
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Talk instead of an answer: about a note, it reads the note and shows it as the source. */
class TalkAboutNoteTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()
    private val cache = NoteTextCache(store)

    @Test
    fun `talk about a note reads it and shows it as the source`() = runTest {
        store.texts[AREPAS] = "Mix corn flour with warm water and salt."
        engine.reply = { "I like it: it is short and clear." }

        val talk = ConverseUseCase(llmEngine = engine, noteTextCache = cache)(
            message = "what do you think of it?",
            history = listOf(
                ChatExchange("How do I make arepas?", "Mix corn flour.")
            ),
            vaultPath = VAULT,
            note = entry(AREPAS.value)
        ).toList().last() as AnswerStep.Done

        assertEquals(
            listOf(AREPAS),
            talk.answer.sources.map { it.note }
        )
    }

    @Test
    fun `the source is where the note itself writes the text read, also in a clipped page`() = runTest {
        val clipped = "---\nurl: https://example.org\n---\n\n# Arepas\n\nMy notes on it.\n\n" +
            "${WebSourcesFolder.ORIGINAL_HEADING}\n\nMix corn flour with warm water."

        val source = sourceOf(clipped)
        val body = cache.bodyOf(VAULT, entry(AREPAS.value)).orEmpty()

        assertEquals(
            listOf(source.text, "${WebSourcesFolder.ORIGINAL_HEADING}\n\nMix corn flour with warm water."),
            listOf(body.substring(source.range), source.text)
        )
    }

    @Test
    fun `text read from a document the note attaches is at no place of the note`() = runTest {
        val menu = RelativePath("Recipes/Menu.pdf")
        store.texts[menu] = "Arepas on Monday."

        assertEquals(IntRange.EMPTY, sourceOf("![[Menu.pdf]]", listOf(entry(menu.value))).range)
    }

    @Test
    fun `the last reply asked again is said whole, however long it was`() = runTest {
        val long = "Los tomates van junto a la cerca. ".repeat(60).trim()
        engine.reply = { long }
        engine.cutsReplies = true

        val said = ConverseUseCase(llmEngine = engine, noteTextCache = cache)(
            message = "en español",
            history = listOf(ChatExchange("where do the tomatoes go?", long)),
            vaultPath = VAULT,
            note = null
        ).toList().last() as AnswerStep.Done

        assertEquals(long, said.answer.text)
    }

    @Test
    fun `the person is told when only the start of the note was read`() = runTest {
        val told = listOf("Mix corn flour.", "Mix corn flour. ".repeat(500)).map { text ->
            store.texts[AREPAS] = text
            val cache = NoteTextCache(store)

            ConverseUseCase(llmEngine = engine, noteTextCache = cache)(
                message = "what do you think of it?",
                history = emptyList(),
                vaultPath = VAULT,
                note = entry(AREPAS.value)
            ).toList().filterIsInstance<AnswerStep.Cut>().map { it.names }
        }

        assertEquals(listOf(emptyList(), listOf(listOf("Arepas"))), told)
    }

    private suspend fun sourceOf(text: String, others: List<NoteEntry> = emptyList()): AnswerSource {
        store.texts[AREPAS] = text
        val note = entry(AREPAS.value)

        val talk = ConverseUseCase(llmEngine = engine, noteTextCache = cache)(
            message = "what do you think of it?",
            history = emptyList(),
            vaultPath = VAULT,
            note = note,
            notes = others + note
        ).toList().last() as AnswerStep.Done

        return talk.answer.sources.single()
    }

    private companion object {
        val AREPAS = RelativePath("Recipes/Arepas.md")
    }
}
