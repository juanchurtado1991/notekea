package app.notekea.chat.domain.tool.lookup

import app.notekea.chat.domain.answer.PassageSearch
import app.notekea.core.llm.domain.LlmEngine

/**
 * The part of a page the model is given for a task, chosen by the code: the page's start and, of what follows, the
 * passages the reranker finds closest to the task, in the page's order. Given a page's start alone, the model never
 * saw a fact written further down (9 of the 66 web tasks the 12B failed for a text not said, 2026-12-02).
 */
class PagePart(private val llmEngine: LlmEngine) {
    suspend fun of(page: String, task: String): String {
        val start = page.take(n = START)
        val passages = passagesOf(text = page.drop(n = START).take(n = REST))
        if (passages.isEmpty()) return start

        val scores = llmEngine.rerank(query = task, texts = passages).valueOrNull()
            ?: return start

        // As the notes' passages are: one the reranker scores under the gate does not answer the task.
        val closest = passages
            .indices
            .filter {
                scores[it] >= PassageSearch.GATE
            }
            .sortedByDescending {
                scores[it]
            }
            .take(n = FURTHER)
            .sorted()
            .map {
                passages[it]
            }

        if (closest.isEmpty()) return start

        return (listOf(start, FURTHER_ON) + closest).joinToString(separator = "\n")
    }

    // [text] in passages of [PASSAGE] characters at most: its lines in order, as many in a passage as fit, and a
    // line too long cut there.
    private fun passagesOf(text: String): List<String> = text
        .lines()
        .filter { it.isNotBlank() }
        .flatMap { it.chunked(size = PASSAGE) }
        .fold(initial = emptyList()) { passages, line ->
            val last = passages.lastOrNull()
            val isFitting = last != null && last.length + 1 + line.length <= PASSAGE
            if (isFitting) passages.dropLast(n = 1) + "$last\n$line" else passages + line
        }

    companion object {
        /** A page's first characters, always given. */
        const val START = 3_000

        /** What separates the page's start from the passages chosen further on in it. */
        const val FURTHER_ON = "(…) Further on, the parts of the page closest to the task:"

        // Past its start a page is read this far, in passages the reranker scores one by one.
        private const val REST = 40_000
        private const val PASSAGE = 500
        private const val FURTHER = 3
    }
}
