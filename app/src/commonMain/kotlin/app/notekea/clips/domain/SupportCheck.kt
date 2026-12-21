package app.notekea.clips.domain

import app.notekea.core.domain.Outcome
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.llm.domain.LlmEngine
import app.notekea.core.notes.domain.index.PassageSnippet

/**
 * Keeps of the model's notes only the sentences the article backs (4.4, as 3.5 checks answers): each sentence is
 * scored by the reranker against the article's passages, and one under [SUPPORT] for all of them is dropped; a
 * heading with nothing left under it goes too.
 */
class SupportCheck(private val llmEngine: LlmEngine) {
    suspend fun backed(notes: String, article: Article): String {
        val passages = passagesOf(article = article)
        if (passages.isEmpty()) return ""
        val kept = notes.lines().mapNotNull { line -> keptOf(line = line, passages = passages) }
        return withoutEmptyHeadings(lines = kept).joinToString(separator = "\n").trim()
    }

    /** [line] with only its backed sentences; null when none is. */
    private suspend fun keptOf(line: String, passages: List<String>): String? {
        val marks = LineMarks.of(line = line)
        if (line.isBlank() || marks.isHeading) return line

        val marker = line.substring(startIndex = 0, endIndex = marks.textStart)

        // Split as the search's snippets are ([PassageSnippet.SENTENCE]): at every dot, "Node.js 3.5" came back as
        // "Node. js 3. 5", and links and file names broke the same way (code review 2026-12-11).
        val sentences = PassageSnippet.SENTENCE
            .findAll(input = line.removePrefix(prefix = marker))
            .map { it.value.trim() }
            .toList()

        val backed = sentences.filter { sentence ->
            val scores = llmEngine.rerank(query = sentence, texts = passages)
            (scores.valueOrNull()?.maxOrNull() ?: Float.NEGATIVE_INFINITY) >= SUPPORT
        }

        return if (backed.isEmpty()) null else marker + backed.joinToString(separator = " ")
    }

    private fun withoutEmptyHeadings(lines: List<String>): List<String> =
        lines.filterIndexed { index, line ->
            if (!LineMarks.of(line = line).isHeading) return@filterIndexed true

            lines
                .drop(n = index + 1)
                .takeWhile {
                    !LineMarks.of(line = it).isHeading
                }
                .any { it.isNotBlank() }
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

        return windows.take(n = MAX_PASSAGES)
    }

    companion object {
        /** The reranker's score a sentence needs against one passage to be backed by the article. */
        const val SUPPORT = -3f
        private const val PASSAGE_CHARS = 700
        private const val MAX_PASSAGES = 40
    }
}
