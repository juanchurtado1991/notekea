package app.notekea.clips.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.notes.domain.NoteDocument
import app.notekea.core.notes.domain.NoteParts

/**
 * A page a site serves as Markdown for machines (a docs page's `.md`, an llms.txt entry) read as its [Article]: title
 * from its first heading, blocks as paragraphs with code kept whole; the site's note about its index left out.
 */
internal object MarkdownArticle {
    private const val MIN_WORDS = 15
    private const val TITLE_CHARS = 100

    // Node.js's docs keep their history in comments: "<!-- YAML added: v9.9.0 … -->".
    private val COMMENT = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)

    /** Whether [text] is Markdown or plain text rather than a web page. */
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
