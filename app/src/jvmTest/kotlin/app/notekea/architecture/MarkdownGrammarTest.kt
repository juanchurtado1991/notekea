package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Outside core's homes, no text is matched against core's grammar tokens or a value equal to them, however it is
 * written: each matched value is resolved (constants, templates, `+`, aliases) and each regex read as text first.
 * It does not catch a token built at runtime from other data: `docs/code-review-2026-12-20.md`, X1–X3.
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    private val core = GrammarCopies.coreOf(
        sources = productionScope
            .files
            .filter {
                it.packagee?.name in HOMES
            }
            .map { it.text }
    )

    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        val copies = productionScope
            .files
            .filterNot {
                it.packagee?.name in HOMES
            }
            .flatMap { file ->
                GrammarCopies(source = file.text, core = core)
                    .copies()
                    .filterNot { copy ->
                        KEPT_APART.any { it.isOf(file = file.name, copy = copy) }
                    }
                    .map { "${file.path}:$it" }
            }

        assertEquals(
            expected = emptyList(),
            actual = copies,
            message = "docs/code-review-2026-12-20.md X1–X3: read lines with LineMarks, ListLine " +
                "and FenceTracker, blocks with MarkdownBlocks, links with MarkdownPatterns, tables with " +
                "TableRow, frontmatter with FrontmatterBlocks; a real difference is a named parameter there"
        )
    }

    @Test
    fun `a copy is found in any spelling, and what is no Markdown is left alone`() {
        val missed = COPIES.filter { copiesOf(code = it).isEmpty() }
        assertEquals(expected = emptyList(), actual = missed)
        val flagged = NOT_COPIES.filter { copiesOf(code = it).isNotEmpty() }
        assertEquals(expected = emptyList(), actual = flagged)
    }

    @Test
    fun `every exception is still needed`() {
        val unused = KEPT_APART.filterNot { kept ->
            productionScope
                .files
                .filter { it.name == kept.file }
                .flatMap { GrammarCopies(source = it.text, core = core).copies() }
                .any { kept.isOf(file = kept.file, copy = it) }
        }

        assertEquals(
            expected = emptyList(),
            actual = unused.map { it.toString() }
        )
    }

    private fun copiesOf(code: String): List<GrammarCopy> = GrammarCopies(
        source = "import app.notekea.core.domain.markdown.MarkdownSyntax.HEADING_MARK\n" +
            "fun f(l: String, t: String) {\n$code\n}",
        core = core
    ).copies()

    /** A file that matches a token's character for what is no Markdown, in one declaration of it, and why. */
    private class KeptApart(
        val file: String,
        val declaration: String,
        val why: String
    ) {
        fun isOf(
            file: String,
            copy: GrammarCopy
        ): Boolean = file == this.file && copy.declaration == declaration

        override fun toString(): String = "$file.$declaration ($why)"
    }

    private companion object {
        val HOMES = setOf(
            "app.notekea.core.domain.markdown",
            "app.notekea.core.notes.domain.frontmatter",
            "app.notekea.core.notes.domain.links"
        )

        /** Listed under "Kept apart" in `docs/code-review-2026-12-20.md` too. */
        val KEPT_APART = listOf(
            KeptApart(
                file = "CanvasColors",
                declaration = "of",
                why = "a canvas color is written \"#rrggbb\""
            ),
            KeptApart(
                file = "WebHost",
                declaration = "of",
                why = "a web address's fragment ends its host"
            )
        )

        // The reviews' spellings, each a copy the test must find; the alias and the import forms included.
        val COPIES = listOf(
            "Regex(\"^\\\\#{1,6}\\\\s+(.*)\")",
            "Regex(\"^\\\\s*\\\\>\\\\s?\")",
            "Regex(\"^\\\\s*\\\\`\\\\`\\\\`\")",
            "when (l.first()) { '#' -> 1 }",
            "l.matches(\"#{1,6} .*\")",
            "l.dropWhile { it in setOf('>', ' ') }",
            "Regex(\"^[ \\\\t]{0,3}>\")",
            "Regex(\"\\\\[{2}([^\\\\]]+)\\\\]{2}\")",
            "Regex(Regex.escape(MarkdownSyntax.WIKI_LINK_OPEN) + \"([^|]+?)\" + Regex.escape(\"]]\"))",
            "t.indexOfAny(listOf(\"[[\", \"](\"))",
            "Regex(\"\\\\[([^\\\\]]+)\\\\]\\\\s*\\\\(([^)]+)\\\\)\")",
            "Regex(\"^-{3,}\\\\s*$\")",
            "l.trim().all { it == '-' }",
            "Regex(\"^\\\\s*(\\\\d+)\\\\. \")",
            "Regex(\"^\\\\s*[0-9]+[.)]\\\\s\")",
            "Regex(\"^\\\\s*(-|\\\\*|\\\\+)\\\\s\")",
            "listOf(\"- \", \"* \", \"+ \").any { l.startsWith(it) }",
            "Regex(\"\\\\[( |x)\\\\]\")",
            "l.startsWith(\"`\".repeat(3))",
            "l.startsWith(prefix = \"\${MarkdownSyntax.HEADING_MARK} \")",
            "Regex(\"^\${MarkdownSyntax.HEADING_MARK}{1,6} \")",
            "val mark = MarkdownSyntax.QUOTE\nl.startsWith(mark)",
            "l.startsWith(prefix = HEADING_MARK)",
            "l.startsWith(MarkdownPatterns.WIKI_EMBED_OPEN)",
            "l.takeWhile { it == '#' }",
            "\"[[\" in l",
            "l.substringAfter(delimiter = \"](\")",
            "l.trim() == \"---\"",
            "l.contains(other = \"[!\")",
            "t.split(\"\\n# \")",
            "l.trimStart().first() == MarkdownSyntax.QUOTE_MARK",
            "Regex(\"(?<![\\\\w#])#(\\\\w+)\")",
            "Regex(\"\${MarkdownSyntax.TAG_MARK}flashcards\\\\b\")",
            "Regex(\"(?<![\\\\p{L}_\${MarkdownSyntax.TAG_MARK}])\" + Regex.escape(t))",
            "Regex(\"(?:(?:-[ \\\\t]*){3,}|(?:\\\\*[ \\\\t]*){3,})\")",
            "\"#\$t\" in l",
            // The fifth review's spellings: every alternative, fence characters, whole lines, sets of markers.
            "Regex(\"^\\\\s*\${MarkdownSyntax.LIST_MARKER_PATTERN}\\\\s\")",
            "Regex(\"^\\\\s*(?:[-*+]|\\\\d{1,9}[.)])\\\\s\")",
            "Regex(\"^(\\\\s*)([-*+]|\\\\d+[.)])(\\\\s+)\")",
            "Regex(\"^\\\\s*(\\\\d+\\\\.|[-*+])\\\\s\")",
            "l.first() in \"`~\"",
            "val FENCE_CHARS = \"`~\"\nl.first() in FENCE_CHARS",
            "l.firstOrNull() in listOf('`', '~')",
            "l.trimStart('`', '~')",
            "t.lines().drop(1).indexOfFirst { it.trimEnd() == \"---\" }",
            "t.lines().count { it == MarkdownSyntax.DIVIDER }",
            "t.lines().filter { it.first() == '#' }",
            "t.lines().any { it.trim() == \"> \" }",
            "t.lines().indexOf(\"---\")",
            "val marks = listOf(\"- \", \"* \", \"+ \")\nmarks.any { l.startsWith(it) }",
            "when (l.first()) { '-', '*', '+' -> 1 }",
            "l.first() == '-' || l.first() == '*'",
            "l.startsWith(\"-\") || l.startsWith(\"*\")",
            "Regex(\"\\n# (.*)\")",
            "Regex.fromLiteral(\"[[\").findAll(t)",
            "java.util.regex.Pattern.compile(\"^#+ \")",
            "Regex(\"^\\\\x23 \")",
            "Regex(\"\\\\[(.)\\\\] \")"
        )

        // Decimals, HTML entities, comparisons, an HTML tag's end, title separators, words, comments.
        val NOT_COPIES = listOf(
            "Regex(\"\\\\d+\\\\.\\\\d+\")",
            "Regex(\"&#\\\\d+;\")",
            "Regex(\">=|<=|>|<\")",
            "t.indexOf('>')",
            "t.split(\" - \")",
            "t.substringBefore(\" — \")",
            "val color = \"#\" + l",
            "Regex(\"<[^>]+>\")",
            "l.count { it == '>' }",
            "val said = \"See: # is a hash\"",
            "val n = l.count { it == '\\n' } // \"# heading\" in a comment",
            "/* l.startsWith(\"# \") */ val x = 1",
            // A lone character compared with a token, not a line; a sign; a word's hyphen.
            "if (t == \">\") 1",
            "val isGreater = t == \">=\"",
            "when (t) { \">\" -> 1; \"<\" -> 2; else -> 0 }",
            "if (t == \"#\") 1",
            "val sign = if (l.startsWith(\"-\")) -1 else 1",
            "Regex(\"^[+-]?\\\\d+\")",
            "val word = l.all { it.isLetter() || it == '-' }"
        )
    }
}
