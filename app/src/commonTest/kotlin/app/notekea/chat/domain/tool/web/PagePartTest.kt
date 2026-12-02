package app.notekea.chat.domain.tool.web

import app.notekea.chat.domain.tool.lookup.PagePart
import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.core.llm.domain.LlmError
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The web exams of 2026-12-02: the model was given a page's first 3,000 characters, and in nine tasks of the 12B's
 * the fact asked for was written further down ("400 metros" above the valley, of Monte Albán's main square).
 */
class PagePartTest {
    private val engine = FakeLlmEngine()
    private val start = "s".repeat(n = PagePart.START)
    private val history = passage(text = "History of the site")
    private val square = passage(text = "The main square stands 400 metres above the valley")
    private val hours = passage(text = "Opening hours")
    private val bus = passage(text = "How to get there by bus")
    private val page = listOf(start, history, square, hours, bus).joinToString(separator = "\n")

    // A line long enough to be a passage of its own.
    private fun passage(text: String): String = text.padEnd(length = 480, padChar = '.')

    private suspend fun partOf(page: String): String = PagePart(llmEngine = engine).of(
        page = page,
        task = "How high above the valley is the main square?"
    )

    @Test
    fun `a page no longer than its start is given whole`() = runTest {
        assertEquals(
            expected = "The square stands 400 metres above the valley.",
            actual = partOf(page = "The square stands 400 metres above the valley.")
        )
    }

    @Test
    fun `past its start, the passages closest to the task are given, in page order`() = runTest {
        engine.scoreOf = { _, text ->
            when {
                "400 metres" in text -> 4f
                "bus" in text -> 2f
                "History" in text -> 1f
                else -> 0f
            }
        }

        assertEquals(
            expected = listOf(start, PagePart.FURTHER_ON, history, square, bus)
                .joinToString(separator = "\n"),
            actual = partOf(page = page)
        )
    }

    @Test
    fun `with no passage close to the task, or no reranker, the start is given alone`() = runTest {
        engine.scoreOf = { _, _ ->
            -9f
        }

        val far = partOf(page = page)
        engine.failure = LlmError.NoModel
        val unranked = partOf(page = page)

        assertEquals(
            expected = listOf(start, start),
            actual = listOf(far, unranked)
        )
    }
}
