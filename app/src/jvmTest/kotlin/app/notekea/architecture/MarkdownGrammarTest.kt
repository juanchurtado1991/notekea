package app.notekea.architecture

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The Markdown grammar is written once (`docs/code-review-2026-12-20.md`, X1–X3), in core's homes for it: outside them
 * no regex holds a Markdown token, no text is matched against a literal or a constant holding one, and core's own
 * tokens are not matched by hand ([GrammarCopies] reads them by concept, not by spelling).
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        val constants = productionScope
            .files
            .filter {
                it.name in CORE_OBJECTS && it.packagee?.name in HOMES
            }
            .map { GrammarCopies.constantsIn(source = it.text) }
            .reduce { all, next ->
                all + next
            }

        val copies = productionScope
            .files
            .filterNot {
                it.packagee?.name in HOMES
            }
            .flatMap { file ->
                GrammarCopies
                    .of(source = file.text, constants = constants)
                    .filterNot { copy ->
                        KEPT_APART.any { it.isOf(file = file.name, copy = copy) }
                    }
                    .map { "${file.path}:$it" }
            }

        assertEquals(
            expected = emptyList(),
            actual = copies,
            message = "docs/code-review-2026-12-20.md X1–X3: read lines with LineMarks, ListLine " +
                "and FenceTracker, links with MarkdownPatterns, tables with TableRow, frontmatter " +
                "with FrontmatterBlocks; a real difference is a named parameter there"
        )
    }

    @Test
    fun `a copy is found in any spelling`() {
        val missed = COPIES.filter { GrammarCopies.of(source = it, constants = CORE).isEmpty() }
        assertEquals(expected = emptyList(), actual = missed)

        val flagged = NOT_COPIES.filter {
            GrammarCopies.of(source = it, constants = CORE).isNotEmpty()
        }

        assertEquals(expected = emptyList(), actual = flagged)
    }

    @Test
    fun `every exception is still needed`() {
        val unused = KEPT_APART.filterNot { kept ->
            productionScope
                .files
                .filter { it.name == kept.file }
                .flatMap { GrammarCopies.of(source = it.text, constants = emptyMap()) }
                .any { kept.isOf(file = kept.file, copy = it) }
        }

        assertTrue(
            actual = unused.isEmpty(),
            message = "Kept apart, no longer written: $unused"
        )
    }

    /**
     * A file that matches a token's character for something that is not Markdown, how its copy starts, and why. Each
     * is listed under "Kept apart" in `docs/code-review-2026-12-20.md` too.
     */
    private class KeptApart(
        val file: String,
        val copy: String,
        val why: String
    ) {
        // A copy is "line: what [tokens]".
        fun isOf(file: String, copy: String): Boolean {
            val what = copy.substringAfter(delimiter = ": ")
            return file == this.file && what.startsWith(prefix = this.copy)
        }

        override fun toString(): String = "$file $copy ($why)"
    }

    private companion object {
        val HOMES = setOf(
            "app.notekea.core.domain.markdown",
            "app.notekea.core.notes.domain.frontmatter",
            "app.notekea.core.notes.domain.links"
        )

        // What [GrammarCopies] reads core's tokens from, by these names.
        val CORE_OBJECTS = setOf("MarkdownSyntax", "MarkdownPatterns")

        val KEPT_APART = listOf(
            KeptApart(
                file = "CanvasColors",
                copy = "\"#\"",
                why = "a canvas color is written \"#rrggbb\""
            ),
            KeptApart(
                file = "HtmlMarkdown",
                copy = "\"#\"",
                why = "a web page's heading anchor, trimmed off its text"
            ),
            KeptApart(
                file = "HtmlMarkdown",
                copy = "\"(?:language",
                why = "an HTML class naming a code's language (language-c#)"
            ),
            KeptApart(
                file = "SectionLinks",
                copy = "\"<a",
                why = "an HTML link's address, read up to its fragment"
            )
        )

        // Core's constants, as the test reads them from its homes: the cases below use these.
        val CORE = mapOf(
            "HEADING_MARK" to "#",
            "QUOTE" to "> ",
            "WIKI_LINK_OPEN" to "[[",
            "TAG_MARK" to "#"
        )

        // A copy of each concept in spellings the earlier test never looked for: several for headings, quotes and
        // links. Each was seen to fail this test alone when written in a production file.
        val COPIES = listOf(
            "val level = line.takeWhile { it == '#' }.length",
            "val isTitle = line.trimStart().startsWith(prefix = \"## \")",
            "private const val H = \"###\"\nfun f(l: String) = l.removePrefix(prefix = H)",
            "val title = Regex(pattern = \"\"\"^\\s{0,3}#{1,6}\\s\"\"\")",
            "val title = \"^(?<marks>#+) \".toRegex()",
            "val isQuote = line.trimStart().takeWhile { it == '>' }.isNotEmpty()",
            "val depth = line.count { it == '>' }",
            "val q = Regex(pattern = \"^(?:\\\\s?>)+\")",
            "val isLinked = \"[[\" in line",
            "val inner = name.removeSurrounding(prefix = \"[[\", suffix = \"]]\")",
            "val md = Regex(pattern = \"\\\\[(.*?)]\\\\((.*?)\\\\)\")",
            "val target = line.substringAfter(delimiter = \"](\")",
            "val isFence = line.trim().startsWith(prefix = \"~~~\")",
            "val f = Regex(pattern = \"^`{3,}\")",
            "val isRule = line.trim() == \"---\"",
            "val item = line.removePrefix(prefix = \"* \")",
            "val n = Regex(pattern = \"^\\\\d+[.)] \")",
            "val isDone = \"[x]\" in line",
            "val box = Regex(pattern = \"\\\\[[ xX]\\\\]\")",
            "val isCallout = line.contains(other = \"[!\")",
            "val o = l.startsWith(prefix = MarkdownSyntax.HEADING_MARK)",
            "val o = MarkdownSyntax.WIKI_LINK_OPEN in l"
        )

        // What is no Markdown: a hex color made, a tag written, an HTML tag, a sentence, comments, a comparison.
        val NOT_COPIES = listOf(
            "val color = \"#\" + hex",
            "val tag = MarkdownSyntax.TAG_MARK + name",
            "val html = Regex(pattern = \"<[^>]+>\")",
            "val said = \"See below: # is a hash\"",
            "val n = text.count { it == '\\n' } // \"# heading\" in a comment",
            "val sql = \"a > b\"",
            "/* line.startsWith(\"# \") */ val x = 1"
        )
    }
}
