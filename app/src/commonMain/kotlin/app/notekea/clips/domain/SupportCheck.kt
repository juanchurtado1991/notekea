package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.index.PassageSnippet

/**
 * Keeps only the sentences of the model's notes the article backs: each is scored by the reranker against the article's
 * passages and dropped when under [SUPPORT] for all; a heading left empty goes too.
 */
class SupportCheck(private val llmEngine: LlmEngine) {
    suspend fun backed(notes: String, article: Article): String {
        val passages = passagesOf(article)
        if (passages.isEmpty()) return ""
        val kept = notes.lines().mapNotNull { line -> keptOf(line, passages) }
        return withoutEmptyHeadings(lines = kept).joinToString("\n").trim()
    }

    /** [line] with only its backed sentences; null when none is. */
    private suspend fun keptOf(line: String, passages: List<String>): String? {
        val marks = LineMarks.of(line)
        if (line.isBlank() || marks.isHeading) return line

        val marker = line.substring(0, marks.textStart)

        // Split as the search's snippets are ([PassageSnippet.SENTENCE]): at every dot, "Node.js 3.5" came back as
        // "Node. js 3. 5", and links and file names broke the same way (code review 2026-12-11).
        val sentences = PassageSnippet.SENTENCE
            .findAll(input = line.removePrefix(marker))
            .map { it.value.trim() }
            .toList()

        val backed = sentences.filter { sentence ->
            val scores = llmEngine.rerank(sentence, passages)
            (scores.valueOrNull()?.maxOrNull() ?: Float.NEGATIVE_INFINITY) >= SUPPORT
        }

        return if (backed.isEmpty()) null else marker + backed.joinToString(" ")
    }

    private fun withoutEmptyHeadings(lines: List<String>): List<String> = lines.filterIndexed { index, line ->
        if (!LineMarks.of(line).isHeading) return@filterIndexed true

        lines
            .drop(n = index + 1)
            .takeWhile {
                !LineMarks.of(it).isHeading
            }.any { it.isNotBlank() }
    }

    private fun passagesOf(article: Article): List<String> {
        val windows = mutableListOf<String>()
        val current = StringBuilder()

        article.paragraphs.forEach { paragraph ->
            val isFull = current.length + paragraph.length > PASSAGE_CHARS && current.isNotEmpty()

            if (isFull) {
                windows += current.toString()
                current.clear()
            }

            current.append(paragraph).append('\n')
        }

        if (current.isNotBlank()) windows += current.toString()

        return windows.take(MAX_PASSAGES)
    }

    companion object {
        /** The reranker's score a sentence needs against one passage to be backed by the article. */
        const val SUPPORT = -3f
        private const val PASSAGE_CHARS = 700
        private const val MAX_PASSAGES = 40
    }
}
