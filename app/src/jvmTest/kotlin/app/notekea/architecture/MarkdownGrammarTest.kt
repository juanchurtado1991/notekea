package app.notekea.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test

/**
 * The Markdown grammar is written once (`docs/code-review-2026-12-20.md`, X1–X3), in `core.domain.markdown` and
 * `core.notes.domain.frontmatter`: each concept is looked for in every spelling a copy may take ([GRAMMAR]).
 */
class MarkdownGrammarTest : ArchitectureTestBase() {
    @Test
    fun `the Markdown grammar is written only in core's home for it`() {
        productionScope
            .files
            .filterNot {
                it.packagee?.name in HOMES
            }
            .assertFalse(
                additionalMessage = "docs/code-review-2026-12-20.md X1–X3: read lines with LineMarks, ListLine " +
                    "and FenceTracker, links with MarkdownPatterns, tables with TableRow, frontmatter with " +
                    "FrontmatterBlocks; a real difference is a named parameter there"
            ) { file ->
                val code = codeOf(text = file.text)

                GRAMMAR.any { (concept, shapes) ->
                    val isKeptApart = KEPT_APART.any {
                        it.file == file.name && it.concept == concept
                    }

                    !isKeptApart && shapes.any { it.containsMatchIn(input = code) }
                }
            }
    }

    /** A file that writes a concept's shape for something that is not Markdown, and why. */
    private class KeptApart(
        val file: String,
        val concept: String,
        val why: String
    )

    private companion object {
        val HOMES = setOf(
            "app.notekea.core.domain.markdown",
            "app.notekea.core.notes.domain.frontmatter"
        )

        const val HEADING = "heading"

        /** Listed under "Kept apart" in `docs/code-review-2026-12-20.md` too. */
        val KEPT_APART = listOf(
            KeptApart(
                file = "CanvasColors",
                concept = HEADING,
                why = "a canvas color is written \"#rrggbb\": a hex color, not a heading"
            )
        )

        // A regex's backslash, once in a raw string or twice in a quoted one; a call's named argument; the calls that
        // look for a mark in a line.
        const val ESCAPE = """\\{1,2}"""
        const val ARGUMENT = """(?:\w+\s*=\s*)?"""
        const val LINE_CALL =
            "(?:startsWith|removePrefix|substringAfter|substringBefore|substringAfterLast|" +
                "substringBeforeLast|indexOf|lastIndexOf|contains|endsWith|split|trimStart|dropWhile|takeWhile)"

        /**
         * In a regex (escaped or raw) or a string call: a heading's marks, a list's markers, a task's box, a quote's
         * marks, a fence, a wiki link, a Markdown link, a frontmatter's delimiter. A regex of HTML (`<[^>]+>`) is none.
         */
        val GRAMMAR: Map<String, List<Regex>> = mapOf(
            HEADING to listOf(
                // #+, #{1,6}, ^#, trimStart('#', ' '), takeWhile { it == '#' }, startsWith("#"), removePrefix("# "),
                // split("\n# "). A tag's "#" alone, removePrefix("#") or trimStart('#'), is no heading.
                """#\+""",
                """#\{\d""",
                """(?<!\[)\^#""",
                """trimStart\(\s*'#'\s*,|trimStart\(\s*' '\s*,\s*'#'""",
                """it\s*==\s*'#'""",
                """startsWith\($ARGUMENT["']#""",
                """(?:removePrefix|substringAfter)\($ARGUMENT"#+ """,
                """$LINE_CALL\($ARGUMENT"${ESCAPE}n#"""
            ),
            "list marker" to listOf(
                // [-*+] in any order, \d+\. and \d{1,9}[.)] (never a decimal's \d+\.\d), startsWith("- ").
                """\[(?=[^\]]*\*)(?:(?:$ESCAPE)?[-*+]){2,3}\]""",
                """${ESCAPE}d(?:\+|\{[\d,]+\})(?:$ESCAPE\.|\[\.\)\]|\[\)\.\]|$ESCAPE\))(?!${ESCAPE}d|\[|\d|\?)""",
                """$LINE_CALL\($ARGUMENT"[-*+] """
            ),
            "task box" to listOf(
                // [ xX] in any order, an escaped \[ \] or \[x\], a box written as a string ("[ ]", "- [x] ").
                """\[(?=[^\]]*[xX])(?=[^\]]* )[ xX]{2,3}\]""",
                """$ESCAPE\[[ xX]$ESCAPE\]""",
                """"(?:[-*+] )?\[[ xX]\] ?(?:"|\$)"""
            ),
            "quote" to listOf(
                // ^>, ^\s{0,3}>, ^[ \t]*(?:>, (?:\s?>), startsWith(">"), removePrefix("> "), a regex opening ">\s*".
                """(?<!\[)\^(?:${ESCAPE}s(?:\*|\+|\?|\{[\d,]+\})|\[ ${ESCAPE}t\][*+]| [*?])?\(?(?:\?:)?>""",
                """\(\?:(?:${ESCAPE}s\??)?>""",
                """$LINE_CALL\($ARGUMENT["']>""",
                """"(?:${ESCAPE}s\*)?>${ESCAPE}s"""
            ),
            "fence" to listOf(
                // "```" or "~~~~" alone, ``` or ~~~ in a regex's group, `{3,} and ~{3,}.
                """"(?:`{3,}|~{3,})"""",
                """[(|](?:`{3}|~{3})""",
                """`\{3""",
                """~\{3"""
            ),
            "wiki link" to listOf(
                // \[\[ escaped in a raw or a quoted string, "[[" or "]]" looked for in a line.
                """$ESCAPE\[$ESCAPE\[""",
                """$LINE_CALL\($ARGUMENT"(?:\[\[|]])"""
            ),
            "Markdown link" to listOf(
                // A link's text closing where its target opens: ]\( or \]\(, escaped either way.
                """\]$ESCAPE\("""
            ),
            "frontmatter" to listOf(
                // "---", \A---, ^---, "---\n".
                """"---"""",
                """${ESCAPE}A---""",
                """(?<!\[)\^---""",
                """"---$ESCAPE[rn]"""
            )
        ).mapValues { (_, shapes) ->
            shapes.map { Regex(pattern = it) }
        }

        val COMMENT_LINE = Regex(pattern = """^\s*(?://|/\*|\*)""")

        /** [text] without its comment lines, which may write the grammar to explain it. */
        fun codeOf(text: String): String = text
            .lines()
            .filterNot { COMMENT_LINE.containsMatchIn(input = it) }
            .joinToString(separator = "\n")
    }
}
