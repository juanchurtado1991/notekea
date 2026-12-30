package app.notekea.feature.chat.domain.answer

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import app.notekea.core.notes.domain.files.NoteFixtures.entry
import app.notekea.feature.chat.data.GhostModelJson
import app.notekea.feature.chat.domain.prompt.OverviewKind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class VaultAskReaderTest {
    private val engine = FakeLlmEngine()
    private val reader = VaultAskReader(engine, GhostModelJson())

    private val notes = listOf(
        entry("Ideas/Local AI.md"),
        entry("Personal/Meetings/Doctor.md"),
        entry("Projects/Garden/Beds.md"),
        entry("Work/Meetings/Kickoff.md")
    )

    @Test
    fun `a layout is of the one folder the model says the message names`() = runTest {
        val asks = listOf(
            askOf("organize Work/Meetings", 3),
            askOf("how would you lay out projects?", 1),
            askOf("give me ideas to organize my notes", 0)
        )

        assertEquals(
            listOf(
                VaultAsk(listOf(OverviewKind.ONE_FOLDER), "Work/Meetings"),
                VaultAsk(listOf(OverviewKind.ONE_FOLDER), "Projects"),
                VaultAsk(listOf(OverviewKind.FOLDERS))
            ),
            asks
        )
    }

    @Test
    fun `a message that names no folder is not asked which`() = runTest {
        askOf("how would you organize my vault?", 1)
        assertEquals(1, engine.generated.size)
    }

    @Test
    fun `a model that fails is a summary of the whole vault`() = runTest {
        engine.failure = LlmError.EngineFailed
        val ask = reader.askOf("organize Ideas", notes)
        assertEquals(VaultAsk(listOf(OverviewKind.SUMMARY)), ask)
    }

    private suspend fun askOf(question: String, folder: Int): VaultAsk {
        val replies = ArrayDeque(listOf("{\"asks\":[\"folders\"]}", "{\"folder\":\"$folder\"}"))
        engine.reply = { replies.removeFirst() }
        return reader.askOf(question, notes)
    }
}
