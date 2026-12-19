package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.TurnWeb
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeVectorIndex
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The developer's strategy for the web (2026-12-02): the pages a turn reads are kept as passages in a temporary index
 * and searched as the notes are. The model reads each page's start, and past it the parts of all of them closest to
 * the task, in their own words.
 */
class PagePassagesTest {
    private val engine = FakeLlmEngine()
    private val embedder = FakeTextEmbedder()
    private val index = FakeVectorIndex()
    private val pages = pagePassagesOf(engine = engine, embedder = embedder, index = index)
    private val web = TurnWeb()

    private val marathon = ReadPage(
        address = "https://a.org/marathon",
        text = "$START\n\n## Distances\n\n$FACT"
    )

    private val bananas = ReadPage(
        address = "https://b.org/bananas",
        text = "$START\n\n## Food\n\nBananas are rich in potassium."
    )

    // Each part found as the model is told it: where it is, and its last line.
    private suspend fun further(): List<String> = pages
        .further(question = "How long is a marathon?", web = web)
        .map { "${it.place}: ${it.text.lines().last()}" }

    @Test
    fun `the parts past each page's start are found, in the pages' order, each under where it is`() =
        runTest {
            engine.scoreOf = { _, text ->
                when {
                    "marathon" in text -> 4f
                    "Bananas" in text -> 2f
                    else -> UNDER_THE_GATE
                }
            }

            pages.keep(page = bananas, web = web)
            pages.keep(page = marathon, web = web)

            assertEquals(
                expected = listOf(
                    "https://b.org/bananas, under \"Food\": Bananas are rich in potassium.",
                    "https://a.org/marathon, under \"Distances\": A marathon is 42.195 kilometres long."
                ),
                actual = further()
            )
        }

    // The E2B's web exams of 2026-12-02: a shop's page given by its closest parts alone lost its start, the product
    // and its price. The start is given whole when the page is fetched, so no part of it is found again; a page
    // read beside the one fetched was not shown, and its start is found as any part.
    @Test
    fun `what a page fetched says in its start is not found again, and a page read beside it is all new`() =
        runTest {
            val short = ReadPage(address = marathon.address, text = FACT)
            pages.keep(page = short, web = web)
            val beside = further()
            web.shown += short.address

            assertEquals(
                expected = listOf(listOf("${short.address}: $FACT"), emptyList()),
                actual = listOf(beside, further())
            )
        }

    @Test
    fun `pages that do not answer the task give no part, as notes give none`() = runTest {
        engine.scoreOf = { _, _ -> UNDER_THE_GATE }
        pages.keep(page = bananas, web = web)
        assertEquals(expected = emptyList(), actual = further())
    }

    @Test
    fun `a turn's pages are forgotten when it ends, and it finds none of another's`() = runTest {
        val other = TurnWeb()
        pages.keep(page = marathon, web = web)
        pages.keep(page = bananas, web = other)
        val found = further().joinToString()
        web.end()
        val after = further()
        val kept = index.notes.values.sumOf { it.size }

        assertEquals(
            expected = listOf(true, false, emptyList<String>(), 1),
            actual = listOf(marathon.address in found, bananas.address in found, after, kept)
        )
    }

    @Test
    fun `a page the index could not take is not kept, and nothing is found of it`() = runTest {
        embedder.failure = EmbeddingError.EngineFailed
        val isKept = pages.keep(page = marathon, web = web)

        assertEquals(
            expected = listOf(false, emptyList<String>()),
            actual = listOf(isKept, further())
        )
    }

    private companion object {
        // A page's start, longer than what the model is given whole: what the index gives lies past it.
        val START = "The club's news of the week. ".repeat(n = 120)
        const val FACT = "A marathon is 42.195 kilometres long."
        const val UNDER_THE_GATE = -9f
    }
}
