package app.notekea.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test

/**
 * The Markdown grammar is written once (`docs/code-review-2026-12-20.md`, X1–X3): lines, links, fences and tables in
 * `core.domain.markdown`, the frontmatter in `core.notes.domain.frontmatter`. A copy elsewhere drifts from it.
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        val grammar = GRAMMAR_SHAPES.map { Regex(pattern = it) }

        productionScope
            .files
            .filterNot {
                it.packagee?.name in HOMES
            }
            .assertFalse(
                additionalMessage = "docs/code-review-2026-12-20.md X1–X3: read lines with LineMarks, ListLine " +
                    "and FenceTracker, links with MarkdownPatterns, frontmatter with FrontmatterReader"
            ) { file ->
                grammar.any { it.containsMatchIn(input = file.text) }
            }
    }

    private companion object {
        val HOMES = setOf(
            "app.notekea.core.domain.markdown",
            "app.notekea.core.notes.domain.frontmatter"
        )

        /**
         * What a copy of the grammar looks like in source: a heading's `#{1,6}`, a list marker's `[-*+]` or `[.)]`, a
         * task's `[ xX]`, a fence's three backticks or tildes, a wiki link's escaped `[[`, a frontmatter's `---`.
         */
        val GRAMMAR_SHAPES = listOf(
            """#\{1,6\}""",
            """\[-\*\+\]""",
            """\[\.\)\]""",
            """\[ xX\]""",
            """`\{3,""",
            """~\{3,""",
            """\\\\\[\\\\\[""",
            """"---"""",
            """\\\\A---"""
        )
    }
}
