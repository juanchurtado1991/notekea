package app.notekea.chat.domain.tools.lookup

import app.notekea.chat.domain.tools.TurnWeb
import app.notekea.chat.domain.tools.web.pagePassagesOf
import app.notekea.chat.domain.writing.ReadPage
import app.notekea.core.domain.Outcome
import app.notekea.core.embedding.domain.EmbeddingError
import app.notekea.core.embedding.domain.FakeTextEmbedder
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.notes.domain.FakeVectorIndex
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.index.IndexError
import app.notekea.core.notes.domain.index.NoteChunk
import app.notekea.core.notes.domain.index.VectorIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/**
 * The pages a turn reads are kept as passages in a temporary index and searched as the notes are: each page's start,
 * then the parts of all closest to the task.
 */
class PagePassagesTest {
    private val engine = FakeLlmEngine()
    private val embedder = FakeTextEmbedder()
    private val index = FakeVectorIndex()
    private val pages = pagePassagesOf(engine, embedder, index)
    private val web = TurnWeb()

    private val marathon = ReadPage(
        "https://a.org/marathon",
        "$START\n\n## Distances\n\n$FACT"
    )

    private val bananas = ReadPage(
        "https://b.org/bananas",
        "$START\n\n## Food\n\nBananas are rich in potassium."
    )

    // Each part found as the model is told it: where it is, and its last line.
    private suspend fun further(): List<String> = pages
        .further(question = "How long is a marathon?", web = web)
        .map { "${it.place}: ${it.text.lines().last()}" }

    @Test
    fun `the parts past each page's start are found, in the pages' order, each under where it is`() = runTest {
        engine.scoreOf = { _, text ->
            when {
                "marathon" in text -> 4f
                "Bananas" in text -> 2f
                else -> UNDER_THE_GATE
            }
        }

        pages.keep(bananas, web)
        pages.keep(marathon, web)

        assertEquals(
            listOf(
                "https://b.org/bananas, under \"Food\": Bananas are rich in potassium.",
                "https://a.org/marathon, under \"Distances\": A marathon is 42.195 kilometres long."
            ),
            further()
        )
    }

    // The E2B's web exams of 2026-12-02: a shop's page given by its closest parts alone lost its start, the product
    // and its price. The start is given whole when the page is fetched, so no part of it is found again; a page
    // read beside the one fetched was not shown, and its start is found as any part.
    @Test
    fun `what a page fetched says in its start is not found again, and a page read beside it is all new`() = runTest {
        val short = ReadPage(marathon.address, FACT)
        pages.keep(short, web)
        val beside = further()
        web.shown += short.address

        assertEquals(
            listOf(listOf("${short.address}: $FACT"), emptyList()),
            listOf(beside, further())
        )
    }

    @Test
    fun `pages that do not answer the task give no part, as notes give none`() = runTest {
        engine.scoreOf = { _, _ -> UNDER_THE_GATE }
        pages.keep(bananas, web)
        assertEquals(emptyList(), further())
    }

    @Test
    fun `a turn's pages are forgotten when it ends, and it finds none of another's`() = runTest {
        val other = TurnWeb()
        pages.keep(marathon, web)
        pages.keep(bananas, other)
        val found = further().joinToString()
        web.end()
        val after = further()
        val kept = index.notes.values.sumOf { it.size }

        assertEquals(
            listOf(true, false, emptyList<String>(), 1),
            listOf(marathon.address in found, bananas.address in found, after, kept)
        )
    }

    // Stopped while the index took a page, the turn knew nothing of it, and the page stayed for good.
    @Test
    fun `a page put when the turn was stopped is forgotten with it, and so is one a killed run left`() = runTest {
        index.put("notekea:pages", RelativePath("old/1.md"), emptyList(), emptyList())
        val stopped = pagePassagesOf(engine, embedder, StoppedAfterPut(index))

        assertFailsWith<CancellationException> { stopped.keep(marathon, web) }
        web.end()

        assertEquals(
            emptyMap(),
            index.notes["notekea:pages"].orEmpty()
        )
    }

    // The index as it is when the turn is stopped during a put: the page is in it, and the call throws.
    private class StoppedAfterPut(private val index: VectorIndex) : VectorIndex by index {
        override suspend fun put(
            vaultPath: String,
            note: RelativePath,
            chunks: List<NoteChunk>,
            vectors: List<FloatArray>
        ): Outcome<Unit, IndexError> {
            index.put(vaultPath, note, chunks, vectors)
            throw CancellationException("stopped")
        }
    }

    @Test
    fun `a page the index could not take is not kept, and nothing is found of it`() = runTest {
        embedder.failure = EmbeddingError.EngineFailed
        val isKept = pages.keep(marathon, web)

        assertEquals(
            listOf(false, emptyList<String>()),
            listOf(isKept, further())
        )
    }

    private companion object {
        // A page's start, longer than what the model is given whole: what the index gives lies past it.
        val START = "The club's news of the week. ".repeat(120)
        const val FACT = "A marathon is 42.195 kilometres long."
        const val UNDER_THE_GATE = -9f
    }
}
