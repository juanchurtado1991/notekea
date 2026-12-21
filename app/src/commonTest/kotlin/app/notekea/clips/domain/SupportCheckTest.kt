package app.notekea.clips.domain

import app.notekea.core.llm.domain.FakeLlmEngine
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The model's notes kept sentence by sentence where the article backs them. */
class SupportCheckTest {
    private val engine = FakeLlmEngine()

    // The code review of 2026-12-11: sentences were cut at every dot, so versions, links and file names came back
    // with spaces inside ("Node. js 3. 5"), and a piece of one could be dropped alone.
    @Test
    fun `a sentence is kept whole through the dots of its versions, links and file names`() =
        runTest {
            engine.scoreOf = { query, _ ->
                if ("Coffee" in query) -9f else 2f
            }

            val kept = SupportCheck(llmEngine = engine).backed(
                notes = "- Node.js 3.5 is at https://x.com/a.html. Coffee cures everything! It runs on e.g. Linux.",
                article = Article(title = "Node", paragraphs = listOf("Node.js 3.5 runs on Linux."))
            )

            assertEquals(
                expected = "- Node.js 3.5 is at https://x.com/a.html. It runs on e.g. Linux.",
                actual = kept
            )
        }
}
