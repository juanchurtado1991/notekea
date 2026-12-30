package app.notekea.feature.clips.domain.section

import app.notekea.core.llm.domain.FakeLlmEngine
import app.notekea.feature.clips.domain.article.Article
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class SupportCheckTest {
    private val engine = FakeLlmEngine()

    @Test
    fun `a sentence is kept whole through the dots of its versions, links and file names`() = runTest {
        engine.scoreOf = { query, _ ->
            if ("Coffee" in query) -9f else 2f
        }

        val kept = SupportCheck(llmEngine = engine).backed(
            "- Node.js 3.5 is at https://x.com/a.html. Coffee cures everything! It runs on e.g. Linux.",
            Article("Node", listOf("Node.js 3.5 runs on Linux."))
        )

        assertEquals("- Node.js 3.5 is at https://x.com/a.html. It runs on e.g. Linux.", kept)
    }
}
