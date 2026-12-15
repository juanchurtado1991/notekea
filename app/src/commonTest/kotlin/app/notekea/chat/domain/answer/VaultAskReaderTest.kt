package app.notekea.chat.domain.answer

import app.notekea.chat.domain.prompt.OverviewKind
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Suite3 33, batches 13 to 17 and again with each word changed (2026-12-15): one folder was asked for, and all were
 * laid out. The code finds the folders a message may name; the model says which one it means.
 */
class VaultAskReaderTest {
    private val engine = FakeLlmEngine()
    private val reader = VaultAskReader(llmEngine = engine)

    private val notes = listOf(
        entry(path = "Ideas/Local AI.md"),
        entry(path = "Personal/Meetings/Doctor.md"),
        entry(path = "Projects/Garden/Beds.md"),
        entry(path = "Work/Meetings/Kickoff.md")
    )

    @Test
    fun `a layout is of the one folder the model says the message names`() = runTest {
        val asks = listOf(
            // After Personal/Meetings and Work, which its words may name too.
            askOf(question = "organize Work/Meetings", folder = 3),
            askOf(question = "how would you lay out projects?", folder = 1),
            askOf(question = "give me ideas to organize my notes", folder = 0)
        )

        assertEquals(
            expected = listOf(
                VaultAsk(kinds = listOf(OverviewKind.ONE_FOLDER), folder = "Work/Meetings"),
                VaultAsk(kinds = listOf(OverviewKind.ONE_FOLDER), folder = "Projects"),
                VaultAsk(kinds = listOf(OverviewKind.FOLDERS))
            ),
            actual = asks
        )
    }

    @Test
    fun `a message that names no folder is not asked which`() = runTest {
        askOf(question = "how would you organize my vault?", folder = 1)
        assertEquals(expected = 1, actual = engine.generated.size)
    }

    @Test
    fun `a model that fails is a summary of the whole vault`() = runTest {
        engine.failure = LlmError.EngineFailed
        val ask = reader.askOf(question = "organize Ideas", notes = notes)
        assertEquals(expected = VaultAsk(kinds = listOf(OverviewKind.SUMMARY)), actual = ask)
    }

    private suspend fun askOf(question: String, folder: Int): VaultAsk {
        val replies = ArrayDeque(listOf("{\"asks\":[\"folders\"]}", "{\"folder\":\"$folder\"}"))
        engine.reply = { replies.removeFirst() }
        return reader.askOf(question = question, notes = notes)
    }
}
