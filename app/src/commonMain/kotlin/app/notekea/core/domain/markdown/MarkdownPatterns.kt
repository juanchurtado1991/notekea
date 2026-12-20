package app.notekea.core.domain.markdown

/**
 * The links, embeds and inline code of a line, as Obsidian reads them, written once for every reader: the editor's
 * highlighting, its reading view, its embeds and pieces, and the finders. Links and embeds share their groups.
 */
object MarkdownPatterns {
    private const val WIKI_BODY = "\\[\\[([^\\]|\\n]+)(?:\\|([^\\]\\n]*))?]]"
    private const val MARKDOWN_BODY = "\\[([^\\]\\n]*)]\\(((?:[^()\\n]|\\([^()\\n]*\\))*)\\)"

    /** What makes a link an embed: the `!` before it. */
    const val EMBED_MARK = "!"
    const val EMBED_MARK_CHAR = '!'

    /** How a wiki embed opens: `![[`. */
    const val WIKI_EMBED_OPEN = EMBED_MARK + MarkdownSyntax.WIKI_LINK_OPEN

    /**
     * A wiki link or embed: `[[target]]`, `[[target|label]]`, `![[file|300]]`. Group 1 holds the embed's `!` (empty
     * for a link), 2 the target (never empty, no `|`) and 3 what follows the first `|`, or null without one.
     */
    val WIKI_LINK = Regex(pattern = "(!?)$WIKI_BODY")

    /** A wiki embed alone (`![[file]]`), with the groups of [WIKI_LINK]. */
    val WIKI_EMBED = Regex(pattern = "(!)$WIKI_BODY")

    /**
     * A Markdown link or embed: `[text](target)`, `![alt](path)`. Group 1 holds the embed's `!`, 2 the text and 3 the
     * target, which may hold one level of parentheses (`wiki/Dune_(novel)`), as CommonMark reads it.
     */
    val MARKDOWN_LINK = Regex(pattern = "(!?)$MARKDOWN_BODY")

    /** A Markdown embed alone (`![alt](path)`), with the groups of [MARKDOWN_LINK]. */
    val MARKDOWN_EMBED = Regex(pattern = "(!)$MARKDOWN_BODY")

    /** Inline code: a run of backticks, its text and the same run again. Group 1 holds the run, 2 the text. */
    val INLINE_CODE = Regex(pattern = "(`+)(.+?)\\1")
}
