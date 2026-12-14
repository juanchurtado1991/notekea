package app.notekea.chat.domain.answer

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeNoteContentStore
import app.notekea.core.notes.domain.NoteFixtures.VAULT
import app.notekea.core.notes.domain.NoteFixtures.entry
import app.notekea.core.notes.domain.NoteTextCache
import app.notekea.core.notes.domain.RelativePath
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A fresh batch's 19, 2026-12-13: "resúmeme todo el vault en pocas líneas" was told from the names alone, "they seem
 * to be recipes", as the map gave the model no note's words. A small vault's map gives each note's first words.
 */
class VaultSummaryTest {
    private val store = FakeNoteContentStore()
    private val engine = FakeLlmEngine()

    private val describeVault = DescribeVaultUseCase(
        llmEngine = engine,
        noteTextCache = NoteTextCache(contentStore = store)
    )

    @Test
    fun `a small vault is mapped with each note's first words, its marks left out`() = runTest {
        val plan =
            "---\nstatus: planning\n---\n# Garden plan\n\n> [!info] Beds\n> Three raised beds by the fence."

        val budget = "# Budget 2026\n\n| Item | Planned |\n|---|---|\n| Kitchen | 4500 |"

        val idea =
            "![[Pasted image.png]]\n```kotlin\nfun main() {}\n```\n**Run** models <b>offline</b> with " +
                "[llama.cpp](https://github.com/ggml-org/llama.cpp).\n\n---\n- [x] Try a 3-bit model"

        store.texts[RelativePath(value = "Ideas/Local AI.md")] = idea
        store.texts[RelativePath(value = "Projects/Garden plan.md")] = plan
        store.texts[RelativePath(value = "Projects/Budget 2026.md")] = budget

        val notes = listOf(
            entry(path = "Projects/Garden plan.md"),
            entry(path = "Projects/Budget 2026.md"),
            entry(path = "Journal/2026-10-20.md"),
            entry(path = "Journal/2026-10-21.md"),
            entry(path = "Ideas/Local AI.md")
        )

        describeVault(question = "summarize my vault", vaultPath = VAULT, notes = notes).toList()
        val map = engine.generated.single().first().text.substringAfter(delimiter = "Vault:\n")

        val expected = listOf(
            "- Projects (2): Budget 2026, Garden plan",
            "  - Budget 2026: Item, Planned Kitchen, 4500",
            "  - Garden plan: Beds Three raised beds by the fence.",
            "- Journal (2): dated 2026-10-20 to 2026-10-21",
            "- Ideas (1): Local AI",
            "  - Local AI: Run models offline with llama.cpp. [x] Try a 3-bit model"
        )

        val folders = map
            .lines()
            .drop(n = 1)
            .take(n = 6)

        assertEquals(expected = expected, actual = folders)
    }

    @Test
    fun `an overview has room to tell its map again, within the model's context`() = runTest {
        val notes = (1..40).map { entry(path = "Recipes/Recipe $it.md") }

        notes.forEach {
            store.texts[it.file.path] = "Two cups of flour, a pinch of salt and warm water, mixed and rested."
        }

        describeVault(question = "summarize my vault", vaultPath = VAULT, notes = notes).toList()
        val prompt = engine.generated.single().joinToString(separator = "\n") { it.text }
        val room = engine.options.single().maxTokens

        // Each note's words told again take more than the 600 tokens an overview of names had.
        assertEquals(
            expected = listOf(true, true),
            actual = listOf(room > 900, engine.countTokens(text = prompt) + room <= 4096)
        )
    }
}
