package app.notekea.feature.clips.domain.article

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.markdown.LineMarks
import app.notekea.core.notes.domain.text.NoteDocument
import app.notekea.core.notes.domain.text.NoteParts

internal object MarkdownArticle {
    private const val MIN_WORDS = 15
    private const val TITLE_CHARS = 100

    // Node.js's docs keep their history in comments: "<!-- YAML added: v9.9.0 … -->".
    private val COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)

    fun isMarkdown(text: String): Boolean {
        val start = text.trimStart()

        return start.isNotEmpty() &&
            !start.startsWith("<") &&
            !text.contains("<html", true)
    }

    fun of(text: String): Article? {
        val bare = NoteDocument
            .fromText(text = text)
            .body
            .replace(COMMENT, "")
            .trim()

        val blocks = NoteParts
            .blocksOf(bare)
            .map { it.trim() }
            .filterNot {
                LineMarks.of(line = it).quoteDepth > 0 && "llms.txt" in it
            }

        val heading = blocks.firstOrNull {
            LineMarks.of(line = it).run {
                headingLevel == 1 && blockStart == 0
            }
        }

        val title = heading?.let { LineMarks.of(it).headingTitle } ?: blocks
            .firstOrNull()
            ?.lines()
            ?.first()
            ?.take(TITLE_CHARS)

        val paragraphs = blocks.filterNot { it == heading }

        val words = paragraphs.sumOf { it.split(StringPatterns.WHITESPACE).size }

        if (title == null || words < MIN_WORDS) return null

        return Article(title, paragraphs)
    }
}
