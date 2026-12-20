package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Outside core's homes no regex holds a Markdown token, and no token is read by: given to kotlin.text's read API
 * ([TextReads.READ]), compared or set as a line's characters, values resolved and escapes decoded first. Writing
 * is free; a read of what is no Markdown is [KEPT_APART] (`docs/code-review-2026-12-20.md`, "Kept apart").
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    // Every production file's constants, so a value is known wherever it is set (`WebClipNote.ORIGINAL`).
    private val core = FileConstants.of(sources = productionScope.files.map { it.text })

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
                "and FenceTracker, blocks with MarkdownBlocks, links with MarkdownPatterns, formats with " +
                "InlineMarks, tables with TableRow, frontmatter with FrontmatterBlocks; a real difference " +
                "is a named parameter there"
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

    /** A file that reads by a token's character what is no Markdown, in one declaration of it, and why. */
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
            ),
            KeptApart(
                file = "FetchTool",
                declaration = "allowedOf",
                why = "a web address's query and fragment marks"
            ),
            KeptApart(
                file = "ValidateFileNameUseCase",
                declaration = "invoke",
                why = "the characters a file's name cannot hold"
            ),
            KeptApart(
                file = "FindSectionUseCase",
                declaration = "NOT_TEXT",
                why = "HTML elements that hold no article text"
            ),
            KeptApart(file = "FindSectionUseCase", declaration = "TAG", why = "an HTML tag"),
            KeptApart(
                file = "FindSectionUseCase",
                declaration = "SITEMAP_INDEX",
                why = "an XML sitemap's entry"
            ),
            KeptApart(file = "PageVideos", declaration = "IFRAME", why = "an HTML iframe"),
            KeptApart(
                file = "PageVideos",
                declaration = "LITE",
                why = "an HTML lite-youtube element"
            ),
            KeptApart(file = "SectionRanker", declaration = "TITLE", why = "an HTML page's title"),
            KeptApart(
                file = "HtmlMarkdown",
                declaration = "headingOf",
                why = "a web page heading's permalink mark"
            ),
            KeptApart(
                file = "WholeLines",
                declaration = "BREAK_TAG",
                why = "an HTML line break, <br>"
            ),
            KeptApart(
                file = "OverviewPrompt",
                declaration = "DROPPED",
                why = "HTML tags and Templater's <% %> dropped from the overview"
            ),
            KeptApart(
                file = "JsonFence",
                declaration = "opened",
                why = "the model's channel tags, <|channel> and <channel|>"
            ),
            KeptApart(
                file = "PortalColorSchemeParser",
                declaration = "VALUE",
                why = "a D-Bus reply, <uint32 n>"
            ),
            KeptApart(
                file = "CommandSystemMotion",
                declaration = "isReduced",
                why = "a gsettings reply, <false>"
            )
        )

        // The reviews' spellings of a read, each a copy the test must find: the alias, import, `let` and set forms too.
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
            "Regex(\"^-{3,}\\\\s*\$\")",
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
            "Regex(\"\\n# (.*)\")",
            "Regex.fromLiteral(\"[[\").findAll(t)",
            "java.util.regex.Pattern.compile(\"^#+ \")",
            "Regex(\"^\\\\x23 \")",
            "Regex(\"\\\\[(.)\\\\] \")",
            "Regex(\"#+ (.*)\").matchEntire(l)",
            "Regex(\"#+ (.*)\").matchAt(l, 0)",
            "l.regionMatches(0, \"# \", 0, 2)",
            "l.trim().equals(\"---\", ignoreCase = true)",
            "l.trim().contentEquals(\"---\")",
            "t.contains(\"[[\", ignoreCase = true)",
            "t.split(\"\\n\").indexOfFirst { it == \"---\" }",
            "l.indexOf(\"# \") == 0",
            "Regex(\"\\\\A#+ \").find(l)",
            "Regex(\"^\\\\043 \")",
            "Regex(\"^\\\\x{23} \")",
            "Regex(\"^\\\\N{NUMBER SIGN} \")",
            "Regex(\"^\\\\p{Nd}+\\\\. \")",
            "Regex(\"^[-*_]{3,}\$\")",
            "Regex(\"^_{3,}\$\")",
            "l.trim().all { it == '*' }",
            "l.trim().all { it == '_' }",
            "\"[[\".let { t.contains(it) }",
            "\"#\".plus(\" \").let { l.startsWith(it) }",
            "val c = l.first()\nwhen (c) { '-', '*', '+' -> 1 else -> 0 }",
            "l.first() in setOf('-', '*', '+')",
            "listOf(\"---\").contains(l.trim())",
            "val o = MarkdownSyntax.WIKI_LINK_OPEN\nt.indexOf(o)",
            "t.split(MarkdownSyntax.WIKI_LINK_CLOSE)",
            "l.removeSurrounding(\"[[\", \"]]\")",
            "\"(?m)^#\".toRegex()",
            // The seventh review: a constant of any file, a marker set as a text, a setext or dash run decoded,
            // backreferences, an optional blank, `\A` and `\R`, the inline pairs, a row's pipe, an embed's width.
            "l.startsWith(WebClipSection.PAGES)",
            "\"-*+\".contains(l.first())",
            "l.first() in \"-*+\"",
            "when (l.first()) { in \"-*+\" -> 1 else -> 0 }",
            "l.trimStart('-', '*', '+', ' ')",
            "listOf('-', '*', '+').contains(l.first())",
            "l.trimStart('-', ' ')",
            "Regex(\"^[=]+\$\")",
            "Regex(\"^(=)+\$\")",
            "Regex(\"^\\\\x3d+\$\")",
            "Regex(\"^ {0,3}-+[ \\\\t]*\$\")",
            "Regex(\"^-+\\\\s*\$\")",
            "l.trim() matches Regex(\"-+\")",
            "Regex(\"^([-*_])(?:\\\\s*\\\\1){2,}\\\\s*\$\")",
            "Regex(\"^(-)\\\\1\\\\1\")",
            "Regex(\"^\\\\s*- ?\\\\[\")",
            "Regex(\"^\\\\s*-\\\\s?\\\\[[ xX]\")",
            "Regex(\"\\\\A- \")",
            "Regex(\"\\\\R- \")",
            "l.contains(\"**\")",
            "l.startsWith(\"__\")",
            "l.contains(\"==\")",
            "Regex(\"\\\\*\\\\*(.+?)\\\\*\\\\*\")",
            "Regex(\"==(.+?)==\")",
            "l.startsWith(\"| \")",
            "l.startsWith(\"|\")",
            "Regex(\"^\\\\|.*\\\\|\$\")",
            "l.first() == '|'",
            "Regex(\"\\\\|\\\\s*\\\\d{1,5}(?:x\\\\d{1,5})?\\\\s*\$\")",
            "Regex(\"^(?:\\\\*\\\\*|\\\\[)*\\\\w\")",
            "Regex(\"- (\\\\w+)\").matchEntire(l)"
        )

        // Writes, decimals, title separators, operators, loops, comments: what reads no Markdown.
        val NOT_COPIES = listOf(
            "Regex(\"\\\\d+\\\\.\\\\d+\")",
            "t.split(\" - \")",
            "t.substringBefore(\" — \")",
            "Regex(\"(?: - | — )\")",
            "val isGreater = t == \">=\"",
            "val color = \"#\" + l",
            "val said = \"See: # is a hash\"",
            "val n = l.count { it == '\\n' } // \"# heading\" in a comment",
            "/* l.startsWith(\"# \") */ val x = 1",
            "val sign = if (l.startsWith(\"-\")) -1 else 1",
            "Regex(\"^[+-]?\\\\d+\")",
            "val word = l.all { it.isLetter() || it == '-' }",
            "val op = t[0]\nval r = when (op) { '+', '-' -> 1; '*', '/' -> 2; else -> 0 }",
            "val c = t[2]\nval b = c == '+' || c == '-'",
            "val line = \"# \" + t + \"\\n- [ ] \" + l + \"[[\" + t + \"]]\"",
            "val text = buildString { append(\"> \"); append(\"```\") }",
            "val fence = MarkdownSyntax.FENCE + t",
            "for (c in \"#>\") println(c)",
            // The seventh review: no quote's `>`, no line's start in a regex or a split, a web address's `#`, a
            // shebang, a pipe that opens no line, chars trimmed off both ends.
            "t.contains(\"=>\")",
            "t.split(\" > \")",
            "t.split(\">>\")",
            "Regex(\"- (\\\\w+)\")",
            "Regex(\"\\\\d+\\\\. \")",
            "Regex(\"(\\\\d+)\\\\) \")",
            "t.split(\"* \")",
            "val url = t\nurl.substringBefore('#')",
            "t.startsWith(\"#!\")",
            "val typed = t[3]\ntyped == '|'",
            "l.trim('*', ' ')"
        )
    }
}
