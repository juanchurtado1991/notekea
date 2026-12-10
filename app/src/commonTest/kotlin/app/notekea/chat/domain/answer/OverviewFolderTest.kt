package app.notekea.chat.domain.answer

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.NoteFixtures.entry
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The third held-out batch, 2026-12-10: "sugiéreme una mejor forma de organizar Meetings" was answered for the whole
 * vault. The overview of a question that names one folder maps that folder alone.
 */
class OverviewFolderTest {
    private val notes =
        listOf("Meetings/Vendor call.md", "Meetings/1-1 Ana.md", "Recipes/Arepas.md").map {
            entry(path = it)
        }

    private suspend fun mapped(question: String): List<Boolean> {
        val engine = FakeLlmEngine()
        DescribeVaultUseCase(llmEngine = engine)(question = question, notes = notes).toList()
        val map = engine.generated.single().first().text
        return listOf("Vendor call" in map, "Arepas" in map)
    }

    @Test
    fun `a question that names a folder maps that folder, one that names none the vault`() =
        runTest {
            assertEquals(
                expected = listOf(listOf(true, false), listOf(true, true)),
                actual = listOf(
                    mapped(question = "sugiéreme una mejor forma de organizar Meetings"),
                    mapped(question = "how would you organize my vault?")
                )
            )
        }
}
