package app.notekea.chat.domain.tool.web

import app.notekea.chat.domain.plan.ReadPage
import app.notekea.chat.domain.tool.TurnWeb
import app.notekea.chat.domain.tool.lookup.PagePassage
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeVectorIndex
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's strategy for the web (2026-12-02): the pages a turn reads are kept as passages in a temporary index
 * and searched as the notes are, so the model reads the parts of all of them closest to the task, in their own words.
 */
class PagePassagesTest {
    private val engine = FakeLlmEngine()
    private val embedder = FakeTextEmbedder()
    private val index = FakeVectorIndex()
    private val pages = pagePassagesOf(engine = engine, embedder = embedder, index = index)
    private val web = TurnWeb()

    private val marathon = ReadPage(
        address = "https://a.org/marathon",
        text = "A marathon is 42.195 kilometres long."
    )

    private val bananas = ReadPage(
        address = "https://b.org/bananas",
        text = "Bananas are rich in potassium."
    )

    private suspend fun closest(): List<PagePassage> =
        pages.closest(question = "How long is a marathon?", web = web)

    @Test
    fun `the parts of every page read are found, the closest first, each with its address`() =
        runTest {
            engine.scoreOf = { _, text ->
                if ("marathon" in text) 4f else -2f
            }

            pages.keep(page = bananas, web = web)
            pages.keep(page = marathon, web = web)

            assertEquals(
                expected = listOf(
                    PagePassage(address = marathon.address, text = marathon.text),
                    PagePassage(address = bananas.address, text = bananas.text)
                ),
                actual = closest()
            )
        }

    @Test
    fun `pages that do not answer the task give no part, as notes give none`() = runTest {
        engine.scoreOf = { _, _ ->
            -9f
        }

        pages.keep(page = bananas, web = web)

        assertEquals(expected = emptyList<PagePassage>(), actual = closest())
    }

    @Test
    fun `a turn's pages are forgotten when it ends, and it finds none of another's`() = runTest {
        val other = TurnWeb()
        pages.keep(page = marathon, web = web)
        pages.keep(page = bananas, web = other)
        val found = closest().map { it.address }
        web.end()
        val after = closest().map { it.address }
        val kept = index.notes.values.sumOf { it.size }

        assertEquals(
            expected = listOf(listOf(marathon.address), emptyList<String>(), 1),
            actual = listOf(found, after, kept)
        )
    }

    @Test
    fun `a page the index could not take is not kept, and nothing is found of it`() = runTest {
        embedder.failure = EmbeddingError.EngineFailed
        val isKept = pages.keep(page = marathon, web = web)

        assertEquals(
            expected = listOf(false, emptyList<PagePassage>()),
            actual = listOf(isKept, closest())
        )
    }
}
